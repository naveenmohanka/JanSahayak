package com.kiit.jansahayak

import androidx.compose.material3.MaterialTheme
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
        compose.onNodeWithText("← वापस").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, backCount) }
    }
}
