package com.kiit.jansahayak.features.mitra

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
    onDiscover: () -> Unit, onSchemeChat: (String?) -> Unit,
    onPrescreen: (() -> Unit)? = null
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
    val list = rememberLazyListState()
    val hasResults = !state.results.isNullOrEmpty()
    val canAct = !state.busy && !voice.listening && !voice.speaking
    LaunchedEffect(state.messages.size, state.busy, state.error, state.draft.nextField()) {
        if (state.messages.isNotEmpty()) {
            // Privacy notice occupies item zero. Keep the newest reply and actions together.
            list.scrollToItem(if (state.busy || state.error != null) state.messages.size + 1 else state.messages.size)
        }
    }
    Column(Modifier.fillMaxSize().background(CivicPaper)
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)).imePadding()) {
        MitraHeader(language, { if (language != it) { voice.disable(); language = it } }, onBack)
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { voice.disable(); workspace = true }, enabled = !state.busy) {
                Text(if (hi) "परिवार योजना" else "Family planner", color = CivicGreen)
            }
            TextButton(onClick = { onSchemeChat(null) }, enabled = !state.busy) {
                Text(if (hi) "योजना के बारे में पूछें" else "Ask about a scheme", color = CivicGreen)
            }
            TextButton(onClick = { voice.disable(); vm.reset() }, enabled = !state.busy) {
                Text(if (hi) "नई चैट" else "New chat", color = CivicGreen)
            }
        }
        if (onPrescreen != null) TextButton(onClick = { voice.disable(); onPrescreen() }, enabled = canAct,
            modifier = Modifier.fillMaxWidth()) {
            Text(if (hi) "बिहार योजना पूर्व-जाँच" else "Bihar scheme pre-screen", color = CivicGreen)
        }
        LazyColumn(state = list, modifier = Modifier.weight(1f).fillMaxWidth().testTag("mitra_assistant_chat"),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { MitraPrivacyNotice(hi, handsFreeAvailable = true) }
            if (state.messages.isEmpty() && state.draft.nextField() != "review") item {
                Surface(color = CivicDeep, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (hi) "नमस्ते, मैं मित्र हूँ।" else "Hello, I’m Mitra.", color = Color.White,
                            style = MaterialTheme.typography.headlineSmall)
                        Text(if (hi) "अपनी ज़रूरत बताइए। मैं योजनाएँ खोजने में मदद करूँगा।" else
                            "Tell me what you need. I’ll help you find relevant government schemes.",
                            color = CivicMint, style = MaterialTheme.typography.bodyLarge)
                        Text(if (hi) "बोलकर या लिखकर शुरू करें।" else "Start by speaking or typing.", color = CivicGold)
                        Button(onClick = voice.toggle, enabled = !state.busy,
                            colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)) {
                            Text(if (hi) "बोलकर शुरू करें" else "Start with voice")
                        }
                    }
                }
            }
            items(state.messages) { MitraMessageBubble(it, hi) }
            if (state.busy) item {
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = CivicGreen)
            }
            state.error?.let { error -> item { Text(error, color = MaterialTheme.colorScheme.error) } }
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
        AssistantComposer(state, hi, voice, vm::setInput, { vm.send(hi) })
    }
}
