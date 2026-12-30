package com.kiit.jansahayak

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.features.profile.AboutScreen
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AboutScreenUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun aboutPreservesInformationAndOpensEachDeveloperProfile() {
        val opened = mutableListOf<String>()
        var back = false
        compose.setContent {
            JanSahayakTheme {
                CompositionLocalProvider(LocalUriHandler provides object : UriHandler {
                    override fun openUri(uri: String) { opened.add(uri) }
                }) {
                    AboutScreen("English") { back = true }
                }
            }
        }
        compose.onNodeWithText("About JanSahayak").assertIsDisplayed()
        compose.onNodeWithText("JanSahayak helps people discover government schemes and understand eligibility. It is not a government approval service.").assertExists()
        compose.onNodeWithText("Version ${BuildConfig.VERSION_NAME}.").assertExists()
        compose.onNodeWithText("DEVS").assertExists()
        val expected = listOf(
            "Mahi Jaiswal" to listOf("https://github.com/MAHI-JAIS16", "https://www.linkedin.com/in/mahi-jaiswal-68288940a/"),
            "Muskan Ohdar" to listOf("https://github.com/muskanohdar", "https://www.linkedin.com/in/muskan-ohdar-b502682b6/"),
            "Naveen Mohanka" to listOf("https://github.com/naveenmohanka", "https://www.linkedin.com/in/naveen-mohanka-4182a33b1/")
        )
        expected.forEach { (name, _) ->
            compose.onNodeWithText(name).assertExists()
            compose.onNodeWithContentDescription("GitHub: $name").performScrollTo().assertIsEnabled().performClick()
            compose.onNodeWithContentDescription("LinkedIn: $name").performScrollTo().assertIsEnabled().performClick()
        }
        compose.onNodeWithContentDescription("Back").performClick()
        compose.runOnIdle {
            assertEquals(expected.flatMap { it.second }, opened)
            assertEquals(true, back)
        }
    }

    @Test fun hindiRetainsTheMeaningOfTheExistingAboutText() {
        compose.setContent { JanSahayakTheme { AboutScreen("Hindi") {} } }
        compose.onNodeWithText("जनसहायक के बारे में").assertIsDisplayed()
        compose.onNodeWithText("जनसहायक सरकारी योजनाएँ खोजने और पात्रता समझने में मदद करता है। यह सरकारी मंज़ूरी देने वाली सेवा नहीं है।").assertExists()
        compose.onNodeWithText("संस्करण ${BuildConfig.VERSION_NAME}।").assertExists()
        compose.onNodeWithText("DEVS").assertExists()
    }
}
