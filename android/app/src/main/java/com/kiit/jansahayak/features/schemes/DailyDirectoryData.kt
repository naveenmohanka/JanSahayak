package com.kiit.jansahayak.features.schemes

import android.net.Uri
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

private const val FEED =
    "https://raw.githubusercontent.com/naveenmohanka/JanSahayak/scheme-feed/directory.json"

internal data class Listing(val title: String, val publisher: String, val seen: String, val link: Uri)
internal data class Directory(val date: String, val entries: List<Listing>)

internal fun Listing.region(): String? = when {
    ", " in publisher -> publisher.substringAfterLast(", ")
    publisher.startsWith("Bihar ") -> "Bihar"
    publisher.startsWith("Kerala ") -> "Kerala"
    else -> null
}

internal fun downloadDirectory(): Directory {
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

internal fun directoryMatches(directory: Directory, query: String, region: String?): List<Listing> {
    val terms = query.trim().split(Regex("\\s+"))
    return directory.entries.filter { row ->
        (region == null || row.region() == null || row.region() == region) &&
            terms.all { row.title.contains(it, true) || row.publisher.contains(it, true) }
    }.sortedBy { region != null && it.region() == null }
}
