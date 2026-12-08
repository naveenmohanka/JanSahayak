
package com.kiit.jansahayak.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kiit.jansahayak.features.dashboard.DashboardScreen
import com.kiit.jansahayak.features.household.HouseholdProfileScreen

@Composable
fun AppNavigation() {

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD
    ) {

        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onHouseholdClick = { name, location, members ->
                    navController.navigate(
                        Routes.householdProfile(
                            name,
                            location,
                            members
                        )
                    )
                }
            )
        }

        composable(
            route = Routes.HOUSEHOLD_PROFILE,
            arguments = listOf(
                navArgument("name") {
                    type = NavType.StringType
                },
                navArgument("location") {
                    type = NavType.StringType
                },
                navArgument("members") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->

            val name = backStackEntry.arguments
                ?.getString("name") ?: ""

            val location = backStackEntry.arguments
                ?.getString("location") ?: ""

            val members = backStackEntry.arguments
                ?.getInt("members") ?: 0

            HouseholdProfileScreen(
                name = name,
                location = location,
                members = members,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}
