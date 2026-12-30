package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.model.ApplicationLifecycle
import com.kiit.jansahayak.data.model.effectiveStatus
import com.kiit.jansahayak.ui.theme.*

internal fun applicationStatusLabel(status: String, hi: Boolean): String = when (status) {
    "OPEN" -> if (hi) "आवेदन खुले हैं" else "Applications open"
    "ONGOING" -> if (hi) "निरंतर आवेदन" else "Ongoing applications"
    "CLOSING_SOON" -> if (hi) "जल्द बंद होंगे" else "Closing soon"
    "UPCOMING" -> if (hi) "जल्द शुरू होंगे" else "Upcoming applications"
    "RECENTLY_CLOSED" -> if (hi) "हाल में बंद" else "Recently closed"
    "ARCHIVED" -> if (hi) "पुरानी आवेदन अवधि" else "Archived application window"
    else -> if (hi) "आवेदन की स्थिति अपुष्ट" else "Application status unverified"
}

@Composable
internal fun ApplicationLifecycleBadge(window: ApplicationLifecycle?, hi: Boolean, detail: Boolean = false) {
    val status = window.effectiveStatus()
    val (background, foreground) = when (status) {
        "OPEN", "ONGOING" -> HomeNavMint to CivicDeep
        "RECENTLY_CLOSED", "ARCHIVED" -> Color(0xFFF1E5E5) to Color(0xFF873D3D)
        else -> Color(0xFFFFEBCD) to Color(0xFF80520B)
    }
    Column {
        Surface(color = background, shape = RoundedCornerShape(12.dp)) {
            Text(applicationStatusLabel(status, hi), color = foreground,
                style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
        }
        if (detail) {
            window?.closesOn?.let { Text((if (hi) "दर्ज अंतिम तिथि: " else "Recorded closing date: ") + it, color = CivicMuted) }
            window?.verifiedOn?.let { Text((if (hi) "आवेदन अवधि का सत्यापन: " else "Window verified: ") + it, color = CivicMuted) }
            if (status == "UNVERIFIED") Text(if (hi) "आवेदन खुला है या नहीं, आधिकारिक स्रोत से जाँचें।"
                else "Check the official source before assuming applications are open.", color = CivicMuted)
        }
    }
}
