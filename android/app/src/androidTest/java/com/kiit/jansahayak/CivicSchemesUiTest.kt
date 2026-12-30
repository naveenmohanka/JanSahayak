package com.kiit.jansahayak

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.core.navigation.AppNavigation
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.features.saved.SavedSchemesContent
import com.kiit.jansahayak.features.profile.ProfileContent
import com.kiit.jansahayak.features.profile.ProfileUiState
import com.kiit.jansahayak.features.profile.ProfileAction
import com.kiit.jansahayak.features.schemes.FullCatalogueHero
import com.kiit.jansahayak.features.schemes.SchemeBrowseContent
import com.kiit.jansahayak.features.schemes.SchemeDetailContent
import com.kiit.jansahayak.features.schemes.SchemeDetailUiState
import com.kiit.jansahayak.features.schemes.SchemesUiState
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CivicSchemesUiTest {
    @get:Rule val compose = createComposeRule()

    private val pension = Scheme(id = "pension", name = "Pension example", category = "pension",
        description = "Pension information", benefits = "", eligibility = emptyList(),
        requiredDocuments = emptyList())
    private val health = pension.copy(id = "health", name = "Health example", category = "health",
        description = "Health information")

    @Test fun categoryFilterAndDetailsUseRealSchemeId() {
        var selected: String? = null
        compose.setContent {
            JanSahayakTheme {
                SchemeBrowseContent(SchemesUiState(listOf(pension, health), isLoading = false),
                    false, {}, { selected = it }, {}, {})
            }
        }
        val list = compose.onNodeWithTag("scheme_results_list")
        list.performScrollToNode(hasTestTag("scheme_categories"))
        compose.onNodeWithTag("scheme_category_health").performClick().assertIsSelected()
        list.performScrollToNode(hasTestTag("scheme_card_health"))
        compose.onNodeWithTag("scheme_card_health").performClick()
        compose.runOnIdle { assertEquals("health", selected) }
        compose.onNodeWithTag("scheme_card_pension").assertDoesNotExist()
    }

    @Test fun searchAndClearRestoreResults() {
        compose.setContent {
            JanSahayakTheme {
                SchemeBrowseContent(SchemesUiState(listOf(pension, health), isLoading = false),
                    false, {}, {}, {}, {})
            }
        }
        val list = compose.onNodeWithTag("scheme_results_list")
        list.performScrollToNode(hasTestTag("scheme_search"))
        compose.onNodeWithTag("scheme_search").performTextInput("Pension")
        list.performScrollToNode(hasText("1 results in this catalogue"))
        compose.onNodeWithText("1 results in this catalogue").assertIsDisplayed()
        list.performScrollToNode(hasTestTag("scheme_search"))
        compose.onNodeWithText("Clear").performClick()
        list.performScrollToNode(hasText("2 results in this catalogue"))
        compose.onNodeWithText("2 results in this catalogue").assertIsDisplayed()
    }

    @Test fun schemeListExtendsBehindFloatingMitra() {
        compose.setContent { JanSahayakTheme { AppNavigation() } }
        compose.onNodeWithText("Schemes").performClick()
        compose.waitUntil(timeoutMillis = 5000) {
            compose.onAllNodesWithTag("scheme_results_list").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
        val list = compose.onNodeWithTag("scheme_results_list").fetchSemanticsNode().boundsInRoot
        val mitra = compose.onNodeWithText("Ask Mitra").fetchSemanticsNode().boundsInRoot
        assertTrue("The list viewport must extend underneath the floating action", list.bottom > mitra.center.y)
    }

    @Test fun detailActionsAndPublicEligibilityRemainAccurate() {
        var saved by mutableStateOf(false)
        var checks = 0
        compose.setContent {
            JanSahayakTheme {
                SchemeDetailContent(SchemeDetailUiState(isLoading = false,
                    scheme = pension, isSaved = saved), false, {}, {}, { checks++ }, { saved = !saved })
            }
        }
        val list = compose.onNodeWithTag("scheme_detail_list")
        list.performScrollToNode(hasText("Personal eligibility has not been checked."))
        compose.onNodeWithText("Personal eligibility has not been checked.").assertIsDisplayed()
        list.performScrollToNode(hasText("Check my eligibility"))
        compose.onNodeWithText("Check my eligibility").performClick()
        compose.runOnIdle { assertEquals(1, checks) }
        list.performScrollToNode(hasText("Save Scheme"))
        compose.onNodeWithText("Save Scheme").performClick()
        compose.onNodeWithText("Remove from Saved").assertIsDisplayed()
        compose.onNodeWithText("Remove from Saved").performClick()
        compose.runOnIdle { assertEquals(false, saved) }
        list.performScrollToNode(hasText("Required documents"))
        compose.onNodeWithText("Required documents").assertIsDisplayed()
        list.performScrollToNode(hasText("Official sources"))
        compose.onNodeWithText("Official sources").assertIsDisplayed()
    }

    @Test fun archivedRecordsAndRawListingsAreNotInNormalBrowse() {
        val old = pension.copy(applicationLifecycle = com.kiit.jansahayak.data.model.ApplicationLifecycle(
            "ARCHIVED", closesOn = "2018-12-31", verifiedOn = "2018-12-01"))
        compose.setContent {
            JanSahayakTheme {
                SchemeBrowseContent(SchemesUiState(listOf(old, health), isLoading = false),
                    false, {}, {}, {}, {})
            }
        }
        compose.onNodeWithText("Daily listings").assertDoesNotExist()
        compose.onNodeWithTag("scheme_results_list").performScrollToNode(hasTestTag("scheme_card_health"))
        compose.onNodeWithTag("scheme_card_pension").assertDoesNotExist()
        compose.onNodeWithText("Application status unverified").assertIsDisplayed()
    }

    @Test fun fullCatalogueHeroCanOpen() {
        var clicks = 0
        compose.setContent {
            JanSahayakTheme { Column { FullCatalogueHero(false) { clicks++ } } }
        }
        compose.onNodeWithText("Explore current schemes").assertHasClickAction().performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
    }

    @Test fun savedEmptyStateCanBrowseSchemes() {
        var browsed = 0
        compose.setContent {
            JanSahayakTheme {
                SavedSchemesContent(emptyList(), false, {}, {}, {}, { browsed++ })
            }
        }
        compose.onNodeWithText("No saved schemes yet").assertIsDisplayed()
        compose.onNodeWithText("Explore schemes").performClick()
        compose.runOnIdle { assertEquals(1, browsed) }
    }

    @Test fun savedSearchAndConfirmationUseCorrectSchemeId() {
        var schemes by mutableStateOf(listOf(pension, health))
        var opened: String? = null
        var removed: String? = null
        compose.setContent {
            JanSahayakTheme {
                SavedSchemesContent(schemes, false, {}, { opened = it },
                    { id -> removed = id; schemes = schemes.filterNot { it.id == id } }, {})
            }
        }
        val list = compose.onNodeWithTag("saved_schemes_list")
        list.performScrollToNode(hasTestTag("saved_search"))
        compose.onNodeWithTag("saved_search").performTextInput("Pension")
        list.performScrollToNode(hasTestTag("saved_card_pension"))
        compose.onNodeWithText("View details").performClick()
        compose.runOnIdle { assertEquals("pension", opened) }
        compose.onNodeWithTag("saved_remove_pension").performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(null, removed) }
        compose.onNodeWithTag("saved_remove_pension").performClick()
        compose.onNodeWithText("Remove").performClick()
        compose.runOnIdle { assertEquals("pension", removed) }
        compose.onNodeWithTag("saved_card_pension").assertDoesNotExist()
    }

    @Test fun profileActionsRemainReachable() {
        var edited = 0
        var household = 0
        var action: ProfileAction? = null
        compose.setContent {
            JanSahayakTheme {
                ProfileContent(ProfileUiState(name = "Example", mobileNumber = "1234567890"),
                    false, {}, { household++ }, { edited++ }, { action = it })
            }
        }
        val list = compose.onNodeWithTag("profile_list")
        list.performScrollToNode(hasText("Edit Profile"))
        compose.onNodeWithText("Edit Profile").performClick()
        compose.runOnIdle { assertEquals(1, edited) }
        list.performScrollToNode(hasText("Household Details"))
        compose.onNodeWithText("Household Details").performClick()
        compose.runOnIdle { assertEquals(1, household) }
        list.performScrollToNode(hasText("Privacy & Security"))
        compose.onNodeWithText("Privacy & Security").performClick()
        compose.runOnIdle { assertEquals(ProfileAction.PRIVACY, action) }
    }

    @Test fun profileOpensHouseholdWithEmptyNavigationArguments() {
        compose.setContent { JanSahayakTheme { AppNavigation() } }
        compose.onNodeWithText("Profile").performClick()
        compose.waitUntil(timeoutMillis = 5000) {
            compose.onAllNodesWithTag("profile_list").fetchSemanticsNodes().isNotEmpty()
        }
        val list = compose.onNodeWithTag("profile_list")
        val mitra = compose.onNodeWithText("Ask Mitra").fetchSemanticsNode().boundsInRoot
        assertTrue(list.fetchSemanticsNode().boundsInRoot.bottom > mitra.center.y)
        list.performScrollToNode(hasText("Household Details"))
        compose.onNodeWithText("Household Details").performClick()
        compose.waitUntil(timeoutMillis = 5000) {
            compose.onAllNodesWithTag("household_content").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Household Details").assertIsDisplayed()
    }
}
