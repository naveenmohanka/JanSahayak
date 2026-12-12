package com.kiit.jansahayak.features.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiit.jansahayak.R

private val ForestGreen = Color(0xFF174B37)
private val WarmIvory = Color(0xFFF7EBDD)
private val Charcoal = Color(0xFF252B27)

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {


        Spacer(modifier = Modifier.width(10.dp))
        // App Logo and Name
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(

                modifier = Modifier
                    .size(42.dp)
                    .background(
                        ForestGreen, RoundedCornerShape(12.dp)
                    ), contentAlignment = Alignment.Center
            ) {
                Text("⌂", color = Color.White, fontSize = 30.sp)
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                "JanSahayak", color = ForestGreen, fontSize = 23.sp, fontWeight = FontWeight.Bold
            )
        }

        // Main Welcome Content
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {

            // Realistic Family Photograph
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .padding(10.dp)
            ) {
                Image(
                    painter = painterResource(
                        id = R.drawable.welcome_family
                    ),
                    contentDescription = "Indian family exploring government benefits",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            // Main Heading
            Text(
                text = "Government Benefits, Within Everyone's Reach.",
                color = Charcoal,
                fontSize = 29.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            // Supporting Text
            Text(
                text = "Helping families discover government schemes and access the benefits they deserve.",
                color = Color(0xFF59645D),
                fontSize = 16.sp,
                lineHeight = 24.sp,
                textAlign = TextAlign.Center
            )

            // Get Started Button
            Button(
                onClick = onGetStarted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForestGreen
                )
            ) {
                Text(
                    text = "Get Started   →",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }

        // Footer
        Text(
            text = "Empowering communities. Connecting families to opportunities.",
            color = Color(0xFF59645D),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )
    }
}
