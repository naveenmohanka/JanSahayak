package com.kiit.jansahayak

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.features.schemes.CatalogueHeader
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CatalogueHeaderUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun compactHeaderRetainsBothLanguagesAndBackAction() {
        val hindi = mutableStateOf(false)
        var backClicks = 0
        compose.setContent {
            JanSahayakTheme {
                Box(Modifier.width(320.dp)) {
                    CatalogueHeader(hindi.value) { backClicks++ }
                }
            }
        }
        compose.onNodeWithText("Scheme catalogue").assertIsDisplayed()
        compose.onNodeWithText("Verified schemes · recent closures").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.runOnIdle {
            assertEquals(1, backClicks)
            hindi.value = true
        }
        compose.onNodeWithText("योजना सूची").assertIsDisplayed()
        compose.onNodeWithText("सत्यापित योजनाएँ · हाल में बंद आवेदन").assertIsDisplayed()
        compose.onNodeWithContentDescription("वापस").performClick()
        compose.runOnIdle { assertEquals(2, backClicks) }
    }
}
