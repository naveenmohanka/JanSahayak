package com.kiit.jansahayak.features.mitra

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

internal data class AssistantVoiceUi(val enabled: Boolean, val listening: Boolean, val speaking: Boolean,
    val error: String?, val toggle: () -> Unit, val disable: () -> Unit)

@Composable
internal fun rememberAssistantVoice(vm: MitraAssistantViewModel, state: AssistantState, hi: Boolean): AssistantVoiceUi {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var enabled by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    var speaking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val language = if (hi) "hi-IN" else "en-IN"
    val controller = remember(context, vm) {
        MitraVoiceController(context, onResult = { text ->
            listening = false
            if (enabled) vm.addVoice(text)
        }, onError = { error = it; listening = false; speaking = false },
            onListeningChanged = { listening = it },
            onSpeakingChanged = { speaking = it })
    }
    fun stop() {
        enabled = false
        controller.cancelListening()
        controller.stopSpeaking()
        listening = false
        speaking = false
    }
    DisposableEffect(controller, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) stop()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            stop()
            controller.destroy()
        }
    }
    fun listen() {
        enabled = true
        error = null
        listening = true
        controller.startListening(language)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) listen()
        else if (!granted) error = if (hi) "माइक्रोफ़ोन की अनुमति चाहिए।" else "Microphone permission is required."
    }
    fun toggle() {
        if (listening || speaking) { stop(); return }
        if (state.busy) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) listen()
        else permission.launch(Manifest.permission.RECORD_AUDIO)
    }
    // Speak only fresh answers in an explicitly enabled voice session.
    var seen by remember { mutableIntStateOf(state.messages.size) }
    LaunchedEffect(state.messages.size) {
        if (state.messages.size > seen && enabled && state.messages.lastOrNull()?.role == "assistant") {
            speaking = true
            controller.speak(state.messages.last().content, language)
        }
        if (state.messages.isEmpty()) stop()
        seen = state.messages.size
    }
    return AssistantVoiceUi(enabled, listening, speaking, error, ::toggle, ::stop)
}

@Composable
internal fun AssistantComposer(state: AssistantState, hi: Boolean, voice: AssistantVoiceUi,
    change: (String) -> Unit, send: () -> Unit) {
    Surface(color = Color.White, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (voice.enabled) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(when {
                        voice.listening -> if (hi) "सुन रहा हूँ…" else "Listening…"
                        voice.speaking -> if (hi) "मित्र बोल रहा है…" else "Mitra is speaking…"
                        else -> if (hi) "वॉइस मोड चालू" else "Voice mode on"
                    }, Modifier.weight(1f), color = CivicGreen)
                    TextButton(onClick = voice.disable) { Text(if (hi) "बंद करें" else "End voice mode") }
                }
            }
            voice.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(onClick = voice.toggle, enabled = !state.busy || voice.listening || voice.speaking,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = CivicMint),
                    modifier = Modifier.size(48.dp).semantics { contentDescription = if (hi) "बोलें" else "Voice input" }) {
                    CivicIcon(if (voice.listening || voice.speaking) "stop" else "mic", CivicGreen)
                }
                OutlinedTextField(state.input, change, enabled = !state.busy, maxLines = 3,
                    modifier = Modifier.weight(1f).testTag("mitra_assistant_input"),
                    placeholder = { Text(if (hi) "मित्र से पूछें…" else "Ask Mitra…") },
                    shape = RoundedCornerShape(22.dp))
                FilledIconButton(onClick = send,
                    enabled = state.input.isNotBlank() && !state.busy && !voice.listening && !voice.speaking,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = CivicGreen),
                    modifier = Modifier.size(48.dp).semantics { contentDescription = if (hi) "भेजें" else "Send message" }) {
                    CivicIcon("send", Color.White)
                }
            }
        }
    }
}
