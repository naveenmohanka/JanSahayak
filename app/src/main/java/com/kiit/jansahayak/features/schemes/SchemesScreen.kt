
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.data.repository.CatalogueSource

private val WarmIvory = Color(0xFFF7EBDD)
private val ForestGreen = Color(0xFF174B37)
private val SageGreen = Color(0xFFE8F0D9)

@Composable
fun SchemesScreen(
    onBack: () -> Unit,
    onSchemeClick: (String) -> Unit,
    viewModel: SchemesViewModel = viewModel(),
    selectedLanguage: String = "English"
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val schemes = uiState.schemes
    val isHindi = selectedLanguage.equals("Hindi", true)

    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    val categories = remember(schemes) {
        listOf("All") + schemes
            .flatMap { it.category.split(",") }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    val filteredSchemes = schemes.filter { scheme ->
        val matchesSearch =
            "${scheme.name} ${scheme.description}"
                .contains(searchQuery.trim(), ignoreCase = true)

        val matchesCategory = selectedCategory == "All" ||
                scheme.category.split(",").any {
                    it.trim().equals(selectedCategory, ignoreCase = true)
                }

        matchesSearch && matchesCategory
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(WarmIvory)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 20.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                TextButton(onClick = onBack) {
                    Text(if (isHindi) "← वापस" else "← Back", color = ForestGreen)
                }

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = SageGreen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "🌿 JanSahayak",
                            color = ForestGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (isHindi) "सरकारी योजनाएँ" else "Government Schemes",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = ForestGreen
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (isHindi) "योजनाओं की जानकारी देखें; पात्रता की अलग से जाँच करें।" else "Browse active schemes. Check eligibility separately.",
                            color = ForestGreen,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(if (isHindi) "सरकारी योजनाएँ खोजें..." else "Search government schemes...")
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            TextButton(
                                onClick = { searchQuery = "" }
                            ) {
                                Text(if (isHindi) "हटाएँ" else "Clear", color = ForestGreen)
                            }
                        }
                    },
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

            if (uiState.isLoading) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = ForestGreen
                    )
                }
            }

            uiState.errorMessage?.let { errorMessage ->
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(if (isHindi) "योजना सूची उपलब्ध नहीं है।" else errorMessage, color = Color.DarkGray)
                            TextButton(
                                onClick = viewModel::retryCatalogue,
                                enabled = !uiState.isLoading
                            ) {
                                Text(
                                    if (isHindi) "दोबारा प्रयास करें" else if (uiState.isLoading) "Retrying..." else "Retry",
                                    color = ForestGreen
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.source == CatalogueSource.CACHED) {
                item {
                    Text(if (isHindi) "सहेजी गई सूची; रिफ्रेश करें।" else "Saved catalogue — refresh for current information.")
                    TextButton(onClick = viewModel::retryCatalogue, enabled = !uiState.isLoading) { Text(if (isHindi) "रिफ्रेश" else "Refresh") }
                }
            }
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        if (isHindi) "श्रेणियाँ" else "Explore Categories",
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(
                            rememberScrollState()
                        ),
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
                                    color = if (selected) Color.White
                                    else ForestGreen,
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
                                if (schemes.isEmpty()) "No schemes are currently available"
                                else "No matching schemes found",
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (schemes.isEmpty()) {
                                    "Remote catalogue may be unavailable. Retry or check back later."
                                } else {
                                    "Try another category or search."
                                },
                                color = Color.Gray,
                                fontSize = 13.sp
                            )
                            if (schemes.isNotEmpty()) {
                                TextButton(onClick = {
                                    selectedCategory = "All"
                                    searchQuery = ""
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
    }
}
