package com.kiit.jansahayak.features.mitra.workspace

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun FamilyInputCard(member: FamilyInput, hi: Boolean, update: (FamilyInput) -> Unit,
    remove: () -> Unit, removable: Boolean) {
    Surface(shape = RoundedCornerShape(20.dp), color = Color.White,
        border = BorderStroke(1.dp, CivicLine), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WorkspaceField(member.label, { update(member.copy(label = it.take(40))) },
                if (hi) "सदस्य का नाम या रिश्ता" else "Member label", Modifier.testTag("workspace_member_label"))
            WorkspaceField(member.need, { update(member.copy(need = it.take(200))) },
                if (hi) "ज़रूरत" else "What support is needed?", Modifier.testTag("workspace_member_need"),
                singleLine = false)
            WorkspaceField(member.age, { update(member.copy(age = it.filter(Char::isDigit).take(3))) },
                if (hi) "उम्र (वैकल्पिक)" else "Age (optional)", Modifier.testTag("workspace_member_age"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            WorkspaceField(member.income, { update(member.copy(income = it.filter { c -> c.isDigit() || c == '.' }.take(16))) },
                if (hi) "वार्षिक पारिवारिक आय (वैकल्पिक)" else "Annual family income (optional)",
                Modifier.testTag("workspace_member_income"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            if (removable) TextButton(onClick = remove) { Text(if (hi) "हटाएँ" else "Remove member") }
        }
    }
}

@Composable
internal fun WorkspaceCard(card: ActionCard, hi: Boolean, save: (() -> Unit)?) {
    fun t(en: String, hindi: String) = if (hi) hindi else en
    var expanded by remember(card.id) { mutableStateOf(false) }
    Surface(shape = RoundedCornerShape(18.dp), color = androidx.compose.ui.graphics.Color.White) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(card.name, style = MaterialTheme.typography.titleLarge, color = CivicDeep)
            Text(when (card.outcome) {
                "ELIGIBLE" -> t("Listed conditions met", "दर्ज शर्तें पूरी")
                "UNKNOWN" -> t("More information needed", "और जानकारी चाहिए")
                else -> t("Eligibility rules unavailable", "पात्रता नियम उपलब्ध नहीं")
            }, color = CivicGreen)
            Text(t("Application status", "आवेदन स्थिति") + " · " + card.window, color = CivicMuted)
            Text(t("Confirm final eligibility with the authority.", "अंतिम पात्रता विभाग से जाँचें।"), color = CivicMuted)
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) t("Hide steps", "चरण छिपाएँ") else t("Benefits, documents and steps", "लाभ, दस्तावेज़ और चरण"))
            }
            if (expanded) {
                if (card.benefits.isNotEmpty()) Text(t("Benefits", "लाभ"), color = CivicGreen)
                card.benefits.forEach { Text(it) }
                Text(t("Documents", "दस्तावेज़"), color = CivicGreen)
                if (card.documents.isEmpty()) Text(t("Check the official list.", "आधिकारिक सूची जाँचें।"))
                card.documents.forEach { Text("• $it") }
                Text(t("Application steps", "आवेदन के चरण"), color = CivicGreen)
                if (card.steps.isEmpty()) Text(t("Confirmed steps unavailable.", "पुष्ट चरण उपलब्ध नहीं हैं।"))
                card.steps.forEachIndexed { i, step -> Text("${i + 1}. $step") }
                if (card.missing.isNotEmpty()) Text(t("Check: ", "जाँचें · ") + card.missing.joinToString())
                WorkspaceLink(card.source, t("Official source", "आधिकारिक स्रोत"))
                card.checked?.let { Text(t("Source checked · ", "स्रोत जाँच · ") + it, color = CivicMuted) }
                card.application?.let { WorkspaceLink(it, t("Application portal", "आवेदन पोर्टल")) }
            }
            if (save != null) TextButton(onClick = save) { Text(t("Add to dashboard", "डैशबोर्ड में जोड़ें")) }
        }
    }
}

@Composable
private fun WorkspaceLink(url: String, label: String) {
    val uri = Uri.parse(url)
    val handler = LocalUriHandler.current
    var failed by remember { mutableStateOf(false) }
    if (uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null) {
        TextButton(onClick = { failed = runCatching { handler.openUri(url) }.isFailure }) {
            Text("$label · ${uri.host}")
        }
        if (failed) Text("Could not open link.", color = MaterialTheme.colorScheme.error)
    }
}
