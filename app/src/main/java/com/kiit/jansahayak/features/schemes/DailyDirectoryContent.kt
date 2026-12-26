package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun DailyDirectoryContent(
    directory: Directory?, failed: Boolean, hindi: Boolean, linkError: Boolean,
    onBack: () -> Unit, onRetry: () -> Unit, onOpen: (Listing) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var region by remember { mutableStateOf<String?>(null) }
    var expanded by remember(query, region) { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    LaunchedEffect(query, region) { if (listState.layoutInfo.totalItemsCount > 0) listState.scrollToItem(0) }
    val regions = remember(directory) {
        directory?.entries.orEmpty().mapNotNull { it.region() }.distinct().sorted()
    }
    val options = remember(regions) { listOf<String?>(null) + regions }
    val matches = remember(directory, query, region) {
        directory?.let { directoryMatches(it, query, region) }.orEmpty()
    }
    val groups = remember(matches) { matches.groupBy { it.title.trim().lowercase() } }
    Column(Modifier.fillMaxSize().background(schemePageBrush()).safeDrawingPadding().imePadding()) {
        SchemePageHeader(if (hindi) "सरकारी सूची" else "Official listings",
            if (hindi) "नए सरकारी स्रोत" else "Daily source discovery", hindi, onBack)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().testTag("daily_directory_list"),
            state = listState, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                failed -> item {
                    SchemeNotice(if (hindi) "सूची लोड नहीं हुई।" else "Could not load the directory.",
                        if (hindi) "फिर कोशिश करें" else "Retry", onClick = onRetry)
                }
                directory == null -> item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(Modifier.size(24.dp), color = CivicGreen, strokeWidth = 2.dp)
                        Text(if (hindi) "सूची लोड हो रही है…" else "Loading official listings…", color = CivicMuted)
                    }
                }
                else -> {
                    item {
                        DetailHero(if (hindi) "नए सरकारी स्रोत" else "Government source directory", null,
                            if (hindi) "सूची • ${directory.date} UTC" else "Updated ${directory.date} UTC", hindi)
                    }
                    item {
                        DetailNotice(if (hindi) "पात्रता और आवेदन की तारीख पोर्टल पर जाँचें। जिला प्रकाशक है।"
                            else "District names identify publishers. Check eligibility and dates on the official portal.")
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SchemeSearchField(query, { query = it }, hindi,
                                if (hindi) "योजना या जिला" else "Scheme or district", Modifier.testTag("daily_search"))
                            Text(if (hindi) "क्षेत्र" else "Region", style = MaterialTheme.typography.titleMedium, color = CivicDeep)
                            key(region) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(options.sortedByDescending { it == region }) { place ->
                                        FilterChip(selected = region == place,
                                            onClick = { region = if (region == place) null else place },
                                            label = { Text(place ?: if (hindi) "सभी क्षेत्र" else "All regions") },
                                            colors = FilterChipDefaults.filterChipColors(containerColor = Color.White,
                                                selectedContainerColor = CivicGreen, selectedLabelColor = Color.White))
                                    }
                                }
                            }
                            if (region != null) Text(if (hindi) "राष्ट्रीय सूचियाँ भी शामिल हैं।" else "Includes national listings.",
                                color = CivicMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    item {
                        Text(if (hindi) "${groups.size} नाम · ${matches.size} प्रविष्टियाँ"
                            else "${groups.size} ${if (groups.size == 1) "name" else "names"} · " +
                                "${matches.size} ${if (matches.size == 1) "listing" else "listings"}",
                            color = CivicDeep, style = MaterialTheme.typography.titleMedium)
                    }
                    if (matches.isEmpty()) item {
                        SchemeNotice(if (hindi) "दूसरा शब्द या क्षेत्र चुनें।" else "Try another keyword or region.",
                            if (hindi) "फ़िल्टर हटाएँ" else "Clear filters") { query = ""; region = null }
                    }
                    if (linkError) item {
                        DetailNotice(if (hindi) "लिंक नहीं खुला।" else "Could not open link.", negative = true)
                    }
                    groups.forEach { (name, rows) ->
                        if (rows.size > 1) {
                            item(key = "group:$name") {
                                DirectoryGroupCard(rows.first().title, rows.size, expanded == name, hindi) {
                                    expanded = if (expanded == name) null else name
                                }
                            }
                        }
                        if (rows.size == 1 || expanded == name) {
                            items(rows) { listing -> DirectoryListingCard(listing, hindi) { onOpen(listing) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryGroupCard(title: String, count: Int, expanded: Boolean, hindi: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        color = Color.White, border = BorderStroke(1.dp, CivicLine)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CivicIcon("schemes", CivicGreen)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = CivicDeep)
                Text(if (expanded) { if (hindi) "सूची छिपाएँ" else "Hide listings" }
                    else { if (hindi) "$count प्रविष्टियाँ देखें" else "Show $count listings" },
                    style = MaterialTheme.typography.bodyMedium, color = CivicGreen)
            }
            Text(if (expanded) "−" else "+", style = MaterialTheme.typography.titleLarge, color = CivicGreen)
        }
    }
}

@Composable
private fun DirectoryListingCard(listing: Listing, hindi: Boolean, onOpen: () -> Unit) {
    ElevatedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(listing.title, style = MaterialTheme.typography.titleMedium, color = CivicDeep)
            Text(listing.publisher, style = MaterialTheme.typography.bodyMedium, color = CivicMuted)
            Text((if (hindi) "अंतिम बार दिखा " else "Last seen ") + listing.seen,
                style = MaterialTheme.typography.bodySmall, color = CivicMuted)
            HorizontalDivider(color = CivicLine)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (hindi) "सरकारी स्रोत खोलें" else "Open official source",
                    color = CivicGreen, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                CivicIcon("arrow", CivicGreen, Modifier.size(20.dp))
            }
        }
    }
}
