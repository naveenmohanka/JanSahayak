package com.kiit.jansahayak.features.mitra

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.theme.*
import kotlin.math.abs
import kotlin.math.sin

@Composable
internal fun LiveSetup(hi: Boolean, voice: AssistantVoiceUi, close: () -> Unit) {
    fun dismiss() {
        voice.disable()
        close()
    }
    AlertDialog(
        onDismissRequest = ::dismiss,
        title = { Text(if (hi) "मित्र लाइव" else "Mitra Live", color = CivicDeep) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (hi) "आवाज़ चुनकर सुनें" else "Select a voice to hear it",
                    style = MaterialTheme.typography.titleMedium, color = CivicDeep)
                val choice = voice.options.firstOrNull { it.id == voice.selected }
                LazyRow(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(choice == null, { voice.preview(null) },
                            { Text(if (hi) "अपने आप" else "Auto") })
                    }
                    itemsIndexed(voice.options) { i, option ->
                        FilterChip(choice == option, { voice.preview(option.id) }, {
                            Text("${option.locale.toLanguageTag()} · ${i + 1}")
                        })
                    }
                }
                Text(if (hi) "चुनाव इस फ़ोन पर सहेजा जाता है। उपलब्ध आवाज़ें फ़ोन पर निर्भर हैं।"
                    else "Your selection is saved on this phone. Voices depend on the speech engine.",
                    style = MaterialTheme.typography.bodySmall, color = CivicMuted)
                if (voice.speaking) TextButton(onClick = voice.disable) {
                    Text(if (hi) "नमूना रोकें" else "Stop preview")
                }
                voice.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Text(if (hi) "शुरू करने पर आपकी बात अपने आप भेजी जाएगी। हर जवाब के बाद माइक फिर खुलेगा। खोज से पहले आप पुष्टि करेंगे।"
                    else "When you start, recognized speech is sent automatically. The mic reopens after each reply. You confirm the search yourself.")
                Text(if (hi) "इंटरनेट की ज़रूरत है। फ़ोन की वॉइस सेवा ऑनलाइन हो सकती है। आधार या बैंक की जानकारी न बोलें।"
                    else "Requires internet. Your phone’s speech service may process audio online. Keep Aadhaar and bank details private.")
            }
        },
        confirmButton = {
            Button(onClick = { close(); voice.startHandsFree() }, modifier = Modifier.testTag("live_start")) {
                Text(if (hi) "शुरू करें" else "Start Live")
            }
        },
        dismissButton = { TextButton(onClick = ::dismiss) { Text(if (hi) "बंद करें" else "Close") } }
    )
}

@Composable
internal fun LiveControls(hi: Boolean, voice: AssistantVoiceUi, busy: Boolean) {
    Surface(color = CivicDeep, shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().padding(12.dp).testTag("mitra_live_session")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (hi) "मित्र लाइव" else "Mitra Live", color = CivicGold, style = MaterialTheme.typography.titleMedium)
                    Text(when {
                        voice.listening -> if (hi) "सुन रहा हूँ…" else "Listening…"
                        voice.speaking -> if (hi) "मित्र बोल रहा है…" else "Speaking…"
                        busy -> if (hi) "सोच रहा हूँ…" else "Thinking…"
                        else -> if (hi) "तैयार हूँ" else "Ready"
                    }, color = Color.White)
                }
                LiveWave(voice)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = if (voice.speaking && !busy) voice.interrupt else voice.toggle,
                    colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)) {
                    Text(if (voice.speaking && !busy) {
                        if (hi) "अब बोलें" else "Talk now"
                    } else if (hi) "रोकें" else "Pause")
                }
                TextButton(onClick = voice.disable) { Text(if (hi) "समाप्त करें" else "End Live", color = Color.White) }
            }
        }
    }
}

@Composable
private fun LiveWave(voice: AssistantVoiceUi) {
    val transition = rememberInfiniteTransition(label = "Live")
    val phase by transition.animateFloat(0f, 6.2831855f,
        infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "Wave")
    Canvas(Modifier.width(106.dp).height(40.dp)) {
        val amplitude = if (voice.listening) .16f + voice.level() * .84f else if (voice.speaking) .82f else .32f
        repeat(17) { i ->
            val x = (i + .5f) * size.width / 17
            val height = size.height * (.05f + .37f * amplitude * abs(sin(phase + i * .52f)))
            drawLine(if (voice.listening) CivicGold else CivicMint, Offset(x, center.y - height),
                Offset(x, center.y + height), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}
