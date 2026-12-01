package com.example.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage

data class VoiceQuickEntryParse(
    val namePart: String,
    val amount: Long?
)

fun parseVoiceQuickEntry(spokenText: String): VoiceQuickEntryParse {
    val clean = spokenText.trim()
    if (clean.isEmpty()) return VoiceQuickEntryParse("", null)
    val tokens = clean.split(Regex("\\s+"))
    val numericToken = tokens.lastOrNull { token ->
        val digitsOnly = token.replace(",", "")
        digitsOnly.isNotEmpty() && digitsOnly.all(Char::isDigit)
    } ?: tokens.firstOrNull { token ->
        val digitsOnly = token.replace(",", "")
        digitsOnly.isNotEmpty() && digitsOnly.all(Char::isDigit)
    }

    val amount = numericToken?.replace(",", "")?.toLongOrNull()
    val namePart = if (numericToken != null) {
        tokens.filterNot { it == numericToken }.joinToString(" ").trim()
    } else {
        clean
    }
    return VoiceQuickEntryParse(namePart = namePart, amount = amount)
}

@Composable
fun rememberVoiceInputLauncher(
    prompt: String,
    onResult: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val latestOnResult by rememberUpdatedState(onResult)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                latestOnResult(spoken)
            }
        }
    }

    return {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                when (language) {
                    AppLanguage.ENGLISH -> "en-US"
                    AppLanguage.URDU -> "ur-PK"
                    AppLanguage.HINDI -> "hi-IN"
                }
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        }
        try {
            launcher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                language.pick(
                    "Voice typing service is not available on this device.",
                    "اس ڈیوائس پر وائس ٹائپنگ دستیاب نہیں ہے",
                    "इस डिवाइस पर वॉइस टाइपिंग उपलब्ध नहीं है।"
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
