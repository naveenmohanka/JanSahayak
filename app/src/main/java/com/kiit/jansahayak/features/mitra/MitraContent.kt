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
    onSend: () -> Unit, onToggleListening: () -> Unit, onQuestion: (String) -> Unit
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
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(HomeCream, HomeGarden, CivicPaper)))
            .safeDrawingPadding().imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize()) {
            MitraHeader(language, onLanguageChange, onBack)
            MitraSchemeSelector(state, language, onSelect)
            MitraVoiceStatus(state, language)
            MitraChatArea(state, language, listState, onToggleListening, onQuestion, Modifier.weight(1f))
            MitraInput(state, language, onMessageChange, onSend, onToggleListening)
        }
    }
}
