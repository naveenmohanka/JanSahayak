package com.kiit.jansahayak.features.schemes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.kiit.jansahayak.data.remote.dto.NormalizedSchemeDto
import com.kiit.jansahayak.data.remote.network.RetrofitClient
import com.kiit.jansahayak.data.repository.NormalizedCatalogueRepository
import com.kiit.jansahayak.data.repository.NormalizedPageResult
import com.kiit.jansahayak.data.repository.NormalizedQuery
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*
import kotlinx.coroutines.CancellationException

internal fun classificationLabel(value: String, hindi: Boolean): String = when (value) {
    "VERIFIED_SCHEME" -> if (hindi) "सत्यापित योजना" else "Verified scheme"
    "DISCOVERY_CANDIDATE" -> if (hindi) "समीक्षा बाकी" else "Discovery · unverified"
    "BUDGET_PROGRAMME" -> if (hindi) "बजट कार्यक्रम" else "Budget programme"
    "ADMINISTRATIVE_SERVICE" -> if (hindi) "प्रशासनिक सेवा" else "Administrative service"
    "EXPIRED" -> if (hindi) "समाप्त" else "Expired"
    "NEEDS_REVIEW" -> if (hindi) "समीक्षा आवश्यक" else "Needs review"
    else -> if (hindi) "सभी" else "All"
}

@Composable
internal fun NormalizedCatalogueButton(hindi: Boolean) {
    var open by remember { mutableStateOf(false) }
    FullCatalogueHero(hindi) { open = true }
    if (open) {
        Dialog(onDismissRequest = { open = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            MatchCatalogueSystemBars()
            Surface(Modifier.fillMaxSize(), color = HomeCream) {
                NormalizedCatalogueScreen(hindi) { open = false }
            }
        }
    }
}

@Composable
private fun MatchCatalogueSystemBars() {
    // A Dialog owns a separate window. Match the app's fullscreen behaviour
    // instead of leaving the dimmed activity's status-bar strip above the page.
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    LaunchedEffect(window) {
        window?.let {
            WindowCompat.getInsetsController(it, it.decorView).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
            }
        }
    }
}

@Composable
internal fun CatalogueHeader(hindi: Boolean, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(shape = CircleShape, color = Color.White, shadowElevation = 1.dp) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp).semantics {
                contentDescription = if (hindi) "वापस" else "Back"
            }) { CivicIcon("back", CivicGreen) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(if (hindi) "योजना सूची" else "Scheme catalogue",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp, lineHeight = 30.sp),
                color = CivicDeep)
            Text(if (hindi) "सत्यापित योजनाएँ · हाल में बंद आवेदन" else "Verified schemes · recent closures",
                style = MaterialTheme.typography.bodySmall, color = CivicMuted)
        }
    }
}

