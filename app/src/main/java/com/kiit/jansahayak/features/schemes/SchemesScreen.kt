package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.features.eligibility.components.eligibilityLabel

private val WarmIvory = Color(0xFFF7EBDD)
private val ForestGreen = Color(0xFF174B37)

@Composable
fun SchemesScreen(onBack: () -> Unit, onSchemeClick: (String) -> Unit, viewModel: SchemesViewModel = viewModel()) {
    val schemes by viewModel.schemes.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().background(WarmIvory).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Government Schemes", color = ForestGreen, fontWeight = FontWeight.Bold)
        Text("Back", modifier = Modifier.clickable(onClick = onBack), color = ForestGreen)
        if (schemes.isEmpty()) {
            Text("No active matching schemes were found.", color = Color.DarkGray)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(schemes) { scheme ->
                    Card(onClick = { onSchemeClick(scheme.id) }, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(scheme.name, color = ForestGreen, fontWeight = FontWeight.Bold)
                            Text(scheme.description, color = Color.DarkGray)
                            Text(eligibilityLabel(scheme.eligibilityStatus), color = ForestGreen)
                        }
                    }
                }
            }
        }
    }
}
