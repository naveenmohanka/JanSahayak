package com.kiit.jansahayak

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.features.auth.DemoOtpForm
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DemoOtpLoginTest {
    @get:Rule val compose = createComposeRule()

    @Test fun numberToVerificationToHomeCallbackWithoutSms() {
        var requestedPhone = ""
        var verifiedPhone = ""
        var verifiedCode = ""
        compose.setContent {
            var complete by remember { mutableStateOf(false) }
            if (complete) Text("Home callback reached") else DemoOtpForm(
                onUseFirebase = {},
                onVerified = { complete = true },
                requestOtp = { requestedPhone = it },
                verifyOtp = { phone, code ->
                    verifiedPhone = phone
                    verifiedCode = code
                }
            )
        }
        compose.onNodeWithText("Send OTP").assertIsNotEnabled()
        compose.onNodeWithText("gateway operator", substring = true, ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithText("SMS delivery test", substring = true).assertDoesNotExist()
        compose.onNodeWithTag("authPhone").performTextInput("9876543210")
        compose.onNodeWithText("Send OTP").performScrollTo().performClick()
        compose.onNodeWithText("Request received. Wait for the SMS.").assertExists()
        compose.onNodeWithText("Verify OTP").assertIsNotEnabled()
        compose.onNodeWithText("Resend", substring = true).assertExists()
        compose.onNodeWithTag("authCode").performTextInput("123456")
        compose.onNodeWithText("Verify OTP").performScrollTo().performClick()
        compose.onNodeWithText("Home callback reached").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals("+919876543210", requestedPhone)
            assertEquals(requestedPhone, verifiedPhone)
            assertEquals("123456", verifiedCode)
        }
    }

    @Test fun failedRequestStaysOnNumberStepAndFirebaseRemainsAvailable() {
        compose.setContent {
            var fallback by remember { mutableStateOf(false) }
            if (fallback) Text("Firebase callback reached") else DemoOtpForm(
                onUseFirebase = { fallback = true },
                onVerified = { error("Unexpected verification") },
                requestOtp = { error("Simulated network failure") },
                verifyOtp = { _, _ -> error("Unexpected OTP verification") }
            )
        }
        compose.onNodeWithTag("authPhone").performTextInput("9876543210")
        compose.onNodeWithText("Send OTP").performScrollTo().performClick()
        compose.onNodeWithText("Could not request an OTP.", substring = true).assertExists()
        compose.onNodeWithTag("authCode").assertDoesNotExist()
        compose.onNodeWithText("Use Firebase instead").performScrollTo().performClick()
        compose.onNodeWithText("Firebase callback reached").assertIsDisplayed()
    }
}
