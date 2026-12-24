
package com.kiit.jansahayak.features.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SavedSchemesScreen(
    onBack: () -> Unit,
    onSchemeClick: (String) -> Unit = {},
    selectedLanguage: String = "English",
    viewModel: SavedViewModel = viewModel()
) {
    val schemes by viewModel.savedSchemes.collectAsStateWithLifecycle()
    val hindi = selectedLanguage.equals("Hindi", true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7EBDD))
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(if (hindi) "सहेजी गई योजनाएँ" else "Saved Schemes", color = Color(0xFF174B37))
        Text(if (hindi) "ये सहेजी गई जानकारियाँ हैं, पात्रता की पुष्टि नहीं।" else "Bookmarks contain scheme information, not a current eligibility decision.")

        if (schemes.isEmpty()) {
            Text("No saved schemes yet.")
            Text("Schemes you save will appear here.")
        } else {
            Text("${schemes.size} saved schemes")

            schemes.forEach { scheme ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            scheme.name,
                            color = Color(0xFF174B37)
                        )

                        Text(scheme.category)
                        Text(scheme.description)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { onSchemeClick(scheme.id) }) {
                                Text(if (hindi) "विवरण देखें" else "View details")
                            }
                            Button(onClick = { viewModel.unsaveScheme(scheme.id) }) {
                                Text(if (hindi) "हटाएँ" else "Unsave")
                            }
                        }
                    }
                }
            }
        }

        Button(onClick = onBack) {
            Text(if (hindi) "वापस" else "Back")
        }
    }
}
