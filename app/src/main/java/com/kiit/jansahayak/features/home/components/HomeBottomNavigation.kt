package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
fun HomeBottomNavigation(
    selectedLanguage: String,
    selectedRoute: String = "home",
    onNavigate: (String) -> Unit
) {
    val hindi = selectedLanguage.equals("Hindi", true)
    val items = listOf(
        "home" to if (hindi) "होम" else "Home",
        "schemes" to if (hindi) "योजनाएँ" else "Schemes",
        "saved" to if (hindi) "सहेजे गए" else "Saved",
        "profile" to if (hindi) "प्रोफ़ाइल" else "Profile"
    )
    Column {
    NavigationBar(modifier = Modifier.clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)),
        containerColor = CivicPaper, tonalElevation = 0.dp) {
        items.forEach { (route, label) ->
            val selected = route == selectedRoute
            NavigationBarItem(
                selected = selected,
                onClick = { if (!selected) onNavigate(route) },
                icon = { CivicIcon(route, if (selected) CivicGreen else CivicMuted) },
                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = HomeNavMint,
                    selectedTextColor = CivicGreen,
                    unselectedTextColor = CivicMuted
                )
            )
        }
    }
}
}
