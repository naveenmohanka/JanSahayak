package com.kiit.jansahayak.core.navigation

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.kiit.jansahayak.features.eligibility.*
import com.kiit.jansahayak.features.schemes.SchemesScreen
import com.kiit.jansahayak.features.schemes.SchemeDetailScreen
import com.kiit.jansahayak.features.schemes.OfficialSchemePortalScreen
import com.kiit.jansahayak.features.mitra.MitraScreen
import com.kiit.jansahayak.features.prescreen.BiharPrescreenScreen

internal fun NavGraphBuilder.eligibilityAndSchemeRoutes(
    navController: NavHostController,
    selectedLanguage: String
) {
            composable(Routes.ELIGIBILITY) {
                val eligibilityViewModel: EligibilityViewModel = viewModel()

                EligibilityScreen(
                    onBack = { navController.popBackStack() },
                    onContinue = {
                        navController.navigate(Routes.ELIGIBILITY_RESULTS)
                    },
                    viewModel = eligibilityViewModel,
                    onPrescreen = { navController.navigate(Routes.BIHAR_PRESCREEN) { launchSingleTop = true } },
                    selectedLanguage = selectedLanguage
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
                    selectedLanguage = selectedLanguage
                )
            }

            composable(Routes.BIHAR_PRESCREEN) {
                BiharPrescreenScreen(selectedLanguage, onBack = { navController.popBackStack() })
            }

            composable(Routes.MITRA) {
                MitraScreen(
                    onBack = { navController.popBackStack() },
                    onDiscoverSchemes = { navController.navigate(Routes.ELIGIBILITY) { launchSingleTop = true } },
                    onPrescreen = { navController.navigate(Routes.BIHAR_PRESCREEN) { launchSingleTop = true } },
                    selectedLanguage = selectedLanguage
                )
            }

            composable(Routes.SCHEMES) {
                SchemesScreen(
                    onBack = { navController.popBackStack() },
                    onSchemeClick = { schemeId ->
                        navController.navigate(Routes.schemeDetail(schemeId))
                    },
                    onOfficialPortal = { navController.navigate(Routes.OFFICIAL_SCHEME_PORTAL) },
                    selectedLanguage = selectedLanguage
                )
            }

            composable(Routes.OFFICIAL_SCHEME_PORTAL) {
                OfficialSchemePortalScreen(onBack = { navController.popBackStack() }, selectedLanguage = selectedLanguage)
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
                    selectedLanguage = selectedLanguage
                )
            }


}
