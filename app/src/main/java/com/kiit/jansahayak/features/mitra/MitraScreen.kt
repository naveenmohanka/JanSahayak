
package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.features.mitra.components.MitraSymbol

private val WarmIvory = Color(0xFFF7EBDD)
private val ForestGreen = Color(0xFF174B37)

@Composable
fun MitraScreen(
    onBack: () -> Unit,
    viewModel: MitraViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        MitraSymbol()

        Text(
            text = "Ask Mitra",
            style = MaterialTheme.typography.headlineSmall,
            color = ForestGreen
        )

        Text(
            text = state.welcomeMessage,
            modifier = Modifier.padding(16.dp)
        )

        Button(onClick = onBack) {
            Text("Back")
        }
    }
}
