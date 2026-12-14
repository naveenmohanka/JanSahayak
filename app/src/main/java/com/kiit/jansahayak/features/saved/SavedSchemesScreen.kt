package com.kiit.jansahayak.features.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SavedSchemesScreen(onBack: () -> Unit, viewModel: SavedViewModel = viewModel()) {
    val schemes by viewModel.savedSchemes.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().background(Color(0xFFF7EBDD)).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Saved Schemes", color = Color(0xFF174B37))
        Text(if (schemes.isEmpty()) "Your saved schemes will appear here." else "${schemes.size} saved schemes")
        Button(onClick = onBack) { Text("Back") }
    }
}
