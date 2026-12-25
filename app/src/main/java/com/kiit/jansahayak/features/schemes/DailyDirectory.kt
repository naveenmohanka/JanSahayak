package com.kiit.jansahayak.features.schemes

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

private const val FEED =
    "https://raw.githubusercontent.com/naveenmohanka/JanSahayak/scheme-feed/directory.json"

private data class Listing(val title: String, val publisher: String, val seen: String, val link: Uri)
private data class Directory(val date: String, val entries: List<Listing>)

private fun Listing.region(): String? = when {
    ", " in publisher -> publisher.substringAfterLast(", ")
    publisher.startsWith("Bihar ") -> "Bihar"
    publisher.startsWith("Kerala ") -> "Kerala"
    else -> null
}

private fun downloadDirectory(): Directory {
    val connection = URL(FEED).openConnection() as HttpsURLConnection
    connection.connectTimeout = 10000
    connection.readTimeout = 15000
    try {
        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val rows = json.getJSONArray("items")
        val entries = buildList {
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                val link = Uri.parse(row.getString("url"))
                val host = link.host ?: continue
                if (link.scheme != "https" || link.encodedAuthority != host) continue
                if (!host.endsWith(".gov.in") && !host.endsWith(".nic.in")) continue
                add(Listing(row.getString("name"), row.getString("publisher"),
                    row.getString("seen"), link))
            }
        }
        return Directory(json.getString("updated").take(10), entries)
    } finally {
        connection.disconnect()
    }
}

@Composable
internal fun DailyDirectoryButton(hindi: Boolean) {
    var visible by remember { mutableStateOf(false) }
    TextButton(onClick = { visible = true }) {
        Text(if (hindi) "सरकारी पोर्टल की नई सूची" else "Search daily government listings")
    }
    if (!visible) return
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var region by remember { mutableStateOf<String?>(null) }
    var expanded by remember(query, region) { mutableStateOf<String?>(null) }
    var data by remember { mutableStateOf<Directory?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var linkError by remember { mutableStateOf(false) }
    LaunchedEffect(attempt) {
        failed = false
        data = withContext(Dispatchers.IO) {
            runCatching { downloadDirectory() }.getOrNull()
        }
        failed = data == null
    }
    Dialog(onDismissRequest = { visible = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().imePadding().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (hindi) "सरकारी सूची" else "Official listings",
                        style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { visible = false }) { Text(if (hindi) "बंद करें" else "Close") }
                }
                val directory = data
                when {
                    failed -> {
                        Text(if (hindi) "सूची लोड नहीं हुई।" else "Could not load the directory.")
                        Button(onClick = { attempt++ }) { Text(if (hindi) "फिर कोशिश करें" else "Retry") }
                    }
                    directory == null -> CircularProgressIndicator()
                    else -> {
                        Text(if (hindi) "सूची • ${directory.date} UTC" else "Updated ${directory.date} UTC")
                        Text(if (hindi) "पात्रता और आवेदन की तारीख पोर्टल पर जाँचें। जिला प्रकाशक है।"
                             else "District names identify publishers. Check eligibility and dates on the portal.",
                             style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value = query, onValueChange = { query = it },
                            label = { Text(if (hindi) "योजना या जिला" else "Scheme or district") },
                            singleLine = true, modifier = Modifier.fillMaxWidth())
                        val regions = remember(directory) {
                            directory.entries.mapNotNull { it.region() }.distinct().sorted()
                        }
                        val options = remember(regions) { listOf<String?>(null) + regions }
                        key(region) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(options.sortedByDescending { it == region }) { place ->
                                    FilterChip(
                                        selected = region == place,
                                        onClick = { region = if (region == place) null else place },
                                        label = { Text(place ?: if (hindi) "सभी क्षेत्र" else "All regions") }
                                    )
                                }
                            }
                        }
                        if (region != null) {
                            Text(if (hindi) "राष्ट्रीय सूचियाँ भी शामिल हैं।" else "Includes national listings.",
                                style = MaterialTheme.typography.bodySmall)
                        }
                        val matches = remember(directory, query, region) {
                            val terms = query.trim().split(Regex("\\s+"))
                            directory.entries.filter { row ->
                                (region == null || row.region() == null || row.region() == region) &&
                                    terms.all { row.title.contains(it, true) || row.publisher.contains(it, true) }
                            }.sortedBy { region != null && it.region() == null }
                        }
                        val groups = remember(matches) { matches.groupBy { it.title.trim().lowercase() } }
                        Text(if (hindi) "${groups.size} नाम · ${matches.size} प्रविष्टियाँ"
                             else "${groups.size} names · ${matches.size} listings")
                        if (matches.isEmpty()) {
                            Text(if (hindi) "दूसरा शब्द या क्षेत्र चुनें।" else "Try another keyword or region.")
                            TextButton(onClick = { query = ""; region = null }) {
                                Text(if (hindi) "फ़िल्टर हटाएँ" else "Clear filters")
                            }
                        }
                        if (linkError) Text(if (hindi) "लिंक नहीं खुला।" else "Could not open link.")
                        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                        LaunchedEffect(query, region) { listState.scrollToItem(0) }
                        LazyColumn(Modifier.weight(1f), state = listState) {
                            groups.forEach { (name, rows) ->
                                if (rows.size > 1) {
                                    item(key = "group:$name") {
                                        TextButton(onClick = {
                                            expanded = if (expanded == name) null else name
                                        }, modifier = Modifier.fillMaxWidth()) {
                                            Column(Modifier.fillMaxWidth()) {
                                                Text(rows.first().title)
                                                Text(if (expanded == name) {
                                                    if (hindi) "सूची छिपाएँ" else "Hide listings"
                                                } else if (hindi) "${rows.size} प्रविष्टियाँ देखें"
                                                else "Show ${rows.size} listings")
                                            }
                                        }
                                        HorizontalDivider()
                                    }
                                }
                                if (rows.size == 1 || expanded == name) {
                                    items(rows) { item ->
                                        TextButton(onClick = {
                                            linkError = runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, item.link))
                                            }.isFailure
                                        }, modifier = Modifier.fillMaxWidth()) {
                                            Column(Modifier.fillMaxWidth()) {
                                                Text(item.title)
                                                Text(item.publisher, style = MaterialTheme.typography.bodySmall)
                                                Text((if (hindi) "अंतिम बार दिखा " else "Last seen ") + item.seen,
                                                    style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        HorizontalDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
