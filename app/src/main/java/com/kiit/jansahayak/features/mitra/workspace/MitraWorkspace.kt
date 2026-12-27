package com.kiit.jansahayak.features.mitra.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.remote.network.RetrofitClient
import com.kiit.jansahayak.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun MitraWorkspace(hi: Boolean, chat: List<String>, onRestore: (List<String>) -> Unit, onClose: () -> Unit) {
    fun t(en: String, hindi: String) = if (hi) hindi else en
    val context = LocalContext.current
    val store = remember(context) { WorkspaceStore(context) }
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    var state by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var members by remember { mutableStateOf(listOf(FamilyInput("Member 1"))) }
    var plan by remember { mutableStateOf<WorkspaceResponse?>(null) }
    var tasks by remember { mutableStateOf(emptyList<SavedTask>()) }
    var history by remember { mutableStateOf(emptyList<String>()) }
    var memory by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("family") }

    fun persist() {
        if (memory) {
            try { store.save(WorkspaceMemory(tasks, (history + chat).distinct().takeLast(10))) }
            catch (_: Exception) { error = t("Could not save private memory.", "निजी स्मृति सेव नहीं हुई।") }
        }
    }
    fun navigate(destination: String) {
        section = destination
        scope.launch { list.scrollToItem(0) }
    }
    val voice = workspaceVoice(hi) { command ->
        when (command.trim().lowercase()) {
            "family", "परिवार" -> navigate("family")
            "dashboard", "डैशबोर्ड" -> navigate("tasks")
            "memory", "स्मृति" -> navigate("memory")
            else -> error = t("Say family, dashboard or memory.", "परिवार, डैशबोर्ड या स्मृति बोलें।")
        }
    }
    Column(Modifier.fillMaxSize().background(CivicPaper).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onClose) { Text(t("Back to Mitra", "मित्र पर वापस")) }
            Text(t("Mitra family planner", "मित्र परिवार योजनाकार"), style = MaterialTheme.typography.titleMedium, color = CivicDeep)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("family" to t("Family", "परिवार"), "tasks" to t("Dashboard", "डैशबोर्ड"),
                "memory" to t("Memory", "स्मृति")).forEach { (key, label) ->
                TextButton(onClick = { navigate(key) }) { Text(label) }
            }
        }
        LazyColumn(state = list, modifier = Modifier.weight(1f).testTag("workspace_list"),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { WorkspaceVoiceControls(hi, voice, when (section) {
                "family" -> plan?.members?.joinToString(". ") { m -> m.label + ": " + m.cards.joinToString { it.name } } ?: t("Enter family needs.", "परिवार की ज़रूरतें लिखें।")
                "tasks" -> tasks.joinToString(". ") { it.member + ": " + it.card.name } 
                else -> t("Private memory settings.", "निजी स्मृति सेटिंग।")
            }) }
            if (error.isNotBlank()) item { Text(error, color = MaterialTheme.colorScheme.error) }
            when (section) {
                "family" -> {
                    item {
                        Text(t("Plan for each family member", "हर सदस्य के लिए योजना बनाएँ"),
                            style = MaterialTheme.typography.headlineSmall, color = CivicDeep)
                        Text(t("Enter a need for each person. Optional details go to the server. Search needs may be sent to Gemini.",
                            "हर व्यक्ति की ज़रूरत लिखें। वैकल्पिक जानकारी सर्वर पर और खोज की ज़रूरत Gemini को भेजी जा सकती है।"), color = CivicMuted)
                        OutlinedTextField(state, { state = it.take(100) }, label = { Text(t("State", "राज्य")) }, singleLine = true)
                        OutlinedTextField(district, { district = it.take(100) }, label = { Text(t("District (optional)", "जिला (वैकल्पिक)")) }, singleLine = true)
                    }
                    itemsIndexed(members) { index, member ->
                        FamilyInputCard(member, hi, { updated ->
                            members = members.mapIndexed { i, old -> if (i == index) updated else old }
                        }, { members = members.filterIndexed { i, _ -> i != index } }, members.size > 1)
                    }
                    item {
                        if (members.size < 6) OutlinedButton(onClick = {
                            members = members + FamilyInput("Member ${members.size + 1}")
                        }) { Text(t("Add member", "सदस्य जोड़ें")) }
                        Button(enabled = !busy && state.isNotBlank() && members.all { it.valid() }, onClick = {
                            busy = true
                            error = ""
                            plan = null
                            scope.launch {
                                try {
                                    plan = RetrofitClient.mitraAssistantApi.workspace(WorkspaceRequest(
                                        state.trim(), district.trim().ifBlank { null }, members.map { it.member() }))
                                } catch (cancel: CancellationException) { throw cancel }
                                catch (_: Exception) { error = t("Plan unavailable. Try again.", "योजना नहीं बन सकी। फिर प्रयास करें।") }
                                finally { busy = false }
                            }
                        }) { Text(t("Build family plan", "परिवार योजना बनाएँ")) }
                        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    plan?.members?.forEach { member ->
                        item { Text(member.label, style = MaterialTheme.typography.titleLarge, color = CivicDeep) }
                        if (member.cards.isEmpty()) item { Text(t("No reviewed matches. Try another need.", "जाँचा गया मिलान नहीं मिला। दूसरी ज़रूरत लिखें।")) }
                        itemsIndexed(member.cards) { _, card ->
                            WorkspaceCard(card, hi) {
                                if (tasks.none { it.member == member.label && it.card.id == card.id }) {
                                    tasks = (tasks + SavedTask(member.label, card)).take(30)
                                    persist()
                                }
                            }
                        }
                    }
                }
                "tasks" -> {
                    item { Text(t("Application dashboard", "आवेदन डैशबोर्ड"), style = MaterialTheme.typography.headlineSmall) }
                    if (tasks.isEmpty()) item { Text(t("Save a scheme from a family plan to track its steps.", "चरण ट्रैक करने के लिए परिवार योजना से स्कीम जोड़ें।")) }
                    itemsIndexed(tasks) { index, task ->
                        WorkspaceCard(task.card, hi, null)
                        Text("${task.member} · " + listOf(t("Review documents", "दस्तावेज़ जाँचें"),
                            t("Preparing", "तैयारी"), t("Submitted (self-reported)", "जमा किया (स्वयं बताया)"))[task.stage.coerceIn(0, 2)])
                        Row {
                            TextButton(enabled = task.stage < 2, onClick = {
                                tasks = tasks.mapIndexed { i, x -> if (i == index) x.copy(stage = (x.stage + 1).coerceAtMost(2)) else x }
                                persist()
                            }) { Text(t("Mark next stage", "अगला चरण")) }
                            TextButton(onClick = { tasks = tasks.filterIndexed { i, _ -> i != index }; persist() }) {
                                Text(t("Remove", "हटाएँ"))
                            }
                        }
                    }
                }
                "memory" -> item {
                    Text(t("Private memory", "निजी स्मृति"), style = MaterialTheme.typography.headlineSmall)
                    Text(t("Opt in to save the current chat and dashboard on this device using Android encryption. Saved details may be sensitive.",
                        "वर्तमान चैट और डैशबोर्ड को Android एन्क्रिप्शन से इस फ़ोन पर सहेजने की अनुमति दें। इनमें निजी जानकारी हो सकती है।"))
                    if (!memory) Button(onClick = { consent = true }) { Text(t("Enable private memory", "निजी स्मृति चालू करें")) }
                    else Text(t("Memory enabled for this session", "इस सत्र में स्मृति चालू है"))
                    TextButton(onClick = {
                        try { store.clear(); memory = false; history = emptyList() }
                        catch (_: Exception) { error = t("Could not erase memory.", "स्मृति नहीं हट सकी।") }
                    }) { Text(t("Erase saved memory", "सहेजी स्मृति मिटाएँ")) }
                    if (history.isNotEmpty()) TextButton(onClick = { onRestore(history) }) {
                        Text(t("Restore saved chat", "सहेजी चैट खोलें"))
                    }
                    history.forEach { Text(it, color = CivicMuted) }
                }
            }
        }
    }
    if (consent) AlertDialog(onDismissRequest = { consent = false },
        title = { Text(t("Save private memory?", "निजी स्मृति सहेजें?")) },
        text = { Text(t("Your recent chat and dashboard will be encrypted locally. You can erase them anytime.",
            "हाल की चैट और डैशबोर्ड फ़ोन पर एन्क्रिप्ट करके सहेजे जाएँगे। आप इन्हें कभी भी मिटा सकते हैं।")) },
        confirmButton = { TextButton(onClick = {
            consent = false
            try {
                val saved = store.load()
                tasks = (tasks + saved.tasks).distinctBy { it.member to it.card.id }.take(30)
                history = saved.conversation
                memory = true
                persist()
            } catch (_: Exception) { error = t("Saved memory could not be opened.", "स्मृति नहीं खुल सकी।") }
        }) { Text(t("Allow", "अनुमति दें")) } },
        dismissButton = { TextButton(onClick = { consent = false }) { Text(t("Cancel", "रद्द करें")) } })
}
