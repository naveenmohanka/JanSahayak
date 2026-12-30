package com.kiit.jansahayak.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiit.jansahayak.ui.theme.CivicGreen

@Composable
internal fun mitraButtonDiameter(): Dp =
    (76f * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp

@Composable
fun GlobalMitraButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedLanguage: String = "English"
) {
    // Keep the existing gentle float; Compose respects the system animation duration scale.
    val floatTransition = rememberInfiniteTransition(label = "mitraFloat")
    val lift = floatTransition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mitraLiftDp"
    )
    val orbit = floatTransition.animateFloat(
        initialValue = -45f,
        targetValue = 315f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
        label = "mitraOrbitDegrees"
    )
    Box(
        modifier = modifier.size(mitraButtonDiameter())
            .graphicsLayer { translationY = -lift.value.dp.toPx() }
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = CivicGreen,
            contentColor = Color.White,
            shadowElevation = 10.dp
        ) {
            Box(Modifier.fillMaxSize().padding(7.dp), contentAlignment = Alignment.Center) {
                Text(
                    modifier = Modifier.widthIn(max = (48f * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp),
                    text = if (selectedLanguage.equals("Hindi", true)) "मित्र से पूछें" else "Ask Mitra",
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
        // Decoration has no click handler or semantics. Only this layer rotates.
        Box(Modifier.matchParentSize().graphicsLayer { rotationZ = orbit.value }.mitraOrbit())
    }
}
