package com.e80.remote.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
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

/** Voice Control, laid out like the mockup: big mic, waveform, "Speak Now…" and Cancel. */
@Composable
fun VoiceControlScreen(vm: RemoteViewModel, state: RemoteUiState, onBack: () -> Unit) {
    val context = LocalContext.current
    var language by rememberSaveable { mutableStateOf("hi-IN") }
    var recognized by rememberSaveable { mutableStateOf("") }
    var response by rememberSaveable { mutableStateOf("Tap the mic and speak.") }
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

    fun listen() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) startVoiceRecognition(context, language, speechResult) { listening = it }
        else permission.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopBar("Voice Control", onBack)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            GlowPill("हिन्दी", { language = "hi-IN" }, Modifier.weight(1f), selected = language == "hi-IN", fontSize = 13.sp)
            GlowPill("English", { language = "en-US" }, Modifier.weight(1f), selected = language == "en-US", fontSize = 13.sp)
        }

        Spacer16()

        Box(
            modifier = Modifier
                .size(170.dp)
                .clip(CircleShape)
                .background(PanelColor, CircleShape)
                .border(2.dp, Color.White, CircleShape)
                .clickable(enabled = !listening) { listen() },
            contentAlignment = Alignment.Center
        ) {
            Text("🎙", fontSize = 56.sp)
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(10, 22, 36, 52, 30, 60, 42, 26, 14, 34, 48, 20, 12).forEach { h ->
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(h.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (listening) Color.White else Color(0xFF555555))
                )
            }
        }

        Text(
            if (listening) "Listening…" else "Speak Now…",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .border(1.5.dp, Color(0xFFEDEDED), RoundedCornerShape(50))
                .background(PanelColor, RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "e.g.   Volume up  ·  Mute  ·  Home",
                color = Color.White,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }

        Panel {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("You said", color = Dim, fontSize = 12.sp)
                Text(recognized.ifBlank { "Your words will appear here." }, color = Color.White, fontSize = 14.sp)
                Text("Response", color = Dim, fontSize = 12.sp)
                Text(response, color = Color.White, fontSize = 14.sp)
                state.commandError?.let { Text(it, color = NeuPalette.Error, fontSize = 12.sp) }
            }
        }

        Text(
            "Speech is processed by the Android speech service. Only volume up/down, mute, back and home work offline.",
            color = Dim,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )

        GlowPill("✕  Cancel", onBack, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Spacer16() {
    Box(Modifier.height(8.dp))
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
