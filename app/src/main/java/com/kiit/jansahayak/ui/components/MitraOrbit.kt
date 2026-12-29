package com.kiit.jansahayak.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kiit.jansahayak.ui.theme.CivicGold
import com.kiit.jansahayak.ui.theme.CivicMint
import com.kiit.jansahayak.ui.theme.HomeNavMint
import com.kiit.jansahayak.ui.theme.HomeSaffron
import androidx.compose.ui.unit.dp

/** Keep the gradient, glow and glint cached while the parent layer turns. */
internal fun Modifier.mitraOrbit(): Modifier = drawWithCache {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f - 1.dp.toPx()
    val rim = Stroke(2.5.dp.toPx())
    val halo = Stroke(6.dp.toPx())
    val clearMint = HomeNavMint.copy(alpha = .30f)
    val sweep = Brush.sweepGradient(
        0f to Color.White,
        .035f to clearMint,
        .27f to clearMint,
        .46f to CivicMint,
        .51f to clearMint,
        .66f to clearMint,
        .84f to HomeSaffron,
        .97f to CivicGold,
        1f to Color.White,
        center = center
    )
    val head = Offset(center.x + radius, center.y)
    val glow = Brush.radialGradient(
        listOf(CivicGold, CivicGold.copy(alpha = 0f)), head, 7.dp.toPx()
    )
    val ray = 4.5.dp.toPx()
    val knot = ray * .28f
    val star = Path().apply {
        moveTo(head.x, head.y - ray)
        lineTo(head.x + knot, head.y - knot)
        lineTo(head.x + ray, head.y)
        lineTo(head.x + knot, head.y + knot)
        lineTo(head.x, head.y + ray)
        lineTo(head.x - knot, head.y + knot)
        lineTo(head.x - ray, head.y)
        lineTo(head.x - knot, head.y - knot)
        close()
    }
    onDrawBehind {
        drawCircle(sweep, radius, alpha = .16f, style = halo)
        drawCircle(sweep, radius, style = rim)
        drawCircle(glow, 7.dp.toPx(), head)
        drawPath(star, Color.White)
    }
}
