package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.features.mitra.components.MitraSymbol
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
fun HomeHeader(selectedLanguage: String, onProfileClick: () -> Unit) {
    val hindi = selectedLanguage.equals("Hindi", true)
    val profileLabel = if (hindi) "प्रोफ़ाइल" else "Profile"
    Box(Modifier.fillMaxWidth()) {
        // Soft decorative landscape curves, behind the accessible native controls.
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawPath(Path().apply {
                moveTo(0f, h * .78f)
                cubicTo(w * .34f, h * 1.08f, w * .65f, h * .76f, w, h * .32f)
                lineTo(w, h); lineTo(0f, h); close()
            }, HomeGarden.copy(alpha = .56f))
            drawPath(Path().apply {
                moveTo(w * .61f, h)
                cubicTo(w * .78f, h, w * .90f, h * .91f, w, h * .70f)
                lineTo(w, h); close()
            }, HomeSaffron.copy(alpha = .85f))
            drawPath(Path().apply {
                moveTo(w * .68f, h)
                cubicTo(w * .81f, h, w * .95f, h * .93f, w, h * .83f)
                lineTo(w, h); close()
            }, Color.White)
            drawPath(Path().apply {
                moveTo(w * .75f, h)
                cubicTo(w * .86f, h, w * .96f, h * .96f, w, h * .91f)
                lineTo(w, h); close()
            }, CivicGreen)
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 18.dp, top = 14.dp, bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = CircleShape, color = Color.White, shadowElevation = 3.dp) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.matchParentSize().padding(4.dp)) {
                        drawArc(HomeSaffron, startAngle = 204f, sweepAngle = 128f, useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
                        drawArc(CivicGreen, startAngle = 24f, sweepAngle = 128f, useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
                    }
                    MitraSymbol(Modifier.size(31.dp), petalColor = CivicGreen)
                }
            }
            Column(Modifier.weight(1f)) {
                Text("JanSahayak", style = MaterialTheme.typography.headlineMedium, color = CivicDeep)
                Text(if (hindi) "आपका योजना साथी" else "Your scheme companion",
                    style = MaterialTheme.typography.bodyMedium, color = CivicMuted)
            }
            IconButton(onClick = onProfileClick,
                modifier = Modifier.size(48.dp).semantics { contentDescription = profileLabel }) {
                CivicIcon("profile", CivicGreen, Modifier.size(28.dp))
            }
        }
    }
}
