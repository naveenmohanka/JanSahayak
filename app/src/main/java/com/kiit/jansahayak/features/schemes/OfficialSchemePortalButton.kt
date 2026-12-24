package com.kiit.jansahayak.features.schemes

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth

@Composable
fun OfficialSchemePortalButton(isHindi: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(
            if (isHindi) "आधिकारिक myScheme पोर्टल पर और योजनाएँ खोजें"
            else "Explore more schemes on the official myScheme portal"
        )
    }
}
