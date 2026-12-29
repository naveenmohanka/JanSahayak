package com.kiit.jansahayak

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kiit.jansahayak.ui.components.GlobalMitraButton
import com.kiit.jansahayak.ui.theme.JanSahayakTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MitraMotionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun hindiButtonKeepsItsTargetWhileTheRimMoves() {
        var taps = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            JanSahayakTheme {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    GlobalMitraButton(onClick = { taps++ }, selectedLanguage = "Hindi")
                }
            }
        }
        val button = compose.onNodeWithText("मित्र से पूछें")
        button.assertHasClickAction().assertWidthIsAtLeast(76.dp).assertHeightIsAtLeast(76.dp)
        compose.mainClock.advanceTimeBy(96)
        val before = button.captureToImage().toPixelMap()
        compose.mainClock.advanceTimeBy(1000)
        val after = button.captureToImage().toPixelMap()
        // Check a band inside the edge, away from the text and shadow.
        val radius = before.width / 2f
        var changed = 0
        for (y in 0 until minOf(before.height, after.height)) {
            for (x in 0 until minOf(before.width, after.width)) {
                val dx = (x - radius) / radius
                val dy = (y - radius) / radius
                if (dx * dx + dy * dy in 0.91f..0.98f &&
                    kotlin.math.abs(before[x, y].red - after[x, y].red) > .15f
                ) changed++
            }
        }
        assertTrue(changed > 10)
        button.performClick()
        compose.runOnIdle { assertEquals(1, taps) }
    }
}
