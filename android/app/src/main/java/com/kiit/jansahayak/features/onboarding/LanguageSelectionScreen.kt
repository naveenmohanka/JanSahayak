package com.kiit.jansahayak.features.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.schemes.schemePageBrush
import com.kiit.jansahayak.ui.theme.*

@Composable
fun LanguageSelectionScreen(onContinue: (String) -> Unit) {
    var selectedLanguage by rememberSaveable { mutableStateOf("English") }
    val hindi = selectedLanguage == "Hindi"
    Column(Modifier.fillMaxSize().background(schemePageBrush()).safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize()) {
            OnboardingBrand(hindi)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OnboardingHero(
                    if (hindi) "अपनी भाषा चुनें" else "Choose your language",
                    if (hindi) "Choose your language" else "अपनी भाषा चुनें"
                )
                Text(if (hindi) "आगे बढ़ने के लिए अपनी पसंद की भाषा चुनें।"
                    else "Select your preferred language to continue.",
                    color = CivicMuted, style = MaterialTheme.typography.bodyMedium)
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LanguageOption("English", "English", selectedLanguage == "English") { selectedLanguage = "English" }
                    LanguageOption("हिन्दी", "Hindi", selectedLanguage == "Hindi") { selectedLanguage = "Hindi" }
                }
            }
            Surface(color = HomeCream) {
                Box(Modifier.padding(16.dp)) {
                    OnboardingContinue(
                        if (hindi) "जारी रखें" else "Continue", { onContinue(selectedLanguage) },
                        Modifier.testTag("onboarding_language_continue")
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageOption(displayName: String, value: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) CivicMint else Color.White,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CivicGreen else CivicLine),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
                .testTag("onboarding_language_" + value).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(color = if (selected) CivicGreen else CivicPaper, shape = RoundedCornerShape(14.dp)) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Text(if (value == "Hindi") "अ" else "A",
                        color = if (selected) Color.White else CivicDeep,
                        style = MaterialTheme.typography.titleLarge)
                }
            }
            Text(displayName, modifier = Modifier.weight(1f), color = CivicDeep,
                style = MaterialTheme.typography.titleLarge)
            RadioButton(selected = selected, onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = CivicGreen, unselectedColor = CivicMuted))
        }
    }
}
