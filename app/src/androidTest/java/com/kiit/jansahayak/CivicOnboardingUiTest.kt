package com.kiit.jansahayak

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.features.onboarding.GuestOnboardingScreen
import com.kiit.jansahayak.features.onboarding.LanguageSelectionScreen
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CivicOnboardingUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun languageSelectionSendsCanonicalLanguageValue() {
        var selected = ""
        compose.setContent {
            JanSahayakTheme { LanguageSelectionScreen { selected = it } }
        }
        compose.onNodeWithTag("onboarding_language_English").assertIsSelected()
        compose.onNodeWithTag("onboarding_language_Hindi").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithTag("onboarding_language_English").assertIsNotSelected()
        compose.onNodeWithTag("onboarding_language_continue").performClick()
        compose.runOnIdle { assertEquals("Hindi", selected) }
    }

    @Test fun guestSetupRequiresNoPhoneAndPreventsDuplicateSubmission() {
        var calls = 0
        val completion = CompletableDeferred<Unit>()
        compose.setContent {
            JanSahayakTheme {
                GuestOnboardingScreen("English", {}) {
                    calls++
                    completion.await()
                }
            }
        }
        compose.onNodeWithText("No phone number or OTP required").assertExists()
        compose.onNodeWithText("Do not share Aadhaar, bank details, passwords or OTPs in chat.")
            .performScrollTo().assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        val button = compose.onNodeWithTag("guest_continue")
        button.assertIsEnabled().performClick()
        button.assertIsNotEnabled()
        compose.runOnIdle { assertEquals(1, calls); completion.complete(Unit) }
        button.assertIsEnabled()
    }

    @Test fun guestSetupErrorCanBeRetried() {
        var calls = 0
        compose.setContent {
            JanSahayakTheme {
                GuestOnboardingScreen("English", {}) {
                    calls++
                    if (calls == 1) throw IllegalStateException("test failure")
                }
            }
        }
        val button = compose.onNodeWithTag("guest_continue")
        button.performClick()
        compose.onNodeWithText("Could not save setup. Please try again.").assertIsDisplayed()
        button.assertIsEnabled().performClick()
        compose.onNodeWithText("Could not save setup. Please try again.").assertDoesNotExist()
        compose.runOnIdle { assertEquals(2, calls) }
    }
}
