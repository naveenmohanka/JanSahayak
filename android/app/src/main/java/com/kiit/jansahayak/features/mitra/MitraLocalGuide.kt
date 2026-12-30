package com.kiit.jansahayak.features.mitra

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.repository.*
import com.kiit.jansahayak.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
internal fun LocalGuideButtons(hi: Boolean, open: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilledTonalButton(onClick = { open(true) }, modifier = Modifier.weight(1f).testTag("mitra_events")) {
            Text(if (hi) "जीवन के पड़ाव" else "Life events")
        }
        OutlinedButton(onClick = { open(false) }, modifier = Modifier.weight(1f).testTag("mitra_offline")) {
            Text(if (hi) "ऑफ़लाइन" else "Offline mode", color = CivicGreen)
        }
    }
}

@Composable
internal fun MitraLocalGuide(
    hi: Boolean, events: Boolean, close: () -> Unit, ask: (String) -> Unit,
    repository: SchemeRepository = AppContainer.schemeRepository
) {
    BackHandler(onBack = close)
    var event by rememberSaveable { mutableStateOf<LifeEvent?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var saved by remember { mutableStateOf(CatalogueSnapshot()) }
    var refresh by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(repository, refresh) {
        loading = true
        val live = if (refresh > 0) withContext(Dispatchers.IO) { repository.getCatalogue(true) } else null
        saved = repository.offlineCatalogue()
        failed = live != null && (live.source != CatalogueSource.LIVE || saved.fetchedAtMillis != live.fetchedAtMillis)
        loading = false
    }
    val matches by produceState(emptyList<Scheme>(), saved, event, query) {
        value = emptyList()
        val schemes = saved.schemes
        val topic = event
        val term = query
        value = withContext(Dispatchers.Default) { localMatches(schemes, topic, term) }
    }
    val title = if (events) {
        if (hi) "जीवन के पड़ाव" else "Life event assistant"
    } else if (hi) "ऑफ़लाइन मोड" else "Offline mode"
    Column(Modifier.fillMaxSize().background(mitraPageBrush()).safeDrawingPadding().imePadding()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = close) { Text(if (hi) "वापस" else "Back", color = CivicGreen) }
            Text(title, color = CivicDeep, style = MaterialTheme.typography.titleLarge)
        }
        LazyColumn(Modifier.fillMaxSize().testTag("local_guide"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (events) item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (hi) "आपके जीवन में क्या बदल रहा है?" else "What’s changing in your life?",
                        style = MaterialTheme.typography.titleMedium, color = CivicDeep)
                    LifeChoices(hi, event) { event = it; query = "" }
                    event?.let { selected ->
                        Text(selected.question(hi), color = CivicInk)
                        Button(onClick = { ask(selected.question(hi)) }, modifier = Modifier.testTag("event_draft")) {
                            Text(if (hi) "मित्र में सवाल लिखें" else "Draft in Ask Mitra")
                        }
                    }
                }
            }
            item {
                Surface(color = CivicMint, shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        val date = saved.fetchedAtMillis?.let { DateFormat.getDateTimeInstance(
                            DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it)) }
                        if (date != null) {
                            Text(if (hi) "फ़ोन पर सहेजा गया • $date" else "Saved on this phone • $date", color = CivicDeep)
                            Text(if (hi) "आवेदन से पहले शर्तें और तारीखें जाँचें।" else
                                "Check current dates and requirements before applying.", color = CivicInk)
                        } else if (!loading) {
                            Text(if (hi) "इंटरनेट से जुड़कर पहले योजना सूची डाउनलोड करें।" else
                                "Bihar student guides are included. Connect to download the full catalogue.", color = CivicInk)
                        }
                        if (loading) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            if (refresh > 0) Text(if (hi) "सूची अपडेट हो रही है। सहेजी हुई सूची उपलब्ध है।"
                                else "Updating online. You can keep reading offline.", color = CivicDeep)
                        }
                        if (failed) Text(if (hi) "नई सूची सेव नहीं हुई।" else "Couldn’t save an update.",
                            color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { refresh++ }, enabled = !loading, modifier = Modifier.testTag("offline_sync")) {
                            Text(if (failed) {
                                if (hi) "फिर प्रयास करें" else "Retry update"
                            } else if (hi) "इंटरनेट से सूची अपडेट करें" else "Update from internet", color = CivicGreen)
                        }
                    }
                }
            }
            if (!events && query.isBlank()) item { StudentGuide(hi) }
            if (saved.schemes.isNotEmpty()) {
                item {
                    OutlinedTextField(query, { query = it.take(150) }, singleLine = true,
                        label = { Text(if (hi) "फ़ोन पर खोजें" else "Search on this phone") },
                        modifier = Modifier.fillMaxWidth().testTag("offline_search"), shape = RoundedCornerShape(18.dp))
                    Text(if (hi) "${matches.size} परिणाम • पात्रता की पुष्टि नहीं हुई है" else
                        "${matches.size} topic matches • Eligibility not checked",
                        Modifier.padding(vertical = 8.dp), color = CivicMuted)
                    if (matches.isEmpty()) TextButton(onClick = { query = ""; event = null }) {
                        Text(if (hi) "सभी योजनाएँ देखें" else "Show all saved records")
                    }
                }
                items(matches, key = { it.id }) { OfflineRecord(it, hi) }
            }
        }
    }
}

@Composable
private fun LifeChoices(hi: Boolean, selected: LifeEvent?, choose: (LifeEvent?) -> Unit) {
    LifeEvent.values().toList().chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { event ->
                FilterChip(selected == event, { choose(event.takeUnless { it == selected }) },
                    label = { Text(event.label(hi)) }, modifier = Modifier.weight(1f).testTag("event_${event.name}"))
            }
        }
    }
}

@Composable
private fun OfflineRecord(scheme: Scheme, hi: Boolean) {
    var expanded by rememberSaveable(scheme.id) { mutableStateOf(false) }
    Surface(onClick = { expanded = !expanded }, color = Color.White,
        shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().testTag("local_${scheme.id}")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(scheme.name, style = MaterialTheme.typography.titleMedium, color = CivicDeep)
            Text(scheme.category, style = MaterialTheme.typography.labelMedium, color = CivicMuted)
            if (expanded) {
                listOf(
                    (if (hi) "विवरण" else "Overview") to scheme.description,
                    (if (hi) "लाभ" else "Benefits") to scheme.benefits,
                    (if (hi) "पात्रता" else "Requirements") to scheme.eligibility.joinToString("\n"),
                    (if (hi) "दस्तावेज़" else "Documents") to scheme.requiredDocuments.joinToString("\n")
                ).forEach { (label, body) ->
                    if (body.isNotBlank()) {
                        Text(label, color = CivicGreen, style = MaterialTheme.typography.titleSmall)
                        Text(body, color = CivicInk)
                    }
                }
            }
            Text(if (expanded) {
                if (hi) "कम देखें" else "Show less"
            } else if (hi) "विवरण देखें" else "Read offline", color = CivicGreen)
        }
    }
}
