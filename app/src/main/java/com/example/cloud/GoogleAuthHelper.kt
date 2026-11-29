package com.example.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.MutableContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object GoogleAuthHelper {
    private const val TAG = "Auth"

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val activity = context.findActivity()
                val promptContext: Context = activity?.let(::MutableContextWrapper) ?: context
                val cred = credentialManager.getCredential(promptContext, request).credential
                val token = extractGoogleIdToken(cred)
                if (!token.isNullOrBlank()) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    withContext(Dispatchers.Main) {
                        onAuthSuccess()
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        onUnauthenticated()
                    }
                }
            } catch (e: CancellationException) {
                if (!coroutineContext.isActive) throw e
                withContext(Dispatchers.Main) {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    onUnauthenticated()
                }
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: (String?) -> Unit = {}
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id).trim()
        } catch (_: Exception) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }
        if (clientId.isEmpty()) {
            onAuthError("Google Sign-In Web Client ID is empty.")
            return
        }
        val activity = context.findActivity()
        if (activity == null) {
            onAuthError("Unable to start Google Sign-In from current screen context.")
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        val promptContext = MutableContextWrapper(activity)

        scope.launch {
            try {
                val response = credentialManager.getCredential(
                    context = promptContext,
                    request = request
                )
                val token = extractGoogleIdToken(response.credential)
                if (token.isNullOrBlank()) {
                    withContext(Dispatchers.Main) {
                        onAuthError("Unexpected credential type returned from Google Sign-In.")
                    }
                    return@launch
                }

                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .await()
                val signedInUser = authResult.user ?: Firebase.auth.currentUser
                withContext(Dispatchers.Main) {
                    if (signedInUser != null) {
                        onAuthSuccess(signedInUser)
                    } else {
                        onAuthError("Google sign-in completed, but Firebase user session was unavailable.")
                    }
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    onAuthCancelled(e.errorMessage?.toString() ?: e.message)
                }
            } catch (e: NoCredentialException) {
                Log.w(TAG, "No Google account credential available: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    onAuthError("No Google account is available on this device. Please add or sign in to a Google account in Settings.")
                }
            } catch (e: GetCredentialInterruptedException) {
                Log.w(TAG, "Google Sign-In interrupted: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    onAuthError("Google Sign-In was interrupted. Please try again.")
                }
            } catch (e: GetCredentialProviderConfigurationException) {
                Log.e(TAG, "Credential provider configuration missing", e)
                withContext(Dispatchers.Main) {
                    onAuthError("Google Play Services Credential Manager is unavailable on this device.")
                }
            } catch (e: GetCredentialUnsupportedException) {
                Log.e(TAG, "Credential Manager unsupported on device", e)
                withContext(Dispatchers.Main) {
                    onAuthError("Google Sign-In is not supported on this device.")
                }
            } catch (e: GoogleIdTokenParsingException) {
                Log.e(TAG, "Failed to parse Google ID token", e)
                withContext(Dispatchers.Main) {
                    onAuthError("Received an invalid Google ID token. Please try again.")
                }
            } catch (e: GetCredentialException) {
                Log.e(TAG, "Credential Manager error (${e.type}): ${e.errorMessage}", e)
                withContext(Dispatchers.Main) {
                    onAuthError(e.errorMessage?.toString() ?: e.localizedMessage ?: "Google Sign-In failed")
                }
            } catch (e: CancellationException) {
                if (!coroutineContext.isActive) throw e
                Log.w(TAG, "Firebase sign-in task cancelled: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    onAuthCancelled(e.message)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                withContext(Dispatchers.Main) {
                    onAuthError(e.localizedMessage ?: "Google Sign-In failed")
                }
            }
        }
    }

    private fun extractGoogleIdToken(credential: androidx.credentials.Credential): String? {
        return when (credential) {
            is GoogleIdTokenCredential -> credential.idToken
            is CustomCredential -> {
                if (credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    GoogleIdTokenCredential.createFrom(credential.data).idToken
                } else {
                    null
                }
            }
            else -> null
        }
    }

    suspend fun signOut(
        credentialManager: CredentialManager,
        beforeAuthSignOut: suspend () -> Unit = {}
    ) {
        withContext(NonCancellable) {
            try {
                beforeAuthSignOut()
            } catch (e: Exception) {
                Log.w(TAG, "Failed pre-signOut cleanup: ${e.message}")
            }
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
            }
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
