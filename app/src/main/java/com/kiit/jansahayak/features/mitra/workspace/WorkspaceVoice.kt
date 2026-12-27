package com.kiit.jansahayak.features.mitra.workspace

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.kiit.jansahayak.ui.theme.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

internal data class WorkspaceVoice(val listen: () -> Unit, val read: (String) -> Unit, val stop: () -> Unit)

@Composable
internal fun workspaceVoice(hi: Boolean, command: (String) -> Unit): WorkspaceVoice {
    val context = LocalContext.current
    val latest by rememberUpdatedState(command)
    var speech by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(latest)
        }
    }
    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status -> ready = status == TextToSpeech.SUCCESS }
        speech = engine
        onDispose { engine.stop(); engine.shutdown(); speech = null }
    }
    return WorkspaceVoice(
        listen = {
            speech?.stop()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (hi) "hi-IN" else "en-IN")
            runCatching { launcher.launch(intent) }
        },
        read = { text ->
            if (ready) {
                speech?.language = if (hi) Locale("hi", "IN") else Locale("en", "IN")
                speech?.speak(text.take(1400), TextToSpeech.QUEUE_FLUSH, null, "workspace")
            }
        },
        stop = { speech?.stop() }
    )
}

@Composable
internal fun WorkspaceVoiceControls(hi: Boolean, voice: WorkspaceVoice, summary: String) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        color = Color.White, border = BorderStroke(1.dp, CivicLine)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (hi) "आवाज़ से परिवार, डैशबोर्ड या स्मृति बोलें। पहचान सेवा ऑडियो प्रोसेस कर सकती है।"
                else "Say family, dashboard or memory. Your speech provider may process audio.",
                style = MaterialTheme.typography.bodySmall, color = CivicMuted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = voice.listen, modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)) {
                    Text(if (hi) "बोलें" else "Speak", textAlign = TextAlign.Center)
                }
                OutlinedButton(onClick = { voice.read(summary.ifBlank { if (hi) "अभी कोई योजना नहीं है।" else "No saved plans yet." }) },
                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)) {
                    Text(if (hi) "सुनें" else "Read aloud", textAlign = TextAlign.Center)
                }
                TextButton(onClick = voice.stop, modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)) {
                    Text(if (hi) "रोकें" else "Stop", textAlign = TextAlign.Center)
                }
            }
        }
    }
}
