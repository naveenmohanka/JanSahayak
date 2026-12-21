
package com.kiit.jansahayak.features.home.components

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun HomeBottomNavigation(
    selectedLanguage: String,
    selectedRoute: String = "home",
    onNavigate: (String) -> Unit
) {
    val isHindi = selectedLanguage.equals(
        "Hindi",
        ignoreCase = true
    )

    val items = listOf(
        Triple("Dashboard", "dashboard", "D"),
        Triple(
            if (isHindi) "होम" else "Home",
            "home",
            "H"
        ),
        Triple(
            if (isHindi) "योजनाएँ" else "Schemes",
            "schemes",
            "S"
        ),
        Triple(
            if (isHindi) "सहेजे गए" else "Saved",
            "saved",
            "♡"
        ),
        Triple(
            if (isHindi) "प्रोफाइल" else "Profile",
            "profile",
            "P"
        )
    )

    NavigationBar(
        containerColor = Color(0xFFF7EBDD),
        tonalElevation = 0.dp
    ) {
        items.forEach { (label, route, iconText) ->

            NavigationBarItem(
                selected = route == selectedRoute,
                onClick = {
                    if (route != selectedRoute) {
                        onNavigate(route)
                    }
                },
                icon = {
                    Text(text = iconText)
                },
                label = {
                    Text(text = label)
                }
            )
        }
    }
}
