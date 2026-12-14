
package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

private val ForestGreen = Color(0xFF174B37)

@Composable
fun SearchSection(
    query: String,
    selectedLanguage: String,
    onQueryChange: (String) -> Unit
) {
    val isHindi = selectedLanguage.equals("Hindi", ignoreCase = true)

    Column {
        Text(
            text = if (isHindi) "योजना खोजें" else "Find a Scheme",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = ForestGreen
        )

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            placeholder = {
                Text(
                    text = if (isHindi) {
                        "सरकारी योजनाएं खोजें..."
                    } else {
                        "Search government schemes..."
                    }
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ForestGreen,
                unfocusedBorderColor = Color.LightGray,
                focusedTextColor = ForestGreen,
                cursorColor = ForestGreen
            )
        )
    }
}
