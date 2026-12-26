package com.kiit.jansahayak

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.features.home.components.*
import com.kiit.jansahayak.ui.components.GlobalMitraButton
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CivicHomeUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun navigationAndEligibilityKeepTheirActions() {
        val actions = mutableListOf<String>()
        compose.setContent {
            JanSahayakTheme {
                Column {
                    EligibilitySection("English") { actions.add("eligibility") }
                    HomeBottomNavigation("English") { actions.add(it) }
                }
            }
        }
        compose.onNodeWithText("Check eligibility").performClick()
        compose.onNodeWithText("Schemes").performClick()
        compose.onNodeWithText("Saved").performClick()
        compose.runOnIdle { assertEquals(listOf("eligibility", "schemes", "saved"), actions) }
    }

    @Test fun searchCanBeEditedAndCleared() {
        var query by mutableStateOf("")
        compose.setContent {
            JanSahayakTheme {
                SearchSection(query, "English") { query = it }
            }
        }
        compose.onNode(hasSetTextAction()).performTextInput("Pension")
        compose.runOnIdle { assertEquals("Pension", query) }
        compose.onNodeWithText("Clear").performClick()
        compose.runOnIdle { assertEquals("", query) }
    }

    @Test fun floatingMitraRemainsAccessibleAndClickable() {
        var clicks = 0
        compose.setContent {
            JanSahayakTheme {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    GlobalMitraButton(onClick = { clicks++ }, selectedLanguage = "English")
                }
            }
        }
        compose.onNodeWithText("Ask Mitra")
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(76.dp)
            .assertWidthIsAtLeast(76.dp)
            .performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
    }

    @Test fun floatingDockKeepsAllActionsAndMitraReachable() {
        val actions = mutableListOf<String>()
        compose.setContent {
            JanSahayakTheme {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    HomeActionDock("English", onNavigate = { actions.add(it) },
                        onMitraClick = { actions.add("mitra") })
                }
            }
        }
        listOf("Home", "Schemes", "Saved", "Profile", "Ask Mitra").forEach {
            compose.onNodeWithText(it).assertIsDisplayed()
        }
        compose.onNodeWithText("Home").assertIsSelected()
        compose.onNodeWithText("Profile").performClick()
        compose.onNodeWithText("Ask Mitra").performClick()
        compose.runOnIdle { assertEquals(listOf("profile", "mitra"), actions) }
    }
}
