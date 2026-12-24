package com.kiit.jansahayak

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.features.home.components.HomeBottomNavigation
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun bottomNavigationKeepsFourEssentialTabsAndNoDashboard() {
        compose.setContent {
            MaterialTheme {
                HomeBottomNavigation(selectedLanguage = "English", onNavigate = {})
            }
        }
        listOf("Home", "Schemes", "Saved", "Profile").forEach {
            compose.onNodeWithText(it).assertIsDisplayed()
        }
        compose.onNodeWithText("Dashboard").assertDoesNotExist()
    }
}
