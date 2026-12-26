
package com.kiit.jansahayak.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiit.jansahayak.features.mitra.components.MitraSymbol
import com.kiit.jansahayak.ui.theme.CivicGreen
import com.kiit.jansahayak.ui.theme.CivicMint


@Composable
fun GlobalMitraButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedLanguage: String = "English"
) {
    // A slow, small lift makes Mitra discoverable without a distracting bounce.
    // Compose's animation duration scale is respected, including when animations are disabled.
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

    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 56.dp)
            .graphicsLayer { translationY = -lift.value.dp.toPx() },
        shape = RoundedCornerShape(50),
        color = CivicGreen,
        contentColor = Color.White,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 18.dp,
                vertical = 12.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MitraSymbol(
                modifier = Modifier.size(32.dp),
                petalColor = CivicMint
            )

            Text(
                text = if (selectedLanguage.equals("Hindi", true)) "मित्र से पूछें" else "Ask Mitra",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
