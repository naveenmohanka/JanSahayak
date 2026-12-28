
package com.kiit.jansahayak.core.navigation

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.kiit.jansahayak.ui.theme.CivicDeep
import com.kiit.jansahayak.ui.theme.CivicPaper
import com.kiit.jansahayak.ui.theme.HomeCream
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.repository.ProfilePreferences
import com.kiit.jansahayak.features.eligibility.EligibilityScreen
import com.kiit.jansahayak.features.eligibility.EligibilityViewModel
import com.kiit.jansahayak.features.eligibility.EligibilityResultsScreen
import com.kiit.jansahayak.features.eligibility.EligibilityResult
import com.kiit.jansahayak.features.eligibility.EligibilityResultUiState
import com.kiit.jansahayak.features.eligibility.EligibilityStatus
import com.kiit.jansahayak.features.home.HomeScreen
import com.kiit.jansahayak.features.mitra.MitraScreen
import com.kiit.jansahayak.features.profile.ProfileScreen
import com.kiit.jansahayak.features.profile.AboutScreen
import com.kiit.jansahayak.features.household.HouseholdProfileScreen
import com.kiit.jansahayak.features.saved.SavedSchemesScreen
import com.kiit.jansahayak.features.schemes.SchemeDetailScreen
import com.kiit.jansahayak.features.schemes.SchemesScreen
import com.kiit.jansahayak.features.onboarding.LanguageSelectionScreen
import com.kiit.jansahayak.features.onboarding.GuestOnboardingScreen
import com.kiit.jansahayak.ui.components.GlobalMitraButton
import com.kiit.jansahayak.ui.components.mitraButtonDiameter

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val mitraReservedSpace = mitraButtonDiameter() + 20.dp

    val profileRepository = remember {
        AppContainer.profilePreferencesRepository
    }

    val profile by profileRepository.profile.collectAsStateWithLifecycle(
        initialValue = ProfilePreferences()
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (currentRoute == Routes.MITRA) CivicDeep
                else if (currentRoute == null || currentRoute == Routes.HOME || currentRoute == Routes.SCHEMES ||
                currentRoute == Routes.SCHEME_DETAIL || currentRoute == Routes.OFFICIAL_SCHEME_PORTAL ||
                currentRoute == Routes.ELIGIBILITY ||
                currentRoute == Routes.ELIGIBILITY_RESULTS || currentRoute == Routes.SAVED ||
                currentRoute == Routes.PROFILE || currentRoute == Routes.ABOUT ||
                currentRoute == Routes.HOUSEHOLD_PROFILE ||
                currentRoute == Routes.LANGUAGE_SELECTION || currentRoute == Routes.GUEST_ONBOARDING)
                HomeCream else CivicPaper)
            // Immersive bars can disappear, but physical display cutouts still need safe space.
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        NavHost(
            navController = navController,
            // Preview mode: one native branded splash, then Home. Onboarding routes remain available.
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (currentRoute in Routes.mitraButtonRoutes &&
                        currentRoute != Routes.HOME && currentRoute != Routes.SCHEMES &&
                        currentRoute != Routes.SCHEME_DETAIL && currentRoute != Routes.OFFICIAL_SCHEME_PORTAL &&
                        currentRoute != Routes.ELIGIBILITY &&
                        currentRoute != Routes.ELIGIBILITY_RESULTS && currentRoute != Routes.SAVED &&
                        currentRoute != Routes.PROFILE
                    ) Modifier.padding(bottom = mitraReservedSpace)
                    else Modifier
                )
        ) {
            // A legacy restored splash route redirects without displaying a second logo.
            composable(Routes.SPLASH) {
                LaunchedEffect(Unit) {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                        launchSingleTop = true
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
                    onNavigate = navController::navigate,
                    onMitraClick = {
                        navController.navigate(Routes.MITRA) { launchSingleTop = true }
                    }
                )
            }

            eligibilityAndSchemeRoutes(navController, profile.language)

            composable(Routes.SAVED) {
                SavedSchemesScreen(
                    onBack = { navController.popBackStack() },
                    onSchemeClick = { navController.navigate(Routes.schemeDetail(it, "saved")) },
                    selectedLanguage = profile.language,
                    onBrowseSchemes = { navController.navigate(Routes.SCHEMES) { launchSingleTop = true } }
                )
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    onBack = { navController.popBackStack() },
                    onAboutClick = { navController.navigate(Routes.ABOUT) { launchSingleTop = true } },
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

            composable(Routes.ABOUT) {
                AboutScreen(
                    selectedLanguage = profile.language,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.HOUSEHOLD_PROFILE,
                arguments = listOf(
                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                    navArgument("location") { type = NavType.StringType; defaultValue = "" },
                    navArgument("members") { type = NavType.IntType; defaultValue = 0 }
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

        if (!keyboardVisible && currentRoute in Routes.mitraButtonRoutes &&
            currentRoute != Routes.MITRA && currentRoute != Routes.HOME
        ) {
            GlobalMitraButton(
                selectedLanguage = profile.language,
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
                        bottom = 12.dp
                    )
            )
        }
    }
}
