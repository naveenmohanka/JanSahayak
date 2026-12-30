package com.kiit.jansahayak

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import com.kiit.jansahayak.features.eligibility.EligibilityFormActions
import com.kiit.jansahayak.features.eligibility.EligibilityFormContent
import com.kiit.jansahayak.features.eligibility.EligibilityUiState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.features.eligibility.EligibilityResult
import com.kiit.jansahayak.features.eligibility.EligibilityResultUiState
import com.kiit.jansahayak.features.eligibility.EligibilityResultsScreen
import com.kiit.jansahayak.features.eligibility.EligibilityStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EligibilityResultsUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun hindiUnknownResultIsNotPresentedAsApprovalAndBackWorks() {
        var backCount = 0
        val result = EligibilityResult(
            id = "test-scheme",
            schemeName = "Test scheme",
            category = "agriculture",
            status = EligibilityStatus.UNKNOWN,
            benefits = "Test benefit",
            conditions = emptyList(),
            documents = emptyList(),
            officialUrl = ""
        )
        compose.setContent {
            MaterialTheme {
                EligibilityResultsScreen(
                    uiState = EligibilityResultUiState(results = listOf(result)),
                    onBack = { backCount++ },
                    selectedLanguage = "Hindi"
                )
            }
        }
        compose.onNodeWithText("योजनाओं के परिणाम").assertIsDisplayed()
        compose.onNodeWithText("पात्रता की पुष्टि नहीं हुई").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("पात्रता की शर्तें पूरी हैं").assertDoesNotExist()
        compose.onNodeWithContentDescription("वापस").performClick()
        compose.runOnIdle { assertEquals(1, backCount) }
    }

    @Test
    fun eligibilityFormKeepsInputsAndDiscoverAction() {
        var state by mutableStateOf(EligibilityUiState(farmerProfileLoaded = true))
        var submits = 0
        compose.setContent {
            MaterialTheme {
                EligibilityFormContent(state, false, {}, EligibilityFormActions(
                    state = { state = state.copy(state = it) },
                    district = { state = state.copy(district = it) },
                    panchayat = { state = state.copy(panchayat = it) },
                    income = { state = state.copy(income = it) },
                    occupation = { state = state.copy(occupation = it) },
                    issue = { state = state.copy(issue = it) },
                    includeFarmer = { state = state.copy(includeFarmerProfile = it) },
                    farmer = { state = state.copy(farmerProfile = it) },
                    retryFarmer = {}, discover = { submits++ }
                ))
            }
        }
        compose.onNodeWithTag("eligibility_state").performScrollTo().performTextInput("Bihar")
        compose.onNodeWithTag("eligibility_district").performScrollTo().performTextInput("Patna")
        compose.onNodeWithText("Agriculture / farmer schemes").performScrollTo().performClick()
        compose.onNodeWithText("Discover Schemes").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals("Bihar", state.state)
            assertEquals("Patna", state.district)
            assertEquals("agriculture", state.issue)
            assertEquals(1, submits)
        }
    }
}
