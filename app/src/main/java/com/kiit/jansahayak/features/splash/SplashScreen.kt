
package com.kiit.jansahayak.features.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val ForestGreen = Color(0xFF174B37)
private val SageGreen = Color(0xFFE8F0D9)
private val Terracotta = Color(0xFFE78B62)

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(2000)
        onSplashFinished()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestGreen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(82.dp)
                .background(
                    SageGreen,
                    RoundedCornerShape(24.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "⌂",
                fontSize = 52.sp,
                color = ForestGreen
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "JanSahayak",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Empowering communities.\nConnecting families to opportunities.",
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = SageGreen,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(42.dp))

        Box(
            modifier = Modifier
                .width(38.dp)
                .height(4.dp)
                .background(
                    Terracotta,
                    RoundedCornerShape(50)
                )
        )
    }
}
