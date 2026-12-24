
package com.kiit.jansahayak.core.navigation

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.repository.ProfilePreferences
import com.kiit.jansahayak.features.eligibility.EligibilityScreen
import com.kiit.jansahayak.features.eligibility.EligibilityViewModel
import com.kiit.jansahayak.features.eligibility.EligibilityResultsScreen
import com.kiit.jansahayak.features.eligibility.EligibilityResult
import com.kiit.jansahayak.features.eligibility.EligibilityResultUiState
import com.kiit.jansahayak.features.eligibility.EligibilityStatus
import com.kiit.jansahayak.features.dashboard.DashboardScreen
import com.kiit.jansahayak.features.home.HomeScreen
import com.kiit.jansahayak.features.mitra.MitraScreen
import com.kiit.jansahayak.features.profile.ProfileScreen
import com.kiit.jansahayak.features.household.HouseholdProfileScreen
import com.kiit.jansahayak.features.saved.SavedSchemesScreen
import com.kiit.jansahayak.features.schemes.SchemeDetailScreen
import com.kiit.jansahayak.features.schemes.SchemesScreen
import com.kiit.jansahayak.features.splash.SplashScreen
import com.kiit.jansahayak.features.onboarding.LanguageSelectionScreen
import com.kiit.jansahayak.features.onboarding.GuestOnboardingScreen
import com.kiit.jansahayak.ui.components.GlobalMitraButton

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    val profileRepository = remember {
        AppContainer.profilePreferencesRepository
    }

    val profile by profileRepository.profile.collectAsStateWithLifecycle(
        initialValue = ProfilePreferences()
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7EBDD))
    ) {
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
                    scope.launch {
                        val savedProfile = profileRepository.profile.first()

                        val destination =
                            if (savedProfile.onboardingCompleted) {
                                Routes.HOME
                            } else {
                                Routes.LANGUAGE_SELECTION
                            }

                        navController.navigate(destination) {
                            popUpTo(Routes.SPLASH) {
                                inclusive = true
                            }
                        }
                    }
                }
            }

            composable(Routes.LANGUAGE_SELECTION) {
                LanguageSelectionScreen { language ->
                    scope.launch {
                        profileRepository.saveLanguage(language)
                        navController.navigate(Routes.GUEST_ONBOARDING)
                    }
                }
            }

            composable(Routes.GUEST_ONBOARDING) {
                GuestOnboardingScreen(
                    selectedLanguage = profile.language,
                    onBack = { navController.popBackStack() },
                    onContinue = {
                        profileRepository.completeGuestOnboarding()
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
                    selectedLanguage = profile.language,
                    onNavigate = navController::navigate
                )
            }

            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    selectedLanguage = profile.language,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            launchSingleTop = true
                        }
                    },
                    onManageHousehold = {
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

            composable(Routes.ELIGIBILITY) {
                val eligibilityViewModel: EligibilityViewModel = viewModel()

                EligibilityScreen(
                    onBack = { navController.popBackStack() },
                    onContinue = {
                        navController.navigate(Routes.ELIGIBILITY_RESULTS)
                    },
                    viewModel = eligibilityViewModel,
                    selectedLanguage = profile.language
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
                            officialUrl = scheme.officialUrl,
                            scheme = scheme
                        )
                    }
                }

                val resultState = EligibilityResultUiState(
                    results = results,
                    isLoading = eligibilityState.isLoading,
                    errorMessage = eligibilityState.error,
                    isSampleData = false,
                    excludedSchemes = eligibilityState.excludedSchemes
                )

                EligibilityResultsScreen(
                    uiState = resultState,
                    onBack = { navController.popBackStack() },
                    onSchemeClick = { id -> navController.navigate(Routes.schemeDetail(id, "assessment")) },
                    selectedLanguage = profile.language
                )
            }

            composable(Routes.MITRA) {
                MitraScreen(
                    onBack = { navController.popBackStack() },
                    selectedLanguage = profile.language
                )
            }

            composable(Routes.SCHEMES) {
                SchemesScreen(
                    onBack = { navController.popBackStack() },
                    onSchemeClick = { schemeId ->
                        navController.navigate(Routes.schemeDetail(schemeId))
                    },
                    selectedLanguage = profile.language
                )
            }

            composable(
                route = Routes.SCHEME_DETAIL,
                arguments = listOf(
                    navArgument("schemeId") {
                        type = NavType.StringType
                    },
                    navArgument("origin") {
                        type = NavType.StringType
                        defaultValue = "catalogue"
                    }
                )
            ) { entry ->
                SchemeDetailScreen(
                    schemeId = entry.arguments
                        ?.getString("schemeId").orEmpty(),
                    origin = entry.arguments?.getString("origin") ?: "catalogue",
                    onBack = { navController.popBackStack() },
                    onCheckEligibility = { navController.navigate(Routes.ELIGIBILITY) },
                    selectedLanguage = profile.language
                )
            }

            composable(Routes.SAVED) {
                SavedSchemesScreen(
                    onBack = { navController.popBackStack() },
                    onSchemeClick = { navController.navigate(Routes.schemeDetail(it, "saved")) },
                    selectedLanguage = profile.language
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
                    onBackClick = { navController.popBackStack() },
                    selectedLanguage = profile.language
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
