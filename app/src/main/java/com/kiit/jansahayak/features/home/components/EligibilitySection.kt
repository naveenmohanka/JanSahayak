package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
fun EligibilitySection(selectedLanguage: String, onClick: () -> Unit) {
    val hindi = selectedLanguage.equals("Hindi", true)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(CivicDeep, CivicGreen)))
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (hindi) "कौन सी योजना आपके लिए है?" else "Find benefits\nthat fit your life.",
            style = MaterialTheme.typography.headlineMedium, color = Color.White
        )
        Text(
            if (hindi) "कुछ आसान सवालों के जवाब दें और अपनी पात्रता जाँचें।"
            else "Answer a few questions to check which schemes may suit you.",
            style = MaterialTheme.typography.bodyMedium, color = CivicMint
        )
        Button(
            onClick = onClick, shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep),
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(if (hindi) "पात्रता जाँचें" else "Check eligibility")
            Spacer(Modifier.width(12.dp))
            CivicIcon("arrow", CivicDeep, Modifier.size(18.dp))
        }
    }
}
