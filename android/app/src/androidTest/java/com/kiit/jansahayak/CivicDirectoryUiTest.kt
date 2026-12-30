package com.kiit.jansahayak

import android.net.Uri
import androidx.compose.material3.Text
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.features.schemes.DailyDirectoryContent
import com.kiit.jansahayak.features.schemes.Directory
import com.kiit.jansahayak.features.schemes.Listing
import com.kiit.jansahayak.features.schemes.OfficialPortalContent
import com.kiit.jansahayak.features.schemes.directoryMatches
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CivicDirectoryUiTest {
    @get:Rule val compose = createComposeRule()
    private val bihar = Listing("Pension scheme", "Patna, Bihar", "2026-12-26", Uri.parse("https://patna.nic.in/"))
    private val national = bihar.copy(title = "National support", publisher = "National", link = Uri.parse("https://india.gov.in/"))
    private val kerala = bihar.copy(title = "Education scheme", publisher = "Kochi, Kerala")
    private val directory = Directory("2026-12-26", listOf(national, kerala, bihar))

    @Test fun regionalFilterKeepsNationalListings() {
        assertEquals(listOf(bihar, national), directoryMatches(directory, "", "Bihar"))
        assertEquals(listOf(bihar), directoryMatches(directory, "Pension Patna", null))
    }

    @Test fun directorySearchOpensOriginalListing() {
        var opened: Listing? = null
        compose.setContent {
            JanSahayakTheme {
                DailyDirectoryContent(directory, false, false, false, {}, {}, { opened = it })
            }
        }
        val list = compose.onNodeWithTag("daily_directory_list")
        list.performScrollToNode(hasTestTag("daily_search"))
        compose.onNodeWithTag("daily_search").performTextInput("Pension")
        list.performScrollToNode(hasText("1 name · 1 listing"))
        compose.onNodeWithText("1 name · 1 listing").assertIsDisplayed()
        list.performScrollToNode(hasText("Patna, Bihar"))
        compose.onNodeWithText("Open official source").performClick()
        compose.runOnIdle { assertEquals(bihar, opened) }
    }

    @Test fun portalControlsStayReachableAndKeepWebContent() {
        var refresh = 0
        var browser = 0
        var back = 0
        compose.setContent {
            JanSahayakTheme {
                OfficialPortalContent(false, false, false, false, { back++ }, { refresh++ }, { browser++ }) {
                    Text("Website content")
                }
            }
        }
        compose.onNodeWithText("Website content").assertIsDisplayed()
        compose.onNodeWithTag("portal_refresh").performClick()
        compose.onNodeWithTag("portal_open_browser").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.runOnIdle {
            assertEquals(1, refresh)
            assertEquals(1, browser)
            assertEquals(1, back)
        }
    }
}
