package com.kiit.jansahayak.features.mitra

import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kiit.jansahayak.ui.theme.*
import com.kiit.jansahayak.features.documents.DocumentAssistantButton
import com.kiit.jansahayak.features.schemes.ApplicationLifecycleBadge

@Composable
internal fun MitraAssistantScreen(
    vm: MitraAssistantViewModel, selectedLanguage: String, onBack: () -> Unit,
    onDiscover: () -> Unit, onSchemeChat: (String?) -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var language by rememberSaveable(selectedLanguage) {
        mutableStateOf(if (selectedLanguage.equals("Hindi", true) || selectedLanguage in setOf("हिंदी", "हिन्दी")) "Hindi" else "English")
    }
    val hi = language == "Hindi"
    var workspace by rememberSaveable { mutableStateOf(false) }
    if (workspace) {
        com.kiit.jansahayak.features.mitra.workspace.MitraWorkspace(
            hi, state.messages.map { it.role + ": " + it.content },
            onRestore = { vm.restoreMemory(it); workspace = false }, onClose = { workspace = false })
        return
    }
    val voice = rememberAssistantVoice(vm, state, hi)
    var localGuide by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var setup by remember { mutableStateOf(false) }
    localGuide?.let { events ->
        MitraLocalGuide(hi, events, { localGuide = null }, { question ->
            vm.setInput(question)
            localGuide = null
        })
        return
    }
    if (setup) LiveSetup(hi, voice) { setup = false }
    val list = rememberLazyListState()
    val topics = remember(state.messages, state.draft.state) {
        studentTopics(state.messages.lastOrNull { it.role == "user" }?.content.orEmpty(), state.draft.state)
    }
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(state.busy) {
        slow = false
        if (state.busy) {
            delay(3500)
            slow = true
        }
    }
    val hasResults = !state.results.isNullOrEmpty()
    val canAct = !state.busy && !voice.listening && !voice.speaking
    LaunchedEffect(state.messages.size, state.busy, state.error, state.draft.nextField()) {
        if (state.messages.isNotEmpty()) {
            // Privacy notice occupies item zero. Keep the newest reply and actions together.
            list.scrollToItem(state.messages.size)
        }
    }
    Column(Modifier.fillMaxSize().background(HomeCream)
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
        Column(Modifier.fillMaxSize().background(mitraPageBrush())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)).imePadding()) {
            MitraHeader(language, { if (language != it) { voice.disable(); language = it } }, onBack)
            AssistantQuickActions(hi, !state.busy,
                { voice.disable(); workspace = true },
                { voice.disable(); onSchemeChat(null) },
                { voice.disable(); vm.reset() })
            LazyColumn(state = list, modifier = Modifier.weight(1f).fillMaxWidth().testTag("mitra_assistant_chat"),
                contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { MitraPrivacyNotice(hi, handsFreeAvailable = true) }
                if (state.messages.isEmpty() && state.draft.nextField() != "review") item {
                    if (canAct && !voice.handsFree && state.input.isBlank() && state.draft.nextField() == "issue") {
                        LocalGuideButtons(hi) { events -> voice.disable(); localGuide = events }
                        Spacer(Modifier.height(8.dp))
                    }
                    AssistantWelcome(hi, canAct && !voice.handsFree && state.input.isBlank(),
                        { voice.disable(); setup = true },
                        showExamples = canAct && !voice.handsFree && state.input.isBlank() &&
                            state.draft.nextField() == "issue", onExample = vm::setInput)
                }
                items(state.messages) { MitraMessageBubble(it, hi) }
                if (state.busy) item {
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = CivicGreen)
                    Text(if (slow) {
                        if (hi) "सर्वर शुरू होने में समय लग सकता है। तब तक ऑफ़लाइन सूची देखें।"
                        else "The server may still be starting. You can browse offline while you wait."
                    } else if (hi) "जाँच जारी है…" else "Checking online…",
                        color = CivicDeep, modifier = Modifier.testTag("mitra_loading"))
                }
                if (state.busy || state.retryIntake || state.error != null) item {
                    Row {
                        if (state.retryIntake && !state.busy) TextButton(
                            onClick = { voice.disable(); vm.retryIntake(hi) },
                            modifier = Modifier.testTag("mitra_retry")) {
                            Text(if (hi) "फिर प्रयास करें" else "Retry online")
                        }
                        if (state.error != null && state.draft.nextField() == "review" && !hasResults)
                            TextButton(onClick = { vm.confirm(hi) }, enabled = canAct) {
                                Text(if (hi) "फिर खोजें" else "Retry search")
                            }
                        TextButton(onClick = { voice.disable(); localGuide = false },
                            modifier = Modifier.testTag("busy_offline")) {
                            Text(if (hi) "ऑफ़लाइन देखें" else "Browse offline")
                        }
                    }
                }
                state.error?.let { error -> item { Text(error, color = MaterialTheme.colorScheme.error) } }
                if (topics.isNotEmpty()) item { StudentGuide(hi, topics) }
                if (hasResults) item {
                    GuideActions(state.results.orEmpty().size, hi, canAct,
                        { action, label -> vm.guide(hi, action, label) },
                        { voice.disable(); vm.edit(state.draft) })
                } else if (state.draft.nextField() == "review") item {
                    AssistantReview(state.draft, hi, state.busy || voice.listening, vm::edit, { vm.confirm(hi) })
                } else if (state.messages.isNotEmpty()) item {
                    TextButton(onClick = onDiscover, enabled = !state.busy) {
                        Text(if (hi) "फॉर्म से खोजें" else "Use the discovery form", color = CivicGreen)
                    }
                }
                state.results?.let { results ->
                    if (!state.busy) items(state.guide?.items.orEmpty()) { entry ->
                        val number = results.indexOfFirst { it.id == entry.id } + 1
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GuideCard(entry, number, hi, canAct) { action, label ->
                                vm.guide(hi, action, label, listOf(entry.id))
                            }
                            results.getOrNull(number - 1)?.let {
                                DocumentAssistantButton(it, hi, canAct, voice.disable)
                            }
                        }
                    }
                    if (results.isNotEmpty()) item {
                        Text(if (hi) "आपकी खोज के परिणाम" else "Your search results",
                            style = MaterialTheme.typography.titleLarge, color = CivicDeep)
                        if (results.size > 100) Text(if (hi) "तुलना पहले 100 परिणामों तक सीमित है।" else
                            "Follow-up guidance covers the first 100 results.", color = CivicMuted)
                    }
                    itemsIndexed(results, key = { _, scheme -> scheme.id }) { index, scheme ->
                        Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${index + 1}. ${scheme.name}", style = MaterialTheme.typography.titleMedium, color = CivicDeep)
                                ApplicationLifecycleBadge(scheme.applicationLifecycle, hi)
                                Text(scheme.benefits.ifBlank { scheme.description }, maxLines = 4, color = CivicInk)
                                Text(if (hi) "अंतिम निर्णय सरकारी प्राधिकरण का है।" else "Final eligibility is determined by the government.",
                                    style = MaterialTheme.typography.bodySmall, color = CivicMuted)
                                if (index < 100) GuideChoices(index + 1, hi, canAct) { action, label ->
                                    vm.guide(hi, action, label, listOf(scheme.id))
                                }
                                DocumentAssistantButton(scheme, hi, canAct, voice.disable)
                                TextButton(onClick = { onSchemeChat(scheme.id) }, enabled = !state.busy) {
                                    Text(if (hi) "मित्र से पूछें" else "Ask Mitra about this scheme", color = CivicGreen)
                                }
                            }
                        }
                    }
                }
            }
            if (voice.handsFree) LiveControls(hi, voice, state.busy)
            else AssistantComposer(state, hi, voice, vm::setInput, { vm.send(hi) })
        }
    }
}
