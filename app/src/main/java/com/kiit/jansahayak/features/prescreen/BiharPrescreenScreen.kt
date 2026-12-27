package com.kiit.jansahayak.features.prescreen

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kiit.jansahayak.data.remote.api.BiharPrescreenApi
import com.kiit.jansahayak.data.remote.dto.BiharPrescreenRuleDto
import com.kiit.jansahayak.data.remote.network.RetrofitClient
import com.kiit.jansahayak.features.schemes.*
import com.kiit.jansahayak.ui.theme.CivicMuted
import kotlinx.coroutines.CancellationException

private fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

@Composable
internal fun BiharPrescreenScreen(
    selectedLanguage: String, onBack: () -> Unit,
    api: BiharPrescreenApi = RetrofitClient.biharPrescreenApi
) {
    val hindi = selectedLanguage.equals("Hindi", true) || selectedLanguage in setOf("हिंदी", "हिन्दी")
    val window = LocalContext.current.activity()?.window
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var selected by remember { mutableStateOf<String?>(null) }
    // A backgrounded screen must discard the questionnaire and any result.
    DisposableEffect(window, lifecycle) {
        val secureBefore = ((window?.attributes?.flags ?: 0) and WindowManager.LayoutParams.FLAG_SECURE) != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) selected = null
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (!secureBefore) window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
    BackHandler(enabled = selected != null) { selected = null }
    Column(Modifier.fillMaxSize().background(schemePageBrush()).safeDrawingPadding().imePadding()) {
        SchemePageHeader(
            if (hindi) "बिहार पात्रता पूर्व-जाँच" else "Bihar eligibility pre-screen",
            "", hindi, { if (selected != null) selected = null else onBack() }
        )
        val ruleId = selected
        if (ruleId == null) {
            RuleList(api, hindi) { selected = it }
        } else {
            key(ruleId) { RuleDetail(api, ruleId, hindi) }
        }
    }
}

@Composable
private fun RuleList(api: BiharPrescreenApi, hindi: Boolean, select: (String) -> Unit) {
    var rules by remember { mutableStateOf<List<BiharPrescreenRuleDto>?>(null) }
    var error by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        error = false
        try { rules = api.rules().rules.orEmpty() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { error = true }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DetailNotice(if (hindi) "यह केवल बिहार की कुछ योजनाओं की प्रारंभिक जाँच है। अंतिम निर्णय विभाग का है।"
        else "Preliminary screening for selected Bihar schemes. The department makes the final decision.")
        when {
            error -> {
                DetailNotice(if (hindi) "पूर्व-जाँच अभी उपलब्ध नहीं है।" else "Pre-screen is not available right now.")
                OutlinedButton(onClick = { attempt++ }) { Text(if (hindi) "फिर कोशिश करें" else "Retry") }
            }
            rules == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            rules.orEmpty().isEmpty() -> Text(if (hindi) "कोई पूर्व-जाँच उपलब्ध नहीं" else "No pre-screens available")
            else -> rules.orEmpty().forEach { rule ->
                DetailSection(rule.name, "schemes") {
                    if (!rule.enabled) Text(if (hindi) "केवल पुरानी अवधि की जानकारी" else "Historical cycle — information only", color = CivicMuted)
                    TextButton(onClick = { select(rule.id) }) {
                        Text(if (hindi) "विवरण देखें" else "View details")
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleDetail(api: BiharPrescreenApi, ruleId: String, hindi: Boolean) {
    var detail by remember { mutableStateOf<BiharPrescreenRuleDto?>(null) }
    var error by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        error = false
        try { detail = api.detail(ruleId) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { error = true }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (error) {
            DetailNotice(if (hindi) "विवरण उपलब्ध नहीं हैं।" else "Rule details are unavailable.")
            OutlinedButton(onClick = { attempt++ }) { Text(if (hindi) "फिर कोशिश करें" else "Retry") }
        } else {
            val rule = detail
            if (rule == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            else {
                DetailSection(rule.name, "schemes") {
                    if (hindi) Text("आधिकारिक शर्तों का मूल पाठ अंग्रेज़ी में है।", color = CivicMuted)
                    rule.benefit?.let { Text(it) }
                    rule.cycleNote?.let { Text(it, color = CivicMuted) }
                    rule.documents.orEmpty().forEach { Text("• " + it) }
                    rule.unknowns.orEmpty().forEach { Text(it, color = CivicMuted) }
                    rule.sources.orEmpty().forEach { source ->
                        OfficialCatalogueLink(source.url, source.name ?: "Official source", hindi)
                    }
                }
                if (rule.enabled) PrivateQuestionnaire(api, rule, hindi)
                else DetailNotice(if (hindi) "पुरानी आवेदन अवधि के लिए प्रश्न स्वीकार नहीं होते।"
                    else "Personal answers are not accepted for this historical cycle.")
            }
        }
    }
}
