
package com.kiit.jansahayak.core.navigation

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.kiit.jansahayak.features.eligibility.EligibilityScreen
import com.kiit.jansahayak.features.eligibility.EligibilityViewModel
import com.kiit.jansahayak.features.eligibility.EligibilityResultsScreen
import com.kiit.jansahayak.features.eligibility.EligibilityResult
import com.kiit.jansahayak.features.eligibility.EligibilityResultUiState
import com.kiit.jansahayak.features.eligibility.EligibilityStatus

import com.kiit.jansahayak.features.home.HomeScreen
import com.kiit.jansahayak.features.mitra.MitraScreen
import com.kiit.jansahayak.features.profile.ProfileScreen
import com.kiit.jansahayak.features.household.HouseholdProfileScreen
import com.kiit.jansahayak.features.saved.SavedSchemesScreen
import com.kiit.jansahayak.features.schemes.SchemeDetailScreen
import com.kiit.jansahayak.features.schemes.SchemesScreen
import com.kiit.jansahayak.features.splash.SplashScreen
import com.kiit.jansahayak.features.onboarding.LanguageSelectionScreen
import com.kiit.jansahayak.features.onboarding.PhoneVerificationScreen
import com.kiit.jansahayak.ui.components.GlobalMitraButton

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    var selectedLanguage by remember {
        mutableStateOf("English")
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (currentRoute in Routes.mitraButtonRoutes &&
                        currentRoute != Routes.HOME
                    ) Modifier.padding(bottom = 72.dp)
                    else Modifier
                )
        ) {
            composable(Routes.SPLASH) {
                SplashScreen {
                    navController.navigate(Routes.LANGUAGE_SELECTION) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            }

            composable(Routes.LANGUAGE_SELECTION) {
                LanguageSelectionScreen { language ->
                    selectedLanguage = language
                    navController.navigate(Routes.PHONE_VERIFICATION)
                }
            }

            composable(Routes.PHONE_VERIFICATION) {
                PhoneVerificationScreen(
                    selectedLanguage = selectedLanguage,
                    onBack = { navController.popBackStack() },
                    onContinue = { _ ->
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.LANGUAGE_SELECTION) {
                                inclusive = true
                            }
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    selectedLanguage = selectedLanguage,
                    onNavigate = navController::navigate
                )
            }

            composable(Routes.ELIGIBILITY) {
                val eligibilityViewModel: EligibilityViewModel = viewModel()

                EligibilityScreen(
                    onBack = { navController.popBackStack() },
                    onContinue = {
                        navController.navigate(Routes.ELIGIBILITY_RESULTS)
                    },
                    viewModel = eligibilityViewModel
                )
            }

            composable(Routes.ELIGIBILITY_RESULTS) {
                val eligibilityEntry = remember(navController) {
                    navController.getBackStackEntry(Routes.ELIGIBILITY)
                }

                val eligibilityViewModel: EligibilityViewModel =
                    viewModel(eligibilityEntry)

                val eligibilityState by
                eligibilityViewModel.uiState.collectAsStateWithLifecycle()

                val results = remember(eligibilityState.schemes) {
                    eligibilityState.schemes.map { scheme ->
                        EligibilityResult(
                            id = scheme.id,
                            schemeName = scheme.name,
                            category = scheme.category,
                            status = when (
                                scheme.eligibilityStatus.uppercase()
                            ) {
                                "MET" -> EligibilityStatus.ELIGIBLE
                                "NOT_MET" -> EligibilityStatus.NOT_ELIGIBLE
                                else -> EligibilityStatus.UNKNOWN
                            },
                            benefits = scheme.benefits,
                            conditions = scheme.eligibility,
                            documents = scheme.requiredDocuments,
                            officialUrl = scheme.officialUrl
                        )
                    }
                }

                val resultState = EligibilityResultUiState(
                    results = results,
                    isLoading = eligibilityState.isLoading,
                    errorMessage = eligibilityState.error,
                    isSampleData = false
                )

                EligibilityResultsScreen(
                    uiState = resultState,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.MITRA) {
                MitraScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SCHEMES) {
                SchemesScreen(
                    onBack = { navController.popBackStack() },
                    onSchemeClick = { schemeId ->
                        navController.navigate("scheme_detail/$schemeId")
                    }
                )
            }

            composable(
                route = Routes.SCHEME_DETAIL,
                arguments = listOf(
                    navArgument("schemeId") {
                        type = NavType.StringType
                    }
                )
            ) { entry ->
                SchemeDetailScreen(
                    schemeId = entry.arguments
                        ?.getString("schemeId").orEmpty(),
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SAVED) {
                SavedSchemesScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    onBack = { navController.popBackStack() },
                    onHouseholdClick = {
                        navController.navigate(
                            Routes.householdProfile(
                                name = "",
                                location = "",
                                members = 0
                            )
                        )
                    }
                )
            }

            composable(
                route = Routes.HOUSEHOLD_PROFILE,
                arguments = listOf(
                    navArgument("name") { type = NavType.StringType },
                    navArgument("location") { type = NavType.StringType },
                    navArgument("members") { type = NavType.IntType }
                )
            ) { entry ->
                HouseholdProfileScreen(
                    name = entry.arguments?.getString("name").orEmpty(),
                    location = entry.arguments?.getString("location").orEmpty(),
                    members = entry.arguments?.getInt("members") ?: 0,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }

        if (currentRoute in Routes.mitraButtonRoutes &&
            currentRoute != Routes.MITRA
        ) {
            GlobalMitraButton(
                onClick = {
                    navController.navigate(Routes.MITRA) {
                        launchSingleTop = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(
                        end = 16.dp,
                        bottom = if (currentRoute == Routes.HOME) 88.dp else 12.dp
                    )
            )
        }
    }
}
