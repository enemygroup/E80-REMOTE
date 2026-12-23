package com.e80.remote.ui

import android.Manifest
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.e80.neumorph.NeuButton
import com.e80.neumorph.NeuCard
import com.e80.neumorph.NeuPalette
import com.e80.remote.viewmodel.Conn
import com.e80.remote.viewmodel.RemoteUiState
import com.e80.remote.viewmodel.RemoteViewModel
import com.e80.shared.protocol.Action
import java.util.Locale

private data class VoiceCommand(val action: Action?, val reply: String)

/** Small offline command parser. Unsupported phrases are reported rather than silently ignored. */
private fun parseVoiceCommand(raw: String): VoiceCommand {
    val text = raw.trim().lowercase(Locale.ROOT)
    return when {
        text.contains("volume up") || text.contains("आवाज़ बढ़ाओ") || text.contains("आवाज बढ़ाओ") || text.contains("आवाज badhao") ->
            VoiceCommand(Action.VOLUME_UP, "Volume up")
        text.contains("volume down") || text.contains("आवाज़ कम") || text.contains("आवाज कम") || text.contains("आवाज ghatao") ->
            VoiceCommand(Action.VOLUME_DOWN, "Volume down")
        text == "mute" || text.contains("टीवी की आवाज बंद") || text.contains("आवाज बंद करो") || text.contains("mute karo") ->
            VoiceCommand(Action.MUTE, "Mute")
        text == "back" || text.contains("पीछे जाओ") || text.contains("वापस जाओ") ->
            VoiceCommand(Action.BACK, "Back")
        text == "home" || text.contains("होम") || text.contains("घर जाओ") ->
            VoiceCommand(Action.HOME, "Home")
        else -> VoiceCommand(null, "I heard you, but this command is not supported yet.")
    }
}

@Composable
fun VoiceControlScreen(vm: RemoteViewModel, state: RemoteUiState, onBack: () -> Unit) {
    val context = LocalContext.current
    var language by rememberSaveable { mutableStateOf("hi-IN") }
    var recognized by rememberSaveable { mutableStateOf("") }
    var response by rememberSaveable { mutableStateOf("Choose a language and tap Listen.") }
    var listening by rememberSaveable { mutableStateOf(false) }
    val tts = remember {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                // TTS is used only for short, on-device feedback after the user starts voice control.
            }
        }
    }
    DisposableEffect(tts) { onDispose { tts.stop(); tts.shutdown() } }

    val speechResult = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        listening = false
        val phrase = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
        recognized = phrase
        if (phrase.isBlank()) {
            response = "No speech was recognized. Try again."
        } else {
            val parsed = parseVoiceCommand(phrase)
            response = if (parsed.action != null) {
                if (state.conn == Conn.CONNECTED) {
                    vm.sendAction(parsed.action)
                    parsed.reply
                } else "Connect to E80 RECEIVER before sending commands."
            } else parsed.reply
            tts.language = if (language == "hi-IN") Locale.forLanguageTag("hi-IN") else Locale.US
            tts.speak(response, TextToSpeech.QUEUE_FLUSH, null, "e80-voice-feedback")
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceRecognition(context, language, speechResult) { listening = it }
        else response = "Microphone permission is required only while you use voice control."
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader("Voice Assistant", onBack)
        NeuCard {
            Text("Voice control", style = MaterialTheme.typography.titleLarge, color = NeuPalette.Accent)
            Text("Speech is processed by the Android speech service. E80 does not record in the background.", color = NeuPalette.TextDim)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeuButton("हिन्दी", { language = "hi-IN" }, Modifier.weight(1f), accent = if (language == "hi-IN") NeuPalette.Accent else NeuPalette.TextDim)
                NeuButton("English", { language = "en-US" }, Modifier.weight(1f), accent = if (language == "en-US") NeuPalette.Accent else NeuPalette.TextDim)
            }
            NeuButton(
                if (listening) "Listening…" else "●  Listen",
                {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (granted) startVoiceRecognition(context, language, speechResult) { listening = it }
                    else permission.launch(Manifest.permission.RECORD_AUDIO)
                },
                Modifier.fillMaxWidth(),
                enabled = !listening
            )
        }
        NeuCard {
            Text("Recognized speech", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            Text(recognized.ifBlank { "Your recognized words will appear here." })
            Text("Assistant response", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            Text(response, color = NeuPalette.TextDim)
            state.commandError?.let { Text(it, color = NeuPalette.Error) }
        }
        NeuCard {
            Text("Supported offline commands", style = MaterialTheme.typography.titleMedium, color = NeuPalette.Accent)
            Text("Volume up · Volume down · Mute · Back · Home")
            Text("Open YouTube, app search and media voice commands need additional TV-side support and are not advertised as working.", color = NeuPalette.TextDim)
        }
    }
}

private fun startVoiceRecognition(
    context: android.content.Context,
    language: String,
    launcher: androidx.activity.compose.ManagedActivityResultLauncher<Intent, androidx.activity.result.ActivityResult>,
    setListening: (Boolean) -> Unit
) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        putExtra(RecognizerIntent.EXTRA_PROMPT, if (language == "hi-IN") "E80 के लिए बोलें" else "Speak a command for E80")
    }
    runCatching {
        setListening(true)
        launcher.launch(intent)
    }.onFailure {
        setListening(false)
    }
}
