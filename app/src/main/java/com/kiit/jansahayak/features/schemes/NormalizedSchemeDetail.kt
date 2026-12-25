package com.kiit.jansahayak.features.schemes

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.gson.JsonObject
import com.kiit.jansahayak.data.remote.api.NormalizedCatalogueApi
import com.kiit.jansahayak.data.remote.dto.NormalizedSchemeDto
import kotlinx.coroutines.CancellationException

internal fun JsonObject.stringField(name: String): String =
    get(name)?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()

@Composable
internal fun NormalizedSchemeDetail(
    snapshot: NormalizedSchemeDto, hindi: Boolean, api: NormalizedCatalogueApi,
    initialAnswers: Map<String, String> = emptyMap(), back: () -> Unit
) {
    var scheme by remember(snapshot.id) { mutableStateOf(snapshot) }
    var stale by remember(snapshot.id) { mutableStateOf(false) }
    var checkEligibility by remember(snapshot.id) { mutableStateOf(false) }
    LaunchedEffect(snapshot.id) {
        try {
            scheme = api.normalizedDetail(snapshot.id)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            stale = true
        }
    }
    if (checkEligibility) {
        NormalizedEligibilityForm(scheme, hindi, api, initialAnswers) { checkEligibility = false }
        return
    }
    val verified = scheme.classification == "VERIFIED_SCHEME"
    Column(Modifier.safeDrawingPadding().imePadding().padding(16.dp)) {
        TextButton(onClick = back) { Text(if (hindi) "← वापस" else "← Back") }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(scheme.name, style = MaterialTheme.typography.headlineSmall)
                Text(classificationLabel(scheme.classification, hindi),
                    color = MaterialTheme.colorScheme.primary)
                if (stale) Text(if (hindi) "सहेजी गई जानकारी" else "Saved listing · detail refresh unavailable")
                if (!verified) Text(
                    if (hindi) "पात्रता और आवेदन की स्थिति सत्यापित नहीं है।"
                    else "Eligibility and application status are unverified. Check the official source.",
                    style = MaterialTheme.typography.bodyMedium)
            }
            scheme.description?.takeIf { it.isNotBlank() }?.let { description ->
                item { Text(description) }
            }
            item {
                val scope = if (scheme.scopeKnown) scheme.states.joinToString().ifBlank { "—" }
                    else if (hindi) "अज्ञात" else "Unknown"
                Text((if (hindi) "लागू क्षेत्र: " else "Applicable regions: ") + scope)
                if (scheme.districts.isNotEmpty()) Text(scheme.districts.joinToString())
                scheme.verifiedAt?.let { Text((if (hindi) "सत्यापन: " else "Verified: ") + it) }
                scheme.freshness?.let { Text((if (hindi) "अंतिम अपडेट: " else "Last seen: ") + it.take(10)) }
            }
            if (scheme.benefits.isNotEmpty()) item {
                Text(if (hindi) "लाभ" else "Benefits", style = MaterialTheme.typography.titleMedium)
                scheme.benefits.forEach { Text("• " + it) }
            }
            if (scheme.documents.isNotEmpty()) item {
                Text(if (hindi) "आवश्यक दस्तावेज़" else "Required documents",
                    style = MaterialTheme.typography.titleMedium)
                scheme.documents.forEach { Text("• " + it) }
            }
            if (verified && eligibilityFields(scheme).isNotEmpty()) item {
                Button(onClick = { checkEligibility = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (hindi) "मेरी पात्रता जाँचें" else "Check my eligibility")
                }
            }
            item {
                scheme.deadline?.let {
                    Text((if (hindi) "आवेदन की अंतिम तिथि: " else "Application deadline: ") + it)
                }
                if (verified) OfficialCatalogueLink(scheme.applicationUrl, if (hindi) "आवेदन करें" else "Application portal", hindi)
                OfficialCatalogueLink(scheme.informationUrl, if (hindi) "आधिकारिक जानकारी" else "Official information", hindi)
                Text(if (hindi) "स्रोत" else "Sources", style = MaterialTheme.typography.titleMedium)
                scheme.sources.distinctBy { it.stringField("url") }.forEach { source ->
                    val url = source.stringField("url")
                    OfficialCatalogueLink(url, source.stringField("source_name").ifBlank { url }, hindi)
                }
            }
        }
    }
}

@Composable
internal fun OfficialCatalogueLink(raw: String?, label: String, hindi: Boolean) {
    if (raw.isNullOrBlank()) return
    val uri = Uri.parse(raw)
    val host = uri.host ?: return
    if (uri.scheme != "https" || uri.encodedAuthority != host || !host.contains('.')) return
    val context = LocalContext.current
    var error by remember(raw) { mutableStateOf(false) }
    TextButton(onClick = {
        error = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.isFailure
    }) { Text(label) }
    if (error) Text(if (hindi) "लिंक नहीं खुला" else "Could not open link")
}
