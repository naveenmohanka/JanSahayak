
package com.kiit.jansahayak.features.mitra

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener

class MitraVoiceController(
    context: Context,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit = {},
    private val onLevel: (Float) -> Unit = {},
    private val onVoices: (Boolean) -> Unit = {},
    private val onSpeakingChanged: (Boolean) -> Unit = {}
) : RecognitionListener, TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext

    private val mainHandler = Handler(Looper.getMainLooper())
    private var destroyed = false
    private var recognitionActive = false
    private var speechId = 0
    private var recognizer: SpeechRecognizer? = null
    internal val speech = MitraSpeech(appContext)
    internal var voices = emptyList<MitraVoice>()
        private set
    private var initFailed = false
    private var textToSpeech: TextToSpeech? =
        TextToSpeech(appContext, this)

    private var ttsReady = false
    private var pendingSpeech: Pair<String, String>? = null

    fun startListening(languageTag: String) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError("Speech recognition is unavailable on this device.")
            return
        }

        try {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                recognizer?.setRecognitionListener(this)
            }

            stopSpeaking()

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }

            recognitionActive = true
            recognizer?.startListening(intent)
        } catch (error: Exception) {
            recognitionActive = false
            onListeningChanged(false)
            onError(error.message ?: "Unable to start voice recognition.")
        }
    }

    fun stopListening() {
        recognizer?.stopListening()
    }

    fun cancelListening() {
        val active = recognitionActive
        recognitionActive = false
        if (active) recognizer?.cancel()
        onListeningChanged(false)
    }

    fun speak(text: String, languageTag: String) {
        val spoken = speechText(text)
        if (spoken.isBlank() || initFailed) {
            onError("Voice unavailable. Please read the reply in the chat.")
            return
        }

        if (!ttsReady) {
            pendingSpeech = text to languageTag
            return
        }

        pendingSpeech = null

        val engine = textToSpeech ?: return
        if (!speech.configure(engine, languageTag)) {
            onError("Selected voice language is not supported on this device.")
            return
        }

        val speakResult = engine.speak(
            spoken,
            TextToSpeech.QUEUE_FLUSH,
            null,
            (++speechId).toString()
        )
        if (speakResult != TextToSpeech.SUCCESS) onError("Unable to play Mitra's voice response.")
    }

    fun stopSpeaking() {
        pendingSpeech = null
        speechId++
        textToSpeech?.stop()
        onSpeakingChanged(false)
    }

    fun destroy() {
        destroyed = true
        recognitionActive = false
        mainHandler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        recognizer = null

        pendingSpeech = null
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        ttsReady = false
    }

    override fun onInit(status: Int) {
        if (destroyed) return
        ttsReady = status == TextToSpeech.SUCCESS

        if (!ttsReady) {
            initFailed = true
            if (pendingSpeech != null) onError("Text-to-speech initialization failed.")
            pendingSpeech = null
            return
        }

        voices = speech.load(textToSpeech ?: return)
        onVoices(true)
        textToSpeech?.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    mainHandler.post { if (!destroyed && utteranceId == speechId.toString()) onSpeakingChanged(true) }
                }

                override fun onDone(utteranceId: String?) {
                    mainHandler.post { if (!destroyed && utteranceId == speechId.toString()) onSpeakingChanged(false) }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post {
                        if (!destroyed && utteranceId == speechId.toString()) {
                            onSpeakingChanged(false)
                            onError("Unable to play Mitra's voice response.")
                        }
                    }
                }
            }
        )

        pendingSpeech?.let { (text, language) ->
            speak(text, language)
        }
    }

    override fun onReadyForSpeech(params: Bundle?) {
        if (recognitionActive && !destroyed) onListeningChanged(true)
    }

    override fun onBeginningOfSpeech() {
        if (recognitionActive && !destroyed) onListeningChanged(true)
    }

    override fun onEndOfSpeech() {
        // Keep the input busy until the final recognition result or error arrives.
    }

    override fun onResults(results: Bundle?) {
        if (!recognitionActive || destroyed) return
        recognitionActive = false
        onListeningChanged(false)

        val spokenText = results
            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()

        if (!spokenText.isNullOrBlank()) {
            onResult(spokenText)
        } else {
            onError("I couldn't understand. Please try again.")
        }
    }

    override fun onError(error: Int) {
        if (!recognitionActive || destroyed) return
        recognitionActive = false
        onListeningChanged(false)

        onError(
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH ->
                    "No speech detected. Please try again."

                SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "Listening timed out. Please try again."

                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Speech recognition network error."

                SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                    "Speech recognizer is busy. Try again."

                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "Microphone permission is required."

                else -> "Voice recognition failed. Please try again."
            }
        )
    }

    override fun onRmsChanged(rmsdB: Float) {
        if (recognitionActive && !destroyed && rmsdB.isFinite()) onLevel(((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
    }
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onPartialResults(partialResults: Bundle?) {}
    override fun onEvent(eventType: Int, params: Bundle?) {}
}
