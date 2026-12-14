
package com.kiit.jansahayak.features.schemes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val WarmIvory = Color(0xFFF7EBDD)
private val ForestGreen = Color(0xFF174B37)
private val SageGreen = Color(0xFFE8F0D9)

private val categories = listOf(
    "All", "Agriculture", "Education", "Healthcare",
    "Housing", "Employment", "Women & Child",
    "Pension", "Business"
)

@Composable
fun SchemesScreen(
    onBack: () -> Unit,
    onSchemeClick: (String) -> Unit,
    viewModel: SchemesViewModel = viewModel()
) {
    val schemes by viewModel.schemes.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    val filteredSchemes = schemes.filter { scheme ->
        val text = "${scheme.name} ${scheme.description}"
        val matchesSearch = text.contains(searchQuery, ignoreCase = true)

        val matchesCategory = when (selectedCategory) {
            "All" -> true
            "Agriculture" -> text.contains(Regex("farm|crop|agriculture|kisan", RegexOption.IGNORE_CASE))
            "Education" -> text.contains(Regex("education|school|student|scholarship", RegexOption.IGNORE_CASE))
            "Healthcare" -> text.contains(Regex("health|medical|hospital|ayushman", RegexOption.IGNORE_CASE))
            "Housing" -> text.contains(Regex("house|housing|awas", RegexOption.IGNORE_CASE))
            "Employment" -> text.contains(Regex("skill|employment|job|training", RegexOption.IGNORE_CASE))
            "Women & Child" -> text.contains(Regex("women|woman|child|maternity", RegexOption.IGNORE_CASE))
            "Pension" -> text.contains(Regex("pension|senior citizen|old age", RegexOption.IGNORE_CASE))
            "Business" -> text.contains(Regex("business|entrepreneur|enterprise|loan", RegexOption.IGNORE_CASE))
            else -> true
        }

        matchesSearch && matchesCategory
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 20.dp,
                bottom = 100.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = SageGreen,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🌿 JanSahayak", color = ForestGreen, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Government Schemes",
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = ForestGreen
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Discover schemes and benefits made for you.",
                                color = ForestGreen,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search government schemes...") },
                    leadingIcon = { Text("⌕", fontSize = 24.sp, color = ForestGreen) },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ForestGreen,
                        unfocusedBorderColor = SageGreen,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Explore Categories",
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { category ->
                            val selected = selectedCategory == category

                            Surface(
                                shape = CircleShape,
                                color = if (selected) ForestGreen else SageGreen,
                                modifier = Modifier.clickable {
                                    selectedCategory = category
                                }
                            ) {
                                Text(
                                    category,
                                    modifier = Modifier.padding(
                                        horizontal = 17.dp,
                                        vertical = 10.dp
                                    ),
                                    color = if (selected) Color.White else ForestGreen,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Available Schemes",
                    color = ForestGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            if (filteredSchemes.isEmpty()) {
                item {
                    Text(
                        "No matching schemes found. Try another category or search.",
                        color = ForestGreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            } else {
                items(filteredSchemes, key = { it.id }) { scheme ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSchemeClick(scheme.id) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        ),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Text(
                                scheme.name,
                                color = ForestGreen,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                scheme.description,
                                color = Color.DarkGray,
                                fontSize = 14.sp
                            )

                            Text(
                                "View Details  →",
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }
            }
        }
    }
}
