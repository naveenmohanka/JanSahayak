package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun MitraContent(
    state: MitraUiState, language: String, onLanguageChange: (String) -> Unit,
    onBack: () -> Unit, onSelect: (String) -> Unit, onMessageChange: (String) -> Unit,
    onSend: () -> Unit, onToggleListening: () -> Unit, onQuestion: (String) -> Unit,
    onDiscoverSchemes: () -> Unit = {},
    onGeneralMode: (() -> Unit)? = null
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.messages.size, state.isLoading) {
        // Privacy notice is item zero; loading indicator follows the last message.
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size + if (state.isLoading) 1 else 0)
        } else {
            listState.scrollToItem(0)
        }
    }
    Column(
        Modifier.fillMaxSize().background(CivicDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize()
            .background(Brush.verticalGradient(listOf(HomeCream, HomeGarden, CivicPaper)))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .imePadding()) {
            MitraHeader(language, onLanguageChange, onBack)
            onGeneralMode?.let { action ->
                androidx.compose.material3.TextButton(onClick = action, modifier = Modifier.fillMaxWidth()) {
                    androidx.compose.material3.Text(if (language == "Hindi") "सामान्य मित्र चैट" else "General Mitra chat", color = CivicGreen)
                }
            }
            if (state.availableSchemes.isNotEmpty()) {
                MitraSchemeSelector(state, language, onSelect)
            }
            MitraVoiceStatus(state, language)
            MitraChatArea(state, language, listState, onToggleListening, onQuestion,
                Modifier.weight(1f), onDiscoverSchemes)
            if (state.availableSchemes.isNotEmpty() || state.messages.isNotEmpty()) {
                MitraInput(state, language, onMessageChange, onSend, onToggleListening)
            }
        }
    }
}
