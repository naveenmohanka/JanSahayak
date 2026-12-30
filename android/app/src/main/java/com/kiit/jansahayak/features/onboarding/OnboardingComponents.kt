package com.kiit.jansahayak.features.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.R
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun OnboardingBrand(hindi: Boolean, onBack: (() -> Unit)? = null, enabled: Boolean = true) {
    val backLabel = if (hindi) "वापस" else "Back"
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onBack != null) {
            Surface(shape = CircleShape, color = Color.White, shadowElevation = 2.dp) {
                IconButton(onClick = onBack, enabled = enabled,
                    modifier = Modifier.semantics { contentDescription = backLabel }) {
                    CivicIcon("back", CivicGreen)
                }
            }
        }
        Surface(shape = CircleShape, color = Color.White, shadowElevation = 2.dp) {
            Image(painter = painterResource(R.drawable.jansahayak_compact_logo), contentDescription = null,
                modifier = Modifier.size(46.dp).padding(3.dp), contentScale = ContentScale.Fit)
        }
        Column(Modifier.weight(1f)) {
            Text("JanSahayak", color = CivicDeep, style = MaterialTheme.typography.titleLarge)
            Text(if (hindi) "आपका योजना साथी" else "Your scheme companion",
                color = CivicMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun OnboardingHero(title: String, subtitle: String) {
    Box(Modifier.fillMaxWidth().heightIn(min = 172.dp).clip(RoundedCornerShape(24.dp)).background(CivicDeep)) {
        Image(
            painter = painterResource(R.drawable.home_village_hero), contentDescription = null,
            modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop, alignment = Alignment.Center
        )
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            0f to CivicDeep.copy(alpha = .97f), .55f to CivicDeep.copy(alpha = .89f),
            1f to CivicDeep.copy(alpha = .65f)
        )))
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = CivicGold)
        }
    }
}

@Composable
internal fun OnboardingContinue(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, loading: Boolean = false
) {
    Button(
        onClick = onClick, enabled = enabled && !loading,
        modifier = modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = CivicGold, contentColor = CivicDeep)
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = CivicGreen, strokeWidth = 2.dp)
        else CivicIcon("arrow", CivicDeep, Modifier.size(22.dp))
    }
}
