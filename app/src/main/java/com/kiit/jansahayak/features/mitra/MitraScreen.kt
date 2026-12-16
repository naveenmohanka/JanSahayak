
package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.features.mitra.components.MitraSymbol

private val WarmIvory = Color(0xFFF7EBDD)
private val ForestGreen = Color(0xFF174B37)
private val SageGreen = Color(0xFFE8F0D9)

@Composable
fun MitraScreen(
    onBack: () -> Unit,
    viewModel: MitraViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.isLoading) {
        val lastIndex = state.messages.size - 1
        if (lastIndex >= 0) {
            listState.animateScrollToItem(lastIndex)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(WarmIvory)
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MitraSymbol()
            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    "Mitra",
                    color = ForestGreen,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Your JanSahayak assistant",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }

            TextButton(onClick = onBack) {
                Text("Back", color = ForestGreen)
            }
        }

        HorizontalDivider(color = SageGreen)

        Text(
            "Choose a scheme to discuss",
            modifier = Modifier.padding(start = 16.dp, top = 14.dp),
            fontWeight = FontWeight.Medium,
            color = ForestGreen
        )

        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.availableSchemes.isNotEmpty()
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

        if (state.availableSchemes.isEmpty()) {
            Text(
                "Discover schemes first to start a conversation with Mitra.",
                modifier = Modifier.padding(horizontal = 16.dp),
                color = Color.DarkGray
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.messages.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MitraSymbol()
                        Spacer(Modifier.height(14.dp))
                        Text(
                            state.welcomeMessage,
                            color = ForestGreen,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(18.dp))
                        Text("You can ask me about:")
                        listOf(
                            "How can I find government schemes?",
                            "What documents may be required?",
                            "How do I check scheme eligibility?"
                        ).forEach { question ->
                            OutlinedButton(
                                onClick = {
                                    viewModel.onMessageChange(question)
                                    viewModel.sendMessage()
                                },
                                enabled = state.selectedSchemeId.isNotBlank() &&
                                        !state.isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(question, color = ForestGreen)
                            }
                        }
                    }
                }
            }

            items(state.messages) { message ->
                val isUser = message.role == "user"

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) {
                        Arrangement.End
                    } else {
                        Arrangement.Start
                    }
                ) {
                    Surface(
                        color = if (isUser) ForestGreen else Color.White,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.widthIn(max = 290.dp)
                    ) {
                        Text(
                            message.content,
                            modifier = Modifier.padding(14.dp),
                            color = if (isUser) Color.White else ForestGreen
                        )
                    }
                }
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
                error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        HorizontalDivider(color = SageGreen)

        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.messageInput,
                onValueChange = viewModel::onMessageChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask Mitra anything...") },
                shape = RoundedCornerShape(24.dp),
                enabled = state.selectedSchemeId.isNotBlank() &&
                        !state.isLoading,
                maxLines = 3
            )

            Spacer(Modifier.width(8.dp))

            Button(
                onClick = viewModel::sendMessage,
                enabled = state.messageInput.isNotBlank() &&
                        state.selectedSchemeId.isNotBlank() &&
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
