package com.kiit.jansahayak.features.mitra

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

internal data class MitraVoice(
    val id: String, val locale: Locale, val quality: Int, val latency: Int
)

internal fun List<MitraVoice>.rankedFor(locale: Locale): List<MitraVoice> =
    filter { it.locale.language == locale.language }.sortedWith(
        compareByDescending<MitraVoice> { it.locale.country == locale.country }
            .thenByDescending { it.quality }.thenBy { it.latency }.thenBy { it.id }
    )

internal fun speechText(text: String): String = text
    .replace(Regex("""\[([^\]]+)]\(https?://[^)]+\)"""), "$1")
    .replace(Regex("""https?://\S+"""), "")
    .replace("**", "").replace("`", "")
    .replace(Regex("""(?m)^\s*[-*•#]+\s+"""), "")
    .replace(Regex("""\s*\n+\s*"""), " … ")
    .trim()

internal class MitraSpeech(context: Context) {
    private val settings = context.getSharedPreferences("mitra_speech", Context.MODE_PRIVATE)
    private var installed = emptyList<android.speech.tts.Voice>()

    fun load(engine: TextToSpeech): List<MitraVoice> {
        installed = runCatching {
            engine.voices.orEmpty().filter {
                !it.isNetworkConnectionRequired &&
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty() &&
                    it.locale.language in setOf("hi", "en")
            }
        }.getOrDefault(emptyList())
        return profiles()
    }

    private fun profiles() = installed.map { MitraVoice(it.name, it.locale, it.quality, it.latency) }

    fun preferred(tag: String) = settings.getString(tag, null)

    fun choose(tag: String, id: String?) {
        settings.edit().putString(tag, id).apply()
    }

    fun configure(engine: TextToSpeech, tag: String): Boolean {
        val locale = Locale.forLanguageTag(tag)
        val voices = profiles().rankedFor(locale)
        val selected = preferred(tag)
        val best = voices.firstOrNull { it.id == selected } ?: voices.firstOrNull()
        val voice = installed.firstOrNull { it.name == best?.id }
        if (voice != null && engine.setVoice(voice) == TextToSpeech.SUCCESS) return true
        // Some TTS engines implement only locale selection.
        return engine.setLanguage(locale) >= TextToSpeech.LANG_AVAILABLE
    }
}
