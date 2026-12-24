package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiit.jansahayak.data.model.Scheme

private val ForestGreen = Color(0xFF174B37)

internal fun LazyListScope.schemeResultItems(
    filteredSchemes: List<Scheme>,
    allSchemesEmpty: Boolean,
    isLoading: Boolean,
    isHindi: Boolean,
    onSchemeClick: (String) -> Unit,
    onClearFilters: () -> Unit
) {
            item {
                Text(
                    if (isHindi) "योजनाएँ (${filteredSchemes.size})" else "Available Schemes (${filteredSchemes.size})",
                    color = ForestGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            if (filteredSchemes.isEmpty() && !uiState.isLoading) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White
                    ) {
                        Column(
                            Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                if (allSchemesEmpty) "No schemes are currently available"
                                else "No matching schemes found",
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (allSchemesEmpty) {
                                    "Remote catalogue may be unavailable. Retry or check back later."
                                } else {
                                    "Try another category or search."
                                },
                                color = Color.Gray,
                                fontSize = 13.sp
                            )
                            if (schemes.isNotEmpty()) {
                                TextButton(onClick = {
                                    onClearFilters()
                                }) {
                                    Text("Clear Filters", color = ForestGreen)
                                }
                            }
                        }
                    }
                }
            } else if (filteredSchemes.isNotEmpty()) {
                items(filteredSchemes, key = { it.id }) { scheme ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSchemeClick(scheme.id)
                            },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        ),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(
                            Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Text(
                                scheme.name,
                                color = ForestGreen,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                scheme.category,
                                color = ForestGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                scheme.description,
                                color = Color.DarkGray,
                                fontSize = 14.sp
                            )
                            Text(
                                if (isHindi) "विवरण देखें →" else "View Details →",
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }
            }
}
