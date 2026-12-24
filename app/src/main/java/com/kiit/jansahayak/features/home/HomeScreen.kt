
package com.kiit.jansahayak.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.core.navigation.Routes
import com.kiit.jansahayak.features.home.components.EligibilitySection
import com.kiit.jansahayak.features.home.components.HomeBottomNavigation
import com.kiit.jansahayak.features.home.components.HomeHeader
import com.kiit.jansahayak.features.home.components.SearchSection
import com.kiit.jansahayak.features.home.components.TrendingSection

private val WarmIvory = Color(0xFFF7EBDD)

@Composable
fun HomeScreen(
    selectedLanguage: String,
    homeViewModel: HomeViewModel = viewModel(),
    onNavigate: (String) -> Unit = {}
) {
    val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = WarmIvory,
        bottomBar = {
            HomeBottomNavigation(
                selectedLanguage = selectedLanguage,
                onNavigate = onNavigate
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 76.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            HomeHeader(
                selectedLanguage = selectedLanguage,
                onProfileClick = {
                    onNavigate("profile")
                }
            )

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                SearchSection(
                    query = uiState.searchQuery,
                    selectedLanguage = selectedLanguage,
                    onQueryChange = homeViewModel::onSearchQueryChanged
                )

                TrendingSection(
                    uiState = uiState,
                    selectedLanguage = selectedLanguage,
                    onSchemeClick = { schemeId ->
                        onNavigate(Routes.schemeDetail(schemeId))
                    },
                    onRetry = homeViewModel::retryCatalogue
                )

                EligibilitySection(
                    selectedLanguage = selectedLanguage,
                    onClick = {
                        onNavigate("eligibility")
                    }
                )
            }
        }
    }
}
