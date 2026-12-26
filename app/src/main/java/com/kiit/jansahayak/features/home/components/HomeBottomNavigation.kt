package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.components.GlobalMitraButton
import com.kiit.jansahayak.ui.components.mitraButtonDiameter
import com.kiit.jansahayak.ui.theme.*

/** A floating dock, not a full-width navigation bar. It leaves content visible behind it. */
@Composable
fun HomeActionDock(
    selectedLanguage: String,
    onNavigate: (String) -> Unit,
    onMitraClick: () -> Unit
) {
    val diameter = mitraButtonDiameter()
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(
        Modifier.fillMaxWidth().navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp)
    ) {
        // Preserve usable 48dp nav targets even in narrow windows or large font settings.
        val stacked = maxWidth < 208.dp + diameter + 12.dp || fontScale > 1.35f
        if (stacked) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlobalMitraButton(onClick = onMitraClick, selectedLanguage = selectedLanguage)
                HomeBottomNavigation(selectedLanguage, modifier = Modifier.fillMaxWidth(), onNavigate = onNavigate)
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeBottomNavigation(selectedLanguage, modifier = Modifier.weight(1f), onNavigate = onNavigate)
                GlobalMitraButton(onClick = onMitraClick, selectedLanguage = selectedLanguage)
            }
        }
    }
}

@Composable
fun HomeBottomNavigation(
    selectedLanguage: String,
    selectedRoute: String = "home",
    modifier: Modifier = Modifier,
    onNavigate: (String) -> Unit
) {
    val hindi = selectedLanguage.equals("Hindi", true)
    val items = listOf(
        "home" to if (hindi) "होम" else "Home",
        "schemes" to if (hindi) "योजनाएँ" else "Schemes",
        "saved" to if (hindi) "सहेजे गए" else "Saved",
        "profile" to if (hindi) "प्रोफ़ाइल" else "Profile"
    )
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = CivicPaper.copy(alpha = .98f),
        border = BorderStroke(1.dp, CivicLine),
        shadowElevation = 8.dp
    ) {
        Row(
            Modifier.selectableGroup().padding(horizontal = 5.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (route, label) ->
                val selected = route == selectedRoute
                val tint = if (selected) CivicGreen else CivicMuted
                Column(
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                        .clip(CircleShape)
                        .background(if (selected) HomeNavMint else Color.Transparent)
                        .selectable(selected = selected, onClick = { if (!selected) onNavigate(route) }, role = Role.Tab)
                        .padding(horizontal = 1.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CivicIcon(route, tint, Modifier.size(24.dp))
                    Text(label, color = tint, style = MaterialTheme.typography.labelSmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
