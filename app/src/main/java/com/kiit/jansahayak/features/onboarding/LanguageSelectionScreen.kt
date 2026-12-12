
package com.kiit.jansahayak.features.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ForestGreen = Color(0xFF174B37)
private val WarmIvory = Color(0xFFF7EBDD)
private val SageGreen = Color(0xFFE8F0D9)

@Composable
fun LanguageSelectionScreen(
    onContinue: (String) -> Unit
) {
    var selectedLanguage by remember {
        mutableStateOf("English")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .padding(24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.height(35.dp))

        Text(
            text = "JanSahayak",
            color = ForestGreen,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(55.dp))

        Text(
            text = "Choose Your Language",
            color = ForestGreen,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Select your preferred language to continue.",
            color = Color(0xFF59645D),
            fontSize = 15.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        val languages = listOf(
            "English" to "English",
            "हिन्दी" to "Hindi",
            "मैथिली" to "Maithili"
        )

        languages.forEach { (displayName, value) ->
            val isSelected = selectedLanguage == value

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) ForestGreen
                        else Color(0xFFD8D5C9),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .background(
                        if (isSelected) SageGreen
                        else Color.White,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable {
                        selectedLanguage = value
                    }
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayName,
                    modifier = Modifier.weight(1f),
                    color = ForestGreen,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold
                )

                if (isSelected) {
                    Text(
                        text = "✓",
                        color = ForestGreen,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = { onContinue(selectedLanguage) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ForestGreen
            )
        ) {
            Text(
                text = "Continue  →",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
