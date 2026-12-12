
package com.kiit.jansahayak.core.navigation

import androidx.compose.runtime.*
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument

import com.kiit.jansahayak.features.splash.SplashScreen
import com.kiit.jansahayak.features.welcome.WelcomeScreen
import com.kiit.jansahayak.features.onboarding.LanguageSelectionScreen
import com.kiit.jansahayak.features.onboarding.PhoneVerificationScreen
import com.kiit.jansahayak.features.onboarding.UserInformationScreen
import com.kiit.jansahayak.features.dashboard.DashboardScreen
import com.kiit.jansahayak.features.household.HouseholdProfileScreen
import com.kiit.jansahayak.features.family.AddFamilyMemberScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    var selectedLanguage by remember {
        mutableStateOf("English")
    }

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(
                onSplashFinished = {
                    navController.navigate(Routes.WELCOME) {
                        popUpTo(Routes.SPLASH) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(Routes.WELCOME) {
            WelcomeScreen(
                onGetStarted = {
                    navController.navigate(Routes.LANGUAGE_SELECTION)
                }
            )
        }

        composable(Routes.LANGUAGE_SELECTION) {
            LanguageSelectionScreen(
                onContinue = { language ->
                    selectedLanguage = language
                    navController.navigate(Routes.PHONE_VERIFICATION)
                }
            )
        }

        composable(Routes.PHONE_VERIFICATION) {
            PhoneVerificationScreen(
                selectedLanguage = selectedLanguage,
                onContinue = { phoneNumber ->
                    navController.navigate(Routes.USER_INFORMATION)
                }
            )
        }

        composable(Routes.USER_INFORMATION) {
            UserInformationScreen(
                onContinue = {
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.WELCOME) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onHouseholdClick = { name, location, members ->
                    navController.navigate(
                        Routes.householdProfile(name, location, members)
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
                name = entry.arguments?.getString("name") ?: "",
                location = entry.arguments?.getString("location") ?: "",
                members = entry.arguments?.getInt("members") ?: 0,
                onBackClick = {
                    navController.popBackStack()
                },
                onAddMemberClick = {
                    navController.navigate(Routes.ADD_FAMILY_MEMBER)
                }
            )
        }

        composable(Routes.ADD_FAMILY_MEMBER) {
            AddFamilyMemberScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onSaveClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}
