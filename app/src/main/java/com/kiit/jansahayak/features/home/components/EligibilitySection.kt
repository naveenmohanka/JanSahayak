package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.R
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
fun EligibilitySection(selectedLanguage: String, onClick: () -> Unit) {
    val hindi = selectedLanguage.equals("Hindi", true)
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 230.dp).clip(shape)
            .background(CivicDeep)
            .border(1.5.dp, Color.White.copy(alpha = .9f), shape)
    ) {
        Image(
            painter = painterResource(R.drawable.home_village_hero),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center
        )
        // Maintain readable contrast even when large text wraps into the illustrated area.
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            0f to CivicDeep.copy(alpha = .94f),
            .48f to CivicDeep.copy(alpha = .90f),
            .76f to CivicDeep.copy(alpha = .70f),
            1f to CivicDeep.copy(alpha = .14f)
        )))
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Text(
                buildAnnotatedString {
                    if (hindi) {
                        append("कौन सी योजना ")
                        withStyle(SpanStyle(color = CivicGold)) { append("आपके लिए") }
                        append(" है?")
                    } else {
                        append("Find benefits\nthat fit ")
                        withStyle(SpanStyle(color = CivicGold)) { append("your life.") }
                    }
                },
                modifier = Modifier.fillMaxWidth(.90f),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Text(
                if (hindi) "कुछ आसान सवालों के जवाब दें और अपनी पात्रता जाँचें।"
                else "Answer a few questions to check which schemes may suit you.",
                modifier = Modifier.fillMaxWidth(.82f),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
            Button(
                onClick = onClick, shape = RoundedCornerShape(32.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep),
                modifier = Modifier.heightIn(min = 50.dp)
            ) {
                Text(if (hindi) "पात्रता जाँचें" else "Check eligibility")
                Spacer(Modifier.width(12.dp))
                CivicIcon("arrow", CivicDeep, Modifier.size(21.dp))
            }
        }
    }
}
