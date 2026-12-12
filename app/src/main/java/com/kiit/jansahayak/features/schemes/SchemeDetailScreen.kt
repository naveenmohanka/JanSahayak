package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun SchemeDetailScreen(schemeId: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xFFF7EBDD)).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Scheme Details", color = Color(0xFF174B37))
        Text("Details for scheme $schemeId will appear here.")
        Button(onClick = onBack) { Text("Back") }
    }
}
