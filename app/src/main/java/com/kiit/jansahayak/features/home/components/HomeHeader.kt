
package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ForestGreen = Color(0xFF174B37)
private val SageGreen = Color(0xFFE8F0D9)

@Composable
fun HomeHeader(
    selectedLanguage: String,
    onProfileClick: () -> Unit
) {
    val isHindi = selectedLanguage.equals("Hindi", ignoreCase = true)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ForestGreen)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                "JanSahayak",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (isHindi)
                    "सरकारी योजनाएं, अब आसान।"
                else
                    "Government schemes, made simpler.",
                color = SageGreen,
                fontSize = 11.sp
            )
        }

        TextButton(
            onClick = onProfileClick,
            contentPadding = PaddingValues(
                horizontal = 12.dp,
                vertical = 4.dp
            )
        ) {
            Text(
                text = if (isHindi) "प्रोफ़ाइल" else "Profile",
                color = Color.White,
                fontSize = 13.sp
            )
        }
    }
}
