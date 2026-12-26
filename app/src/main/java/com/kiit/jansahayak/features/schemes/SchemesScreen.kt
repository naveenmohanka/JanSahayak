package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.data.repository.CatalogueSource
import com.kiit.jansahayak.ui.components.mitraButtonDiameter
import com.kiit.jansahayak.ui.theme.*

@Composable
fun SchemesScreen(
    onBack: () -> Unit,
    onSchemeClick: (String) -> Unit,
    onOfficialPortal: () -> Unit,
    viewModel: SchemesViewModel = viewModel(),
    selectedLanguage: String = "English"
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SchemeBrowseContent(uiState, selectedLanguage.equals("Hindi", true),
        onBack, onSchemeClick, onOfficialPortal, viewModel::retryCatalogue)
}

@Composable
internal fun SchemeBrowseContent(
    uiState: SchemesUiState,
    hindi: Boolean,
    onBack: () -> Unit,
    onSchemeClick: (String) -> Unit,
    onOfficialPortal: () -> Unit,
    onRetry: () -> Unit
) {
    var category by rememberSaveable { mutableStateOf("All") }
    var query by rememberSaveable { mutableStateOf("") }
    val schemes = uiState.schemes
    val categories = remember(schemes) {
        listOf("All") + schemes.flatMap { it.category.split(",") }
            .map { it.trim() }.filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
    }
    val matches = remember(schemes, query, category) {
        schemes.filter { scheme ->
            "${scheme.name} ${scheme.description} ${scheme.category}".contains(query.trim(), true) &&
                (category == "All" || scheme.category.split(",").any { it.trim().equals(category, true) })
        }
    }
    // The floating Mitra overlays the list viewport; only its scrollable tail needs space.
    val listEndClearance = mitraButtonDiameter() + 24.dp +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(Modifier.fillMaxSize().background(schemePageBrush()).imePadding()) {
        SchemePageHeader(if (hindi) "सरकारी योजनाएँ" else "Discover schemes",
            if (hindi) "अपने लिए सही योजना खोजें" else "Find the right support for you", hindi, onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("scheme_results_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = listEndClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    NormalizedCatalogueButton(hindi)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DailyDirectoryButton(hindi, Modifier.weight(1f))
                        FilledTonalButton(onClick = onOfficialPortal, modifier = Modifier.weight(1f)) {
                            Text(if (hindi) "myScheme देखें" else "myScheme portal")
                        }
                    }
                }
            }
            item {
                SchemeSearchField(query, { query = it }, hindi,
                    if (hindi) "इस सूची में खोजें" else "Search this catalogue",
                    Modifier.testTag("scheme_search"))
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(if (hindi) "श्रेणियाँ" else "Categories",
                        style = MaterialTheme.typography.titleMedium, color = CivicDeep)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("scheme_categories")) {
                        items(categories, key = { it }) { value ->
                            SchemeCategoryFilter(value, category == value, hindi) { category = value }
                        }
                    }
                }
            }
            if (uiState.isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            uiState.errorMessage?.let { message ->
                item {
                    SchemeNotice(if (hindi) "योजना सूची उपलब्ध नहीं है।" else message,
                        if (hindi) "दोबारा प्रयास करें" else "Retry", !uiState.isLoading, onRetry)
                }
            }
            if (uiState.source == CatalogueSource.CACHED) item {
                SchemeNotice(
                    if (hindi) "सहेजी गई सूची • नई जानकारी के लिए रिफ्रेश करें।"
                    else "Saved catalogue • Refresh for current information.",
                    if (hindi) "रिफ्रेश" else "Refresh", !uiState.isLoading, onRetry)
            }
            schemeResultItems(matches, schemes.isEmpty(), uiState.isLoading, hindi, onSchemeClick) {
                category = "All"; query = ""
            }
        }
    }
}
