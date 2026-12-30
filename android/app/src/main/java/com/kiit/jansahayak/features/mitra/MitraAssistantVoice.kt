package com.kiit.jansahayak.features.mitra

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

internal enum class AssistantVoiceMode { OFF, MANUAL, HANDS_FREE, PAUSED }

internal data class AssistantVoiceUi(
    val mode: AssistantVoiceMode,
    val listening: Boolean,
    val speaking: Boolean,
    val error: String?,
    val toggle: () -> Unit,
    val startHandsFree: () -> Unit,
    val disable: () -> Unit,
    val level: () -> Float = { 0f },
    val options: List<MitraVoice> = emptyList(),
    val selected: String? = null,
    val preview: (String?) -> Unit = {},
    val interrupt: () -> Unit = {}
) {
    val enabled get() = mode != AssistantVoiceMode.OFF
    val handsFree get() = mode == AssistantVoiceMode.HANDS_FREE
}

/** Voice is always opt-in; an automatic next turn is allowed only before review. */
internal fun canContinueHandsFree(mode: AssistantVoiceMode, draft: AssistantDraft,
    busy: Boolean, input: String, foreground: Boolean): Boolean =
    mode == AssistantVoiceMode.HANDS_FREE && draft.nextField() != "review" &&
        !busy && input.isBlank() && foreground

@Composable
internal fun rememberAssistantVoice(vm: MitraAssistantViewModel, state: AssistantState, hi: Boolean): AssistantVoiceUi {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestHi by rememberUpdatedState(hi)
    var mode by remember { mutableStateOf(AssistantVoiceMode.OFF) }
    var listening by remember { mutableStateOf(false) }
    var speaking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var resumeAfterSpeech by remember { mutableStateOf(false) }
    var nextTurn by remember { mutableStateOf(false) }
    var permissionMode by remember { mutableStateOf<AssistantVoiceMode?>(null) }
    val language = if (hi) "hi-IN" else "en-IN"
    var level by remember { mutableFloatStateOf(0f) }
    var ready by remember { mutableStateOf(false) }
    val controller = remember(context, vm) {
        MitraVoiceController(context, onResult = { text ->
            listening = false
            val current = vm.state.value
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                mode = AssistantVoiceMode.OFF
            } else if (canContinueHandsFree(mode, current.draft, current.busy, current.input, true)) {
                vm.addVoice(text)
                vm.send(latestHi)
            } else if (mode != AssistantVoiceMode.OFF) {
                vm.addVoice(text)
                if (mode == AssistantVoiceMode.HANDS_FREE) mode = AssistantVoiceMode.PAUSED
            }
        }, onError = {
            error = it
            listening = false
            speaking = false
            resumeAfterSpeech = false
            nextTurn = false
            if (mode == AssistantVoiceMode.HANDS_FREE) mode = AssistantVoiceMode.PAUSED
        }, onLevel = { level = it }, onVoices = { ready = it },
        onListeningChanged = { listening = it }, onSpeakingChanged = { active ->
            speaking = active
            if (!active && resumeAfterSpeech) {
                resumeAfterSpeech = false
                nextTurn = true
            }
        })
    }
    fun stop(target: AssistantVoiceMode = AssistantVoiceMode.OFF) {
        mode = target
        resumeAfterSpeech = false
        nextTurn = false
        permissionMode = null
        controller.cancelListening()
        controller.stopSpeaking()
        listening = false
        speaking = false
    }
    DisposableEffect(controller, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP ||
                (event == Lifecycle.Event.ON_PAUSE && permissionMode == null)) stop()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            stop()
            controller.destroy()
        }
    }
    fun listen(target: AssistantVoiceMode) {
        mode = target
        level = 0f
        error = null
        nextTurn = false
        resumeAfterSpeech = false
        listening = true
        controller.startListening(language)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val target = permissionMode
        permissionMode = null
        if (granted && target != null && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            val current = vm.state.value
            if (!current.busy && (target != AssistantVoiceMode.HANDS_FREE ||
                    canContinueHandsFree(target, current.draft, current.busy, current.input, true))) listen(target)
        } else if (granted && target != null) {
            error = if (hi) "अनुमति मिल गई। शुरू करने के लिए फिर माइक्रोफ़ोन दबाएँ।" else "Permission granted. Tap the microphone again to start."
        } else if (!granted) {
            error = if (hi) "माइक्रोफ़ोन की अनुमति चाहिए।" else "Microphone permission is required."
        }
    }
    fun start(target: AssistantVoiceMode) {
        if (state.busy || listening || speaking || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        if (target == AssistantVoiceMode.HANDS_FREE &&
            !canContinueHandsFree(target, state.draft, state.busy, state.input, true)) {
            error = if (hi) "पहले लिखे हुए संदेश या पुष्टि को पूरा करें।" else "Finish your draft or review before starting hands-free."
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            listen(target)
        } else {
            permissionMode = target
            permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    fun toggle() {
        if (listening || speaking || mode == AssistantVoiceMode.HANDS_FREE) stop(AssistantVoiceMode.PAUSED)
        else start(AssistantVoiceMode.MANUAL)
    }
    var seen by remember { mutableIntStateOf(state.messages.size) }
    LaunchedEffect(state.messages.size) {
        if (state.messages.size < seen) stop()
        if (state.messages.size > seen &&
            (mode == AssistantVoiceMode.HANDS_FREE || mode == AssistantVoiceMode.MANUAL) &&
            state.messages.lastOrNull()?.role == "assistant" &&
            lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            val review = state.draft.nextField() == "review"
            resumeAfterSpeech = mode == AssistantVoiceMode.HANDS_FREE && !review
            if (review && mode == AssistantVoiceMode.HANDS_FREE) mode = AssistantVoiceMode.PAUSED
            speaking = true
            controller.speak(state.messages.last().content, language)
        }
        seen = state.messages.size
    }
    LaunchedEffect(nextTurn, state.busy, state.draft, state.input) {
        if (!nextTurn || state.busy) return@LaunchedEffect
        if (canContinueHandsFree(mode, state.draft, state.busy, state.input,
                lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            listen(AssistantVoiceMode.HANDS_FREE)
        } else {
            nextTurn = false
            if (mode == AssistantVoiceMode.HANDS_FREE) mode = AssistantVoiceMode.PAUSED
        }
    }
    // Switching language ends a running session; restart explicitly with the new language.
    LaunchedEffect(language) { stop() }
    val options = remember(controller, ready, language) {
        controller.voices.rankedFor(java.util.Locale.forLanguageTag(language))
    }
    var selected by remember(controller, language) { mutableStateOf(controller.speech.preferred(language)) }
    return AssistantVoiceUi(mode, listening, speaking, error, ::toggle,
        { if (speaking) stop(); start(AssistantVoiceMode.HANDS_FREE) }, { stop(); error = null },
        level = { level }, options = options, selected = selected,
        preview = { id ->
            if (mode == AssistantVoiceMode.OFF && !listening && !state.busy) {
                selected = id
                controller.speech.choose(language, id)
                error = null
                speaking = true
                controller.speak(if (hi) "नमस्ते! मैं मित्र हूँ। बताइए, मैं आपकी क्या मदद करूँ?"
                    else "Hi, I'm Mitra. Tell me, what can I help you with today?", language)
            }
        },
        interrupt = {
            if (mode == AssistantVoiceMode.HANDS_FREE && speaking && !state.busy) {
                stop()
                start(AssistantVoiceMode.HANDS_FREE)
            }
        })
}
