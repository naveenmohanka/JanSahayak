package com.kiit.jansahayak.features.schemes

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.gson.JsonObject
import com.kiit.jansahayak.data.remote.api.NormalizedCatalogueApi
import com.kiit.jansahayak.data.model.officialSchemeUrl
import com.kiit.jansahayak.data.model.effectiveStatus
import com.kiit.jansahayak.data.model.canUseApplicationLink
import com.kiit.jansahayak.data.remote.dto.NormalizedSchemeDto
import com.kiit.jansahayak.ui.theme.*
import com.kiit.jansahayak.features.documents.DocumentAssistantButton
import com.kiit.jansahayak.features.documents.DocumentNeed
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
    val application = scheme.applicationLifecycle?.toDomain()
    Column(Modifier.fillMaxSize().background(schemePageBrush()).safeDrawingPadding().imePadding()) {
        SchemePageHeader(if (hindi) "योजना की जानकारी" else "Scheme details", "", hindi, back)
        LazyColumn(modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)) {
            item {
                DetailHero(scheme.name, scheme.category, classificationLabel(scheme.classification, hindi), hindi)
            }
            item {
                ApplicationLifecycleBadge(application, hindi, detail = true)
                OfficialCatalogueLink(application?.sourceUrl, if (hindi) "आवेदन अवधि का आधिकारिक स्रोत" else "Application-window source", hindi)
            }
            if (stale) item {
                DetailNotice(if (hindi) "सहेजी गई जानकारी • नई जानकारी उपलब्ध नहीं है।"
                    else "Saved listing · detail refresh unavailable")
            }
            if (scheme.verificationMethod == "AI_SOURCE_CHECKED") item {
                DetailNotice(if (hindi) "AI ने आधिकारिक स्रोत से जानकारी जाँची है। व्यक्तिगत पात्रता की पुष्टि विभाग करेगा।"
                    else "AI source-checked information. The authority must confirm individual eligibility.")
            }
            if (!verified) item {
                DetailNotice(if (hindi) "पात्रता और आवेदन की स्थिति सत्यापित नहीं है।"
                    else "Eligibility and application status are unverified. Check the official source.")
            }
            if (verified && application.canUseApplicationLink() && eligibilityFields(scheme).isNotEmpty()) item {
                DetailSection(if (hindi) "पात्रता जाँच" else "Eligibility check", "profile") {
                    Text(if (hindi) "अपनी जानकारी के आधार पर शर्तों की जाँच करें।"
                        else "Check the available eligibility conditions using your details.", color = CivicMuted)
                    DetailEligibilityAction(hindi) { checkEligibility = true }
                }
            }
            scheme.description?.takeIf { it.isNotBlank() }?.let { description ->
                item {
                    DetailSection(if (hindi) "योजना के बारे में" else "About the scheme", "schemes") {
                        Text(description)
                    }
                }
            }
            item {
                DetailSection(if (hindi) "लागू क्षेत्र" else "Applicable regions", "home") {
                    val scope = if (scheme.scopeKnown) scheme.states.joinToString().ifBlank { "—" }
                        else if (hindi) "अज्ञात" else "Unknown"
                    Text(scope)
                    if (scheme.districts.isNotEmpty()) Text(scheme.districts.joinToString())
                }
            }
            if (scheme.benefits.isNotEmpty()) item {
                DetailSection(if (hindi) "लाभ" else "Benefits", "leaf") {
                    DetailBullets(scheme.benefits, if (hindi) "लाभ सूची उपलब्ध नहीं है।" else "Benefits not listed.")
                }
            }
            if (scheme.evidence.isNotEmpty()) item {
                DetailSection(if (hindi) "पात्रता की जानकारी" else "Eligibility information", "profile") {
                    DetailBullets(scheme.evidence, "")
                }
            }
            val steps = scheme.applicationSteps.orEmpty().mapNotNull { entry ->
                when {
                    entry.isJsonPrimitive && entry.asJsonPrimitive.isString -> entry.asString
                    entry.isJsonObject -> listOf(entry.asJsonObject.stringField("title"),
                        entry.asJsonObject.stringField("description")).filter { it.isNotBlank() }.distinct().joinToString(" — ")
                    else -> null
                }
            }.filter { it.isNotBlank() }
            if (steps.isNotEmpty()) item {
                DetailSection(if (hindi) "आवेदन कैसे करें" else "How to apply", "schemes") {
                    DetailBullets(steps, "")
                }
            }
            if (scheme.documents.isNotEmpty()) item {
                DetailSection(if (hindi) "आवश्यक दस्तावेज़" else "Required documents", "schemes") {
                    DetailBullets(scheme.documents, if (hindi) "दस्तावेज़ सूची उपलब्ध नहीं है।" else "Documents not listed.")
                    if (verified) DocumentAssistantButton(scheme.id, scheme.name,
                        scheme.documents.filter { it.isNotBlank() }.distinct().map { DocumentNeed(it) },
                        scheme.informationUrl, hindi)
                }
            }
            if (scheme.documents.isEmpty() && verified) item {
                DetailNotice(if (hindi) "दस्तावेज़ों की सूची उपलब्ध नहीं है। आधिकारिक स्रोत देखें।" else "Document list unavailable. Check the official source.")
            }
            item {
                DetailSection(if (hindi) "आधिकारिक जानकारी और आवेदन" else "Official information & application", "arrow") {
                    if (verified && application.canUseApplicationLink()) OfficialCatalogueLink(scheme.applicationUrl,
                        if (application.effectiveStatus() == "UNVERIFIED") {
                            if (hindi) "आवेदन की स्थिति जाँचें" else "Check application availability"
                        } else if (hindi) "आवेदन पोर्टल" else "Application portal", hindi)
                    val officialUrl = officialSchemeUrl(scheme.informationUrl, scheme.sources.map {
                        it.stringField("source_type") to it.stringField("url")
                    })
                    OfficialSchemeInformationLink(officialUrl, hindi)
                    if (officialUrl == null && (!verified || scheme.applicationUrl.isNullOrBlank())) {
                        Text(if (hindi) "नीचे दिए स्रोत देखें।" else "Check the sources below for official information.", color = CivicMuted)
                    }
                }
            }
            item {
                DetailSection(if (hindi) "स्रोत" else "Sources", "book") {
                    scheme.verifiedAt?.let { Text((if (hindi) "सत्यापन: " else "Verified: ") + it) }
                    scheme.freshness?.let { Text((if (hindi) "अंतिम अपडेट: " else "Last seen: ") + it.take(10)) }
                    scheme.sources.distinctBy { it.stringField("url") }.forEach { source ->
                        val url = source.stringField("url")
                        OfficialCatalogueLink(url, source.stringField("source_name").ifBlank { url }, hindi)
                    }
                    if (scheme.sources.isEmpty()) Text(if (hindi) "स्रोत सूची उपलब्ध नहीं है।" else "Source list not available.",
                        color = CivicMuted)
                    Text(if (hindi) "अंतिम मंज़ूरी संबंधित सरकारी प्राधिकरण तय करता है।"
                        else "Final approval is determined by the concerned government authority.",
                        style = MaterialTheme.typography.bodySmall, color = CivicMuted)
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
