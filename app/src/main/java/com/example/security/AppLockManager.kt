package com.example.security

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.ContextCompat
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object AppLockManager {
    private const val PREFS_NAME = "occasion_diary_security_prefs"
    private const val KEY_LOCK_ENABLED = "app_lock_enabled"
    private const val KEY_PIN_HASH = "app_pin_hash"
    private const val KEY_BIOMETRIC_ENABLED = "app_biometric_enabled"
    private const val PIN_SALT = "raizan_family_events_pin_v1:"
    private const val V2_PREFIX = "v2:"
    private const val ENC_PREFIX = "enc:"
    private const val KEYSTORE_ALIAS = "raizan_app_lock_aes_key"
    private const val GCM_TAG_BITS = 128

    fun isLockEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_LOCK_ENABLED, false) && hasPin(context)
    }

    fun hasPin(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()
    }

    fun isBiometricEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true)
    }

    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BIOMETRIC_ENABLED, enabled)
            .apply()
    }

    fun setPinAndEnableLock(context: Context, pin: String, enableLock: Boolean = true) {
        val clean = pin.trim()
        require(clean.length in 4..6 && clean.all { it.isDigit() }) {
            "PIN must be 4 to 6 digits."
        }
        val saltedV2 = hashPinWithRandomSalt(clean)
        val storedValue = encryptForPrefs(saltedV2)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PIN_HASH, storedValue)
            .putBoolean(KEY_LOCK_ENABLED, enableLock)
            .apply()
    }

    fun setLockEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LOCK_ENABLED, enabled && hasPin(context))
            .apply()
    }

    fun verifyPin(context: Context, enteredPin: String): Boolean {
        val clean = enteredPin.trim()
        if (clean.isEmpty()) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawStored = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val decodedHash = decryptFromPrefs(rawStored) ?: return false
        val valid = verifyPinHash(clean, decodedHash)
        // Automatically migrate legacy unsalted/unencrypted PIN storage to encrypted salted v2 format
        if (valid && (!decodedHash.startsWith(V2_PREFIX) || !rawStored.startsWith(ENC_PREFIX))) {
            val upgraded = encryptForPrefs(hashPinWithRandomSalt(clean))
            prefs.edit().putString(KEY_PIN_HASH, upgraded).apply()
        }
        return valid
    }

    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((PIN_SALT + pin.trim()).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun hashPinWithRandomSalt(pin: String): String {
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
        val digestHex = sha256Hex("$V2_PREFIX$saltHex:${pin.trim()}")
        return "$V2_PREFIX$saltHex:$digestHex"
    }

    fun verifyPinHash(enteredPin: String, expectedHash: String): Boolean {
        val clean = enteredPin.trim()
        if (clean.isBlank() || expectedHash.isBlank()) return false
        if (expectedHash.startsWith(V2_PREFIX)) {
            val payload = expectedHash.removePrefix(V2_PREFIX)
            val colonIdx = payload.indexOf(':')
            if (colonIdx <= 0 || colonIdx >= payload.lastIndex) return false
            val saltHex = payload.substring(0, colonIdx)
            val expectedDigest = payload.substring(colonIdx + 1)
            val computed = sha256Hex("$V2_PREFIX$saltHex:$clean")
            return MessageDigest.isEqual(
                computed.toByteArray(Charsets.UTF_8),
                expectedDigest.toByteArray(Charsets.UTF_8)
            )
        }
        return MessageDigest.isEqual(
            hashPin(clean).toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun getOrCreateAesKey(): SecretKey? {
        return runCatching {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            (keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey)?.let { return@runCatching it }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            generator.init(spec)
            generator.generateKey()
        }.getOrNull()
    }

    private fun encryptForPrefs(plain: String): String {
        val key = getOrCreateAesKey() ?: return plain
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            "$ENC_PREFIX$ivB64:$ctB64"
        }.getOrDefault(plain)
    }

    private fun decryptFromPrefs(stored: String): String? {
        if (!stored.startsWith(ENC_PREFIX)) return stored
        val body = stored.removePrefix(ENC_PREFIX)
        val colonIdx = body.indexOf(':')
        if (colonIdx <= 0) return null
        val ivB64 = body.substring(0, colonIdx)
        val ctB64 = body.substring(colonIdx + 1)
        return runCatching {
            val key = getOrCreateAesKey() ?: return null
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val ct = Base64.decode(ctB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        }.getOrNull()
    }

    fun isBiometricSupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = context.getSystemService(BiometricManager::class.java) ?: return false
            val canAuth = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            } else {
                @Suppress("DEPRECATION")
                manager.canAuthenticate()
            }
            return canAuth == BiometricManager.BIOMETRIC_SUCCESS
        }
        return context.packageManager.hasSystemFeature("android.hardware.fingerprint")
    }

    fun showBiometricPrompt(
        context: Context,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("Fingerprint unlock requires Android 9 or newer.")
            return
        }
        val executor = ContextCompat.getMainExecutor(context)
        val cancellationSignal = CancellationSignal()
        val builder = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButton(negativeButtonText, executor) { _, _ -> }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        }

        val prompt = builder.build()
        prompt.authenticate(
            cancellationSignal,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                    ) {
                        onError(errString?.toString() ?: "Biometric authentication failed.")
                    }
                }
            }
        )
    }
}
