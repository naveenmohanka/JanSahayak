
package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiit.jansahayak.features.home.HomeUiState
import com.kiit.jansahayak.data.repository.CatalogueSource

private val ForestGreen = Color(0xFF174B37)

@Composable
fun TrendingSection(
    uiState: HomeUiState,
    selectedLanguage: String,
    onSchemeClick: (String) -> Unit,
    onRetry: () -> Unit
) {
    val isHindi = selectedLanguage.equals("Hindi", ignoreCase = true)

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = if (isHindi) "सरकारी योजनाएँ" else "Browse Schemes",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = ForestGreen
        )

        Text(
            text = if (uiState.source == CatalogueSource.CACHED) {
                if (isHindi) "सहेजी गई योजना सूची। नवीनतम जानकारी के लिए रिफ्रेश करें।" else "Saved catalogue. Refresh for the latest information."
            } else {
                if (isHindi) "योजनाओं की जानकारी देखें; पात्रता की अलग से जाँच करें।" else "Explore scheme information; check your eligibility separately."
            },
            fontSize = 11.sp,
            color = Color.DarkGray
        )

        if (uiState.source == CatalogueSource.CACHED && !uiState.isLoading) {
            TextButton(onClick = onRetry) { Text(if (isHindi) "रिफ्रेश करें" else "Refresh") }
        }
        when {
            uiState.isLoading -> {
                CircularProgressIndicator(color = ForestGreen)
            }

            uiState.error != null -> {
                Text(if (isHindi) "योजना सूची उपलब्ध नहीं है।" else uiState.error, color = Color.DarkGray)
                TextButton(onClick = onRetry) { Text(if (isHindi) "दोबारा प्रयास करें" else "Retry") }
            }

            uiState.schemes.isEmpty() -> {
                Text(
                    text = if (isHindi)
                        "कोई योजना नहीं मिली। कुछ और खोजें।"
                    else
                        "No schemes found. Try another search.",
                    color = Color.Gray
                )
            }

            else -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.schemes, key = { it.id }) { scheme ->

                        Card(
                            modifier = Modifier.width(236.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    scheme.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ForestGreen,
                                    maxLines = 1
                                )

                                Text(
                                    scheme.description,
                                    fontSize = 12.sp,
                                    color = Color.DarkGray,
                                    maxLines = 2
                                )

                                TextButton(
                                    onClick = {
                                        onSchemeClick(scheme.id)
                                    },
                                    contentPadding = PaddingValues(
                                        horizontal = 8.dp,
                                        vertical = 2.dp
                                    )
                                ) {
                                    Text(
                                        text = if (isHindi)
                                            "देखें / पूरी जानकारी"
                                        else
                                            "Explore / View Details",
                                        color = ForestGreen,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
