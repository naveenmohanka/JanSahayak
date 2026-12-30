
package com.kiit.jansahayak.features.home

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import com.kiit.jansahayak.ui.theme.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiit.jansahayak.core.navigation.Routes
import com.kiit.jansahayak.features.home.components.EligibilitySection
import com.kiit.jansahayak.features.home.components.HomeActionDock
import com.kiit.jansahayak.features.home.components.HomeHeader
import com.kiit.jansahayak.features.home.components.SearchSection
import com.kiit.jansahayak.features.home.components.TrendingSection


@Composable
fun HomeScreen(
    selectedLanguage: String,
    homeViewModel: HomeViewModel = viewModel(),
    onNavigate: (String) -> Unit = {},
    onMitraClick: () -> Unit = { onNavigate(Routes.MITRA) }
) {
    val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = HomeCream,
        bottomBar = {
            HomeActionDock(
                selectedLanguage = selectedLanguage,
                onNavigate = onNavigate,
                onMitraClick = onMitraClick
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(
                    0f to HomeCream,
                    0.25f to CivicMint,
                    0.60f to CivicPaper,
                    1f to HomeGarden
                ))
                .padding(top = padding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.calculateBottomPadding() + 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            HomeHeader(
                selectedLanguage = selectedLanguage,
                onProfileClick = {
                    onNavigate("profile")
                }
            )

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                SearchSection(
                    query = uiState.searchQuery,
                    selectedLanguage = selectedLanguage,
                    onQueryChange = homeViewModel::onSearchQueryChanged
                )

                if (uiState.searchQuery.isBlank()) {
                    EligibilitySection(selectedLanguage = selectedLanguage, onClick = { onNavigate("eligibility") })
                }

                TrendingSection(
                    uiState = uiState,
                    selectedLanguage = selectedLanguage,
                    onSchemeClick = { schemeId ->
                        onNavigate(Routes.schemeDetail(schemeId))
                    },
                    onRetry = homeViewModel::retryCatalogue,
                    onBrowseAll = { onNavigate("schemes") }
                )

            }
        }
    }
}
