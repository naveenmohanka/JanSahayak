package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("Back", color = ForestGreen)
            }

            Spacer(Modifier.width(12.dp))

            MitraSymbol()

            Spacer(Modifier.width(12.dp))

            Text(
                text = "Ask Mitra",
                style = MaterialTheme.typography.headlineSmall,
                color = ForestGreen
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Choose a scheme to discuss",
            style = MaterialTheme.typography.titleMedium
        )

        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                val selected = state.availableSchemes
                    .firstOrNull { it.id == state.selectedSchemeId }

                Text(selected?.name ?: "Select a scheme")
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                state.availableSchemes.forEach { scheme ->
                    DropdownMenuItem(
                        text = { Text(scheme.name) },
                        onClick = {
                            viewModel.selectScheme(scheme.id)
                            expanded = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (state.availableSchemes.isEmpty()) {
            Text(
                text = "Discover schemes first to start a conversation with Mitra.",
                color = Color.DarkGray
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.messages.isEmpty()) {
                item {
                    Text(
                        text = state.welcomeMessage,
                        modifier = Modifier.padding(8.dp),
                        color = ForestGreen
                    )
                }
            }

            items(state.messages) { message ->
                MessageBubble(message)
            }

            if (state.isLoading) {
                item {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = ForestGreen
                    )
                }
            }
        }

        state.error?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.messageInput,
                onValueChange = viewModel::onMessageChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask Mitra something...") },
                enabled = !state.isLoading,
                maxLines = 3
            )

            Spacer(Modifier.width(8.dp))

            Button(
                onClick = viewModel::sendMessage,
                enabled = state.messageInput.isNotBlank() &&
                        !state.isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForestGreen
                )
            ) {
                Text("Send")
            }
        }
    }
}

@Composable
private fun MessageBubble(message: MitraMessage) {
    val isUser = message.role == "user"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {
        Surface(
            color = if (isUser) ForestGreen else Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = message.content,
                color = if (isUser) Color.White else Color.Black,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

