
package com.kiit.jansahayak.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument

import com.kiit.jansahayak.features.eligibility.EligibilityScreen
import com.kiit.jansahayak.features.home.HomeScreen
import com.kiit.jansahayak.features.mitra.MitraScreen
import com.kiit.jansahayak.features.profile.ProfileScreen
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
                    ) {
                        Modifier.padding(bottom = 72.dp)
                    } else {
                        Modifier
                    }
                )
        ) {

            // 1. Splash Screen
            composable(Routes.SPLASH) {
                SplashScreen {
                    navController.navigate(Routes.LANGUAGE_SELECTION) {
                        popUpTo(Routes.SPLASH) {
                            inclusive = true
                        }
                    }
                }
            }

            // 2. Language Selection
            composable(Routes.LANGUAGE_SELECTION) {
                LanguageSelectionScreen { language ->
                    selectedLanguage = language
                    navController.navigate(Routes.PHONE_VERIFICATION)
                }
            }

            // 3. Phone Verification
            composable(Routes.PHONE_VERIFICATION) {
                PhoneVerificationScreen(
                    selectedLanguage = selectedLanguage,
                    onBack = {
                        navController.popBackStack()
                    },
                    onContinue = { phoneNumber ->
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.LANGUAGE_SELECTION) {
                                inclusive = true
                            }
                        }
                    }
                )
            }

            // 4. Home Screen
            composable(Routes.HOME) {
                HomeScreen(
                    selectedLanguage = selectedLanguage,
                    onNavigate = navController::navigate
                )
            }

            // 5. Eligibility
            composable(Routes.ELIGIBILITY) {
                EligibilityScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            // 6. Mitra
            composable(Routes.MITRA) {
                MitraScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            // 7. Schemes
            composable(Routes.SCHEMES) {
                SchemesScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onSchemeClick = { schemeId ->
                        navController.navigate("scheme_detail/$schemeId")
                    }
                )
            }

            // 8. Scheme Detail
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
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            // 9. Saved Schemes
            composable(Routes.SAVED) {
                SavedSchemesScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            // 10. Profile
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }
        }

        // Global Mitra Button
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

