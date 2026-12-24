package com.kiit.jansahayak.features.mitra

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ForestGreen = Color(0xFF174B2F)
private val SageGreen = Color(0xFFE8F0D9)
private val WarmIvory = Color(0xFFF7EBDD)

@Composable
internal fun MitraHeader(
    language: String,
    onLanguageChange: (String) -> Unit,
    onBack: () -> Unit
) {
            // Header
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 14.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(42.dp)
                        .background(Color.White, CircleShape)
                ) {
                    Text("←", color = ForestGreen, fontSize = 23.sp)
                }

                Spacer(Modifier.width(12.dp))

                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Mitra",
                            color = ForestGreen,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(
                            "JanSahayak",
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SageGreen)
                                .padding(horizontal = 7.dp, vertical = 6.dp),
                            color = ForestGreen,
                            fontSize = 11.sp
                        )
                    }

                    Text(
                        if (language == "Hindi") "आपका योजना सहायक" else "Your scheme assistant",
                        color = ForestGreen,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(
                            1.dp,
                            Color(0xFFD8D2C9),
                            CircleShape
                        )
                        .padding(3.dp)
                ) {
                    listOf("English", "हिन्दी").forEachIndexed { index, label ->
                        val isSelected =
                            if (index == 0) language == "English"
                            else language == "Hindi"

                        Text(
                            label,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) ForestGreen
                                    else Color.Transparent
                                )
                                .clickable {
                                    onLanguageChange(if (index == 0) "English" else "Hindi")
                                }
                                .padding(
                                    horizontal = 11.dp,
                                    vertical = 7.dp
                                ),
                            color = if (isSelected) Color.White else ForestGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            HorizontalDivider(color = SageGreen)

            Text(
                if (language == "Hindi") {
                    "Google Gemini से AI जवाब मिलते हैं। बोलकर लिखे पाठ को भेजने से पहले जाँचें। आधार, बैंक विवरण, पासवर्ड या OTP न डालें।"
                } else {
                    "AI replies use Google Gemini. Review voice text before sending; do not share Aadhaar, bank details, passwords or OTPs."
                },
                modifier = Modifier.padding(
                    start = 20.dp,
                    top = 9.dp,
                    bottom = 5.dp
                ),
                color = ForestGreen,
                fontSize = 13.sp
            )


}
