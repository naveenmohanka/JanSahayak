
package com.kiit.jansahayak.features.mitra.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

private val ForestGreen = Color(0xFF174B37)
private val WarmIvory = Color(0xFFF7EBDD)
private val SageGreen = Color(0xFFE8F0D9)

@Composable
fun MitraSymbol(
    modifier: Modifier = Modifier,
    petalColor: Color = ForestGreen
) {
    Canvas(modifier = modifier.size(64.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)

        val petalWidth = size.minDimension * 0.38f
        val petalHeight = size.minDimension * 0.42f

        val petalTop = Offset(
            center.x - petalWidth / 2f,
            center.y - petalHeight * 0.88f
        )

        listOf(0f, 90f, 180f, 270f).forEach { angle ->
            rotate(angle, pivot = center) {
                drawOval(
                    color = petalColor,
                    topLeft = petalTop,
                    size = Size(petalWidth, petalHeight)
                )
            }
        }

        drawCircle(
            color = WarmIvory,
            radius = size.minDimension * 0.12f,
            center = center
        )
    }
}
