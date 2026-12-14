
package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ForestGreen = Color(0xFF174B37)
private val WarmIvory = Color(0xFFF7EBDD)
private val SageGreen = Color(0xFFE8F0D9)

@Composable
fun EligibilitySection(
    selectedLanguage: String,
    onClick: () -> Unit
) {
    val isHindi = selectedLanguage.equals("Hindi", ignoreCase = true)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = ForestGreen
        )
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = if (isHindi)
                    "आपके लाभ यहीं से शुरू होते हैं"
                else
                    "YOUR BENEFITS START HERE",
                color = SageGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (isHindi)
                    "अपनी पात्रता जांचें"
                else
                    "Check Your Eligibility",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (isHindi)
                    "अपने लिए योजनाएं जानने के लिए कुछ आसान सवालों के जवाब दें।"
                else
                    "Answer a few simple questions to discover schemes for you.",
                color = Color.White,
                fontSize = 13.sp
            )

            Button(
                onClick = onClick,
                contentPadding = PaddingValues(
                    horizontal = 16.dp,
                    vertical = 8.dp
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WarmIvory,
                    contentColor = ForestGreen
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isHindi)
                        "मेरी पात्रता जांचें"
                    else
                        "Check My Eligibility",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