@Composable
private fun NormalizedCatalogueScreen(hindi: Boolean, close: () -> Unit) {
    val context = LocalContext.current
    val api = RetrofitClient.normalizedCatalogueApi
    val repo = remember(context) { NormalizedCatalogueRepository(context, api) }
    var draft by remember { mutableStateOf(NormalizedQuery()) }
    var applied by remember { mutableStateOf(draft) }
    var offset by remember { mutableIntStateOf(0) }
    var attempt by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<NormalizedPageResult?>(null) }
    var failed by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<NormalizedSchemeDto?>(null) }
    var filtersOpen by remember { mutableStateOf(false) }
    var recommend by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    fun search() {
        applied = draft
        offset = 0
        attempt++
        filtersOpen = false
    }

    LaunchedEffect(applied, offset, attempt) {
        listState.scrollToItem(0)
        result = null
        failed = false
        try {
            result = repo.page(applied, offset)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }
    if (recommend) {
        ProfileRecommendationsScreen(hindi, api, initialNeed = draft.query) { recommend = false }
        return
    }
    BackHandler(selected != null) { selected = null }
    val detail = selected
    if (detail != null) {
        NormalizedSchemeDetail(detail, hindi, api) { selected = null }
        return
    }
    Column(Modifier.fillMaxSize().background(schemePageBrush()).safeDrawingPadding().imePadding()) {
        CatalogueHeader(hindi, close)
        LazyColumn(state = listState, modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SchemeSourceCard(if (hindi) "मेरे लिए योजनाएँ" else "Schemes for me",
                    if (hindi) "प्रोफ़ाइल के आधार पर खोजें" else "Find schemes using your profile",
                    "profile") { recommend = true }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SchemeSearchField(draft.query, { draft = draft.copy(query = it) }, hindi,
                        if (hindi) "योजना का नाम या ज़रूरत" else "Scheme name or your need")
                    if (draft.query.isNotBlank()) Text(
                        if (hindi) "खोज के शब्द Gemini को भेजे जा सकते हैं। निजी जानकारी न लिखें।"
                        else "Search text may go to Gemini. Leave out personal details.",
                        color = CivicMuted, style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { search() }, modifier = Modifier.weight(1f)) {
                            Text(if (hindi) "खोजें" else "Search")
                        }
                        OutlinedButton(onClick = { filtersOpen = !filtersOpen },
                            modifier = Modifier.weight(1f)) {
                            Text(if (hindi) "फ़िल्टर" else "Filters")
                        }
                        TextButton(onClick = { draft = NormalizedQuery(); search() }) {
                            Text(if (hindi) "हटाएँ" else "Clear")
                        }
                    }
                    FilterChip(selected = draft.confirmedOnly, onClick = {
                        draft = draft.copy(confirmedOnly = !draft.confirmedOnly); search()
                    }, label = { Text(if (hindi) "केवल खुले आवेदन" else "Confirmed open only") })
                    if (filtersOpen) {
                        NormalizedFilters(draft, { draft = it }, hindi) { search() }
                    }
                    AppliedCatalogueFilters(applied, hindi)
                }
            }
            val current = result
            when {
                failed -> item {
                    SchemeNotice(if (hindi) "सूची उपलब्ध नहीं है।" else "Catalogue unavailable. Try again.",
                        if (hindi) "पुनः प्रयास" else "Retry") { attempt++ }
                }
                current == null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                else -> {
                    val page = current.page
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(if (hindi) "${page.total} परिणाम" else "${page.total} results",
                                color = CivicDeep, style = MaterialTheme.typography.titleLarge)
                            if (applied.query.isNotBlank()) SearchModeNotice(page.searchMode, page.searchTruncated, hindi)
                            if (current.cached) Text(
                                if (hindi) "ऑफ़लाइन सहेजी गई सूची" else "Offline · saved public page",
                                color = CivicMuted, style = MaterialTheme.typography.bodySmall)
                            if (applied.state.isNotBlank() || applied.district.isNotBlank()) Text(
                                if (hindi) "केवल ज्ञात लागू क्षेत्रों वाली योजनाएँ।"
                                else "Only schemes with confirmed geographic scope.",
                                color = CivicMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (page.items.isEmpty()) item {
                        SchemeNotice(if (hindi) "कोई परिणाम नहीं। फ़िल्टर बदलें।"
                            else if (applied.confirmedOnly) "No confirmed open applications for these filters. Try all verified schemes."
                            else "No results. Try a different filter.",
                            if (hindi) "फ़िल्टर हटाएँ" else "Clear filters") { draft = NormalizedQuery(); search() }
                    }
                    items(page.items, key = { it.id }) { entry ->
                        NormalizedBrowseCard(entry, hindi) { selected = entry }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            TextButton(enabled = offset > 0, onClick = { offset = (offset - page.limit).coerceAtLeast(0) }) {
                                Text(if (hindi) "पिछला" else "Previous")
                            }
                            Text(if (page.items.isEmpty()) "0" else "${offset + 1}–${offset + page.items.size}",
                                color = CivicDeep, style = MaterialTheme.typography.labelLarge)
                            TextButton(enabled = offset + page.items.size < page.total && page.items.isNotEmpty(),
                                onClick = { offset += page.limit }) { Text(if (hindi) "अगला" else "Next") }
                        }
                    }
                }
            }
        }
    }
}
