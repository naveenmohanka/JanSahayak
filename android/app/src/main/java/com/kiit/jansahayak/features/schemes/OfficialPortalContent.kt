package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.components.mitraButtonDiameter
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun OfficialPortalContent(
    hindi: Boolean, loading: Boolean, pageFailed: Boolean, browserError: Boolean,
    onBack: () -> Unit, onRefresh: () -> Unit, onOpenBrowser: () -> Unit,
    webContent: @Composable () -> Unit
) {
    val mitraClearance = mitraButtonDiameter() + 32.dp
    Column(Modifier.fillMaxSize().background(schemePageBrush()).imePadding()) {
        SchemePageHeader("myScheme", if (hindi) "सरकारी योजना पोर्टल" else "Official government portal", hindi, onBack)
        Surface(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, CivicLine)
        ) {
            Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CivicIcon("shield", CivicGreen, Modifier.size(20.dp))
                Column(Modifier.weight(1f)) {
                    Text("myscheme.gov.in", color = CivicDeep, style = MaterialTheme.typography.titleSmall)
                    Text(if (hindi) "बाहरी वेबसाइट" else "External website",
                        color = CivicMuted, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = onRefresh, modifier = Modifier.testTag("portal_refresh")) {
                    CivicIcon("refresh", CivicGreen, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (hindi) "रीफ़्रेश" else "Refresh")
                }
            }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = CivicGreen, trackColor = CivicMint)
        if (pageFailed) {
            Box(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                SchemeNotice(
                    if (hindi) "myScheme अभी उपलब्ध नहीं है। इंटरनेट जाँचें और फिर प्रयास करें।"
                    else "myScheme is unavailable. Check your connection and try again.",
                    if (hindi) "दोबारा प्रयास करें" else "Retry", onClick = onRefresh
                )
            }
        }
        if (browserError) {
            Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                DetailNotice(if (hindi) "ब्राउज़र नहीं खुला।" else "Could not open the browser.", negative = true)
            }
        }
        // Keep the external website intact; only the native wrapper uses JanSahayak styling.
        Box(Modifier.weight(1f).fillMaxWidth().background(Color.White).testTag("portal_web_content")) {
            webContent()
        }
        Surface(color = HomeCream, modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                    .heightIn(min = mitraButtonDiameter() + 12.dp)
                    .padding(start = 12.dp, end = mitraClearance, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = onOpenBrowser, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .testTag("portal_open_browser"),
                    colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep),
                    shape = RoundedCornerShape(18.dp)) {
                    Text(if (hindi) "ब्राउज़र में खोलें" else "Open in browser", modifier = Modifier.weight(1f))
                    CivicIcon("arrow", CivicDeep, Modifier.size(20.dp))
                }
            }
        }
    }
}
