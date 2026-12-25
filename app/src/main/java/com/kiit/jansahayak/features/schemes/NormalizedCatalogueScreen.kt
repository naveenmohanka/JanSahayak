package com.kiit.jansahayak.features.schemes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kiit.jansahayak.data.remote.dto.NormalizedSchemeDto
import com.kiit.jansahayak.data.remote.network.RetrofitClient
import com.kiit.jansahayak.data.repository.NormalizedCatalogueRepository
import com.kiit.jansahayak.data.repository.NormalizedPageResult
import com.kiit.jansahayak.data.repository.NormalizedQuery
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
    Button(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Text(if (hindi) "पूरी योजना सूची खोजें" else "Explore full scheme catalogue")
    }
    if (open) {
        Dialog(onDismissRequest = { open = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) { NormalizedCatalogueScreen(hindi) { open = false } }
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

    fun search() {
        applied = draft
        offset = 0
        attempt++
        filtersOpen = false
    }

    LaunchedEffect(applied, offset, attempt) {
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
        ProfileRecommendationsScreen(hindi, api) { recommend = false }
        return
    }
    BackHandler(selected != null) { selected = null }
    val detail = selected
    if (detail != null) {
        NormalizedSchemeDetail(detail, hindi, api) { selected = null }
        return
    }
    Column(Modifier.safeDrawingPadding().imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (hindi) "योजना सूची" else "Scheme catalogue", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = close) { Text(if (hindi) "बंद करें" else "Close") }
        }
        Button(onClick = { recommend = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (hindi) "मेरे लिए योजनाएँ" else "Schemes for me")
        }
        OutlinedTextField(draft.query, { draft = draft.copy(query = it) },
            label = { Text(if (hindi) "योजना खोजें" else "Keyword") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { search() }) { Text(if (hindi) "खोजें" else "Search") }
            OutlinedButton(onClick = { filtersOpen = !filtersOpen }) {
                Text(if (hindi) "फ़िल्टर" else "Filters")
            }
            TextButton(onClick = { draft = NormalizedQuery(); search() }) {
                Text(if (hindi) "हटाएँ" else "Clear")
            }
        }
        if (filtersOpen) {
            NormalizedFilters(draft, { draft = it }, hindi)
        }
        val current = result
        if (failed) {
            Text(if (hindi) "सूची उपलब्ध नहीं है।" else "Catalogue unavailable. Try again.")
            TextButton(onClick = { attempt++ }) { Text(if (hindi) "पुनः प्रयास" else "Retry") }
        } else if (current == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        } else {
            val page = current.page
            if (current.cached) Text(
                if (hindi) "ऑफ़लाइन सहेजी गई सूची" else "Offline · saved public page",
                color = MaterialTheme.colorScheme.primary)
            Text(if (hindi) "${page.total} परिणाम" else "${page.total} results")
            if (applied.state.isNotBlank() || applied.district.isNotBlank()) {
                Text(if (hindi) "केवल ज्ञात लागू क्षेत्रों वाली योजनाएँ।"
                    else "Only schemes with confirmed geographic scope. Clear location to browse unverified listings.",
                    style = MaterialTheme.typography.bodySmall)
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (page.items.isEmpty()) item {
                    Text(if (hindi) "कोई परिणाम नहीं। फ़िल्टर बदलें।" else "No results. Try a different filter.")
                }
                items(page.items, key = { it.id }) { item ->
                    OutlinedCard(onClick = { selected = item }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium)
                            Text(classificationLabel(item.classification, hindi),
                                color = MaterialTheme.colorScheme.primary)
                            item.category?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(enabled = offset > 0, onClick = { offset = (offset - page.limit).coerceAtLeast(0) }) {
                    Text(if (hindi) "पिछला" else "Previous")
                }
                Text(if (page.items.isEmpty()) "0" else "${offset + 1}–${offset + page.items.size}")
                TextButton(enabled = offset + page.items.size < page.total && page.items.isNotEmpty(),
                    onClick = { offset += page.limit }) { Text(if (hindi) "अगला" else "Next") }
            }
        }
    }
}

@Composable
private fun NormalizedFilters(query: NormalizedQuery, change: (NormalizedQuery) -> Unit, hindi: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(query.state, { change(query.copy(state = it)) },
                label = { Text(if (hindi) "राज्य" else "State") },
                singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(query.district, { change(query.copy(district = it)) },
                label = { Text(if (hindi) "जिला" else "District") },
                singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(query.category, { change(query.copy(category = it)) },
            label = { Text(if (hindi) "श्रेणी (सटीक नाम)" else "Category (exact name)") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("", "VERIFIED_SCHEME", "DISCOVERY_CANDIDATE", "BUDGET_PROGRAMME",
                "ADMINISTRATIVE_SERVICE", "NEEDS_REVIEW", "EXPIRED")) { value ->
                FilterChip(selected = query.classification == value,
                    onClick = { change(query.copy(classification = value)) },
                    label = { Text(classificationLabel(value, hindi)) })
            }
        }
    }
}
