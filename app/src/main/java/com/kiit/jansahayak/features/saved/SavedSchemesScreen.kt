package com.kiit.jansahayak.features.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.features.schemes.*
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.components.mitraButtonDiameter
import com.kiit.jansahayak.ui.theme.*

@Composable
fun SavedSchemesScreen(
    onBack: () -> Unit,
    onSchemeClick: (String) -> Unit = {},
    selectedLanguage: String = "English",
    viewModel: SavedViewModel = viewModel(),
    onBrowseSchemes: () -> Unit = onBack
) {
    val schemes by viewModel.savedSchemes.collectAsStateWithLifecycle()
    val removing by viewModel.removingIds.collectAsStateWithLifecycle()
    val removalError by viewModel.removalError.collectAsStateWithLifecycle()
    val hindi = selectedLanguage.equals("Hindi", true) || selectedLanguage in listOf("हिंदी", "हिन्दी")
    SavedSchemesContent(schemes, hindi, onBack, onSchemeClick, viewModel::unsaveScheme,
        onBrowseSchemes, removing, removalError)
}

@Composable
internal fun SavedSchemesContent(
    schemes: List<Scheme>, hindi: Boolean, onBack: () -> Unit, onSchemeClick: (String) -> Unit,
    onRemove: (String) -> Unit, onBrowse: () -> Unit,
    removingIds: Set<String> = emptySet(), removalError: Boolean = false
) {
    var query by rememberSaveable { mutableStateOf("") }
    var pendingRemoveId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(schemes.isEmpty()) {
        if (schemes.isEmpty()) query = ""
    }
    val matches = remember(schemes, query) {
        schemes.filter {
            "${it.name} ${it.category} ${it.description}".contains(query.trim(), ignoreCase = true)
        }
    }
    val bottomSpace = mitraButtonDiameter() + 24.dp +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(Modifier.fillMaxSize().background(schemePageBrush()).imePadding()) {
        SchemePageHeader(if (hindi) "सहेजी गई योजनाएँ" else "Saved Schemes", "", hindi, onBack)
        LazyColumn(Modifier.fillMaxSize().testTag("saved_schemes_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomSpace),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (removalError) item {
                DetailNotice(if (hindi) "योजना हटाई नहीं जा सकी। दोबारा प्रयास करें।"
                    else "Could not remove the bookmark. Please try again.", negative = true)
            }
            if (schemes.isEmpty()) {
                item { SavedEmptyCard(hindi, onBrowse) }
            } else {
                item {
                    DetailHero(
                        if (hindi) "${schemes.size} सहेजी गई योजनाएँ"
                        else if (schemes.size == 1) "1 saved scheme" else "${schemes.size} saved schemes",
                        null,
                        if (hindi) "ये सहेजी गई जानकारियाँ हैं, पात्रता की पुष्टि नहीं।"
                        else "Bookmarks contain scheme information, not a current eligibility decision.", hindi
                    )
                }
                item {
                    SchemeSearchField(query, { query = it }, hindi,
                        if (hindi) "सहेजी गई योजनाएँ खोजें" else "Search saved schemes",
                        Modifier.testTag("saved_search"))
                }
                if (matches.isEmpty()) {
                    item {
                        SchemeNotice(if (hindi) "कोई सहेजी गई योजना नहीं मिली।" else "No matching saved schemes.",
                            if (hindi) "खोज हटाएँ" else "Clear search") { query = "" }
                    }
                } else {
                    items(matches, key = { it.id }) { scheme ->
                        SavedSchemeCard(scheme, hindi, scheme.id in removingIds,
                            { onSchemeClick(scheme.id) }, { pendingRemoveId = scheme.id })
                    }
                }
            }
        }
    }
    val pending = schemes.firstOrNull { it.id == pendingRemoveId }
    if (pending != null) {
        AlertDialog(onDismissRequest = { pendingRemoveId = null },
            containerColor = Color.White, titleContentColor = CivicDeep, textContentColor = CivicInk,
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (hindi) "सहेजी सूची से हटाएँ?" else "Remove bookmark?") },
            text = { Text(if (hindi) "${pending.name} आपकी सहेजी गई सूची से हट जाएगी।"
                else "${pending.name} will be removed from your saved list. You can save it again later.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingRemoveId = null
                    onRemove(pending.id)
                }) { Text(if (hindi) "हटाएँ" else "Remove", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveId = null }) { Text(if (hindi) "रद्द करें" else "Cancel") }
            })
    }
}

@Composable
private fun SavedEmptyCard(hindi: Boolean, onBrowse: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(shape = CircleShape, color = HomeNavMint) {
                Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                    CivicIcon("saved", CivicGreen, Modifier.size(36.dp))
                }
            }
            Text(if (hindi) "अभी कोई योजना सहेजी नहीं गई" else "No saved schemes yet",
                style = MaterialTheme.typography.titleLarge, color = CivicDeep, textAlign = TextAlign.Center)
            Text(if (hindi) "जो योजनाएँ आपके काम की हों, उन्हें बाद में देखने के लिए सहेजें।"
                else "Save schemes you want to revisit, all in one place.",
                style = MaterialTheme.typography.bodyMedium, color = CivicMuted, textAlign = TextAlign.Center)
            Button(onClick = onBrowse, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)) {
                Text(if (hindi) "योजनाएँ खोजें" else "Explore schemes", modifier = Modifier.weight(1f))
                CivicIcon("arrow", CivicDeep, Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun SavedSchemeCard(scheme: Scheme, hindi: Boolean, removing: Boolean,
    onOpen: () -> Unit, onRemove: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().testTag("saved_card_${scheme.id}"),
        shape = RoundedCornerShape(22.dp), colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SchemeCategoryLabel(scheme.category, hindi) }
                CivicIcon("saved", CivicGreen, Modifier.size(22.dp))
            }
            Text(scheme.name, style = MaterialTheme.typography.titleMedium, color = CivicDeep,
                minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(scheme.description, style = MaterialTheme.typography.bodyMedium, color = CivicMuted,
                minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = onOpen, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = HomeNavMint, contentColor = CivicDeep)) {
                    Text(if (hindi) "विवरण देखें" else "View details")
                }
                TextButton(onClick = onRemove, enabled = !removing,
                    modifier = Modifier.testTag("saved_remove_${scheme.id}")) {
                    Text(if (removing) {
                        if (hindi) "हटा रहे हैं…" else "Removing…"
                    } else if (hindi) "हटाएँ" else "Unsave", color = CivicMuted)
                }
            }
        }
    }
}
