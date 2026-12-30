package com.kiit.jansahayak.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.BuildConfig
import com.kiit.jansahayak.R
import com.kiit.jansahayak.features.schemes.SchemePageHeader
import com.kiit.jansahayak.features.schemes.schemePageBrush
import com.kiit.jansahayak.ui.theme.*

private data class Developer(val name: String, val github: String, val linkedin: String)

private val developers = listOf(
    Developer(
        "Mahi Jaiswal",
        "https://github.com/MAHI-JAIS16",
        "https://www.linkedin.com/in/mahi-jaiswal-68288940a/"
    ),
    Developer(
        "Muskan Ohdar",
        "https://github.com/muskanohdar",
        "https://www.linkedin.com/in/muskan-ohdar-b502682b6/"
    ),
    Developer(
        "Naveen Mohanka",
        "https://github.com/naveenmohanka",
        "https://www.linkedin.com/in/naveen-mohanka-4182a33b1/"
    )
)

@Composable
fun AboutScreen(selectedLanguage: String, onBack: () -> Unit) {
    val hindi = selectedLanguage.equals("Hindi", true) ||
        selectedLanguage in listOf("हिंदी", "हिन्दी")
    fun t(en: String, hi: String) = if (hindi) hi else en
    val uriHandler = LocalUriHandler.current
    var linkError by remember { mutableStateOf(false) }

    fun openLink(url: String) {
        linkError = runCatching { uriHandler.openUri(url) }.isFailure
    }

    Column(
        Modifier.fillMaxSize().background(schemePageBrush())
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        SchemePageHeader(t("About JanSahayak", "जनसहायक के बारे में"), "", hindi, onBack)
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t(
                        "JanSahayak helps people discover government schemes and understand eligibility. It is not a government approval service.",
                        "जनसहायक सरकारी योजनाएँ खोजने और पात्रता समझने में मदद करता है। यह सरकारी मंज़ूरी देने वाली सेवा नहीं है।"
                    ), style = MaterialTheme.typography.bodyLarge, color = CivicInk)
                    Text(t("Version ${BuildConfig.VERSION_NAME}.", "संस्करण ${BuildConfig.VERSION_NAME}।"),
                        style = MaterialTheme.typography.labelLarge, color = CivicMuted)
                }
            }
            ProfileCard("DEVS", "profile") {
                developers.forEachIndexed { index, dev ->
                    DeveloperRow(dev, ::openLink)
                    if (index < developers.lastIndex) ProfileDivider()
                }
                if (linkError) Text(t("Could not open the link. Please retry.", "लिंक नहीं खुला। फिर प्रयास करें।"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun DeveloperRow(developer: Developer, openLink: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(developer.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
            color = CivicDeep)
        IconButton(onClick = { openLink(developer.github) }, modifier = Modifier.size(48.dp)) {
            Icon(painterResource(R.drawable.ic_social_github),
                contentDescription = "GitHub: ${developer.name}", tint = Color.Unspecified,
                modifier = Modifier.size(24.dp))
        }
        IconButton(onClick = { openLink(developer.linkedin) }, modifier = Modifier.size(48.dp)) {
            Icon(painterResource(R.drawable.ic_social_linkedin),
                contentDescription = "LinkedIn: ${developer.name}", tint = Color.Unspecified,
                modifier = Modifier.size(24.dp))
        }
    }
}
