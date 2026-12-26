package com.kiit.jansahayak.features.home.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*

@Composable
fun SearchSection(query: String, selectedLanguage: String, onQueryChange: (String) -> Unit) {
    val hindi = selectedLanguage.equals("Hindi", true)
    TextField(
        value = query, onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .shadow(5.dp, RoundedCornerShape(32.dp)),
        label = { Text(if (hindi) "योजना खोजें" else "Search schemes") },
        placeholder = { Text(if (hindi) "नाम या विषय" else "Scheme name or topic") },
        leadingIcon = { CivicIcon("search", CivicGreen, Modifier.size(26.dp)) },
        trailingIcon = {
            if (query.isNotEmpty()) TextButton(onClick = { onQueryChange("") }) {
                Text(if (hindi) "हटाएँ" else "Clear")
            }
        },
        singleLine = true, shape = RoundedCornerShape(32.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        )
    )
}
