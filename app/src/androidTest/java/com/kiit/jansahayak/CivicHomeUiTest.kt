package com.kiit.jansahayak

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.features.home.components.*
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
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
}
