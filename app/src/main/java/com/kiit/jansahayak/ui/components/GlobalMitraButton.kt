
package com.kiit.jansahayak.ui.components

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiit.jansahayak.features.mitra.components.MitraSymbol

private val ForestGreen = Color(0xFF125A46)
private val SageGreen = Color(0xFFE8F0D9)

@Composable
fun GlobalMitraButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedLanguage: String = "English"
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(50),
        color = ForestGreen,
        contentColor = Color.White,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 14.dp,
                vertical = 9.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MitraSymbol(
                modifier = Modifier.size(28.dp),
                petalColor = SageGreen
            )

            Text(
                text = if (selectedLanguage.equals("Hindi", true)) "मित्र से पूछें" else "Ask Mitra",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
