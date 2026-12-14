package com.kiit.jansahayak.features.home.components

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun HomeBottomNavigation(onNavigate: (String) -> Unit) {
    NavigationBar(containerColor = Color.White) {
        listOf("Home" to "home", "Schemes" to "schemes", "Saved" to "saved", "Profile" to "profile").forEach { (label, route) ->
            NavigationBarItem(
                selected = route == "home",
                onClick = { if (route != "home") onNavigate(route) },
                icon = { Text(label.take(1)) },
                label = { Text(label) }
            )
        }
    }
}
