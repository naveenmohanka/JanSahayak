
package com.kiit.jansahayak.core.navigation

import androidx.compose.runtime.*
import com.google.firebase.auth.FirebaseAuth
import com.kiit.jansahayak.BuildConfig
import com.kiit.jansahayak.features.auth.DemoOtpClient
import com.kiit.jansahayak.features.auth.PhoneAuthScreen
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    val context = LocalContext.current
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

                        val destination = resolveStartRoute(
                            authenticationRequired = BuildConfig.AUTH_REQUIRED,
                            guestOnboardingCompleted = savedProfile.onboardingCompleted
                        ) {
                            FirebaseAuth.getInstance().currentUser != null ||
                                DemoOtpClient.hasValidSession(context)
                        }

                        navController.navigate(destination) {
                            popUpTo(Routes.SPLASH) {
                                inclusive = true
                            }
                        }
                    }
                }
            }

            composable(Routes.PHONE_AUTH) {
                // Preserve the OTP route for later; also bypass it if a prior
                // version's saved navigation state restores the login screen.
                if (BuildConfig.AUTH_REQUIRED) {
                    PhoneAuthScreen(onVerified = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.PHONE_AUTH) { inclusive = true }
                        }
                    })
                } else {
                    LaunchedEffect(Unit) {
                        val savedProfile = profileRepository.profile.first()
                        navController.navigate(guestStartRoute(savedProfile.onboardingCompleted)) {
                            popUpTo(Routes.PHONE_AUTH) { inclusive = true }
                            launchSingleTop = true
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

            eligibilityAndSchemeRoutes(navController, profile.language)

            composable(Routes.SAVED) {
                SavedSchemesScreen(
                    onBack = { navController.popBackStack() },
                    onSchemeClick = { navController.navigate(Routes.schemeDetail(it, "saved")) },
                    selectedLanguage = profile.language
                )
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    guestMode = !BuildConfig.AUTH_REQUIRED,
                    onLogout = {
                        if (BuildConfig.AUTH_REQUIRED) scope.launch {
                            withContext(Dispatchers.IO) {
                                AppContainer.database.clearAllTables()
                                profileRepository.clearLocalUserData()
                            }
                            FirebaseAuth.getInstance().signOut()
                            DemoOtpClient.clear(context)
                            navController.navigate(Routes.PHONE_AUTH) {
                                popUpTo(Routes.HOME) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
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
