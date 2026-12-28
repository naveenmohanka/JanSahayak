
package com.kiit.jansahayak.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

import androidx.compose.ui.platform.testTag
import com.kiit.jansahayak.features.schemes.SchemePageHeader
import com.kiit.jansahayak.features.schemes.SchemeSourceCard
import com.kiit.jansahayak.features.schemes.schemePageBrush
import com.kiit.jansahayak.ui.components.mitraButtonDiameter

internal enum class ProfileAction {
    LANGUAGE,
    SUPPORT,
    PRIVACY,
    ABOUT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onAboutClick: () -> Unit,
    onHouseholdClick: () -> Unit = {},
    viewModel: ProfileViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val hindi = uiState.language.equals("Hindi", true) || uiState.language in listOf("हिंदी", "हिन्दी")

    val showEditDialogState = remember { mutableStateOf(false) }
    var showEditDialog by showEditDialogState
    val nameState = remember { mutableStateOf("") }
    var name by nameState
    val mobileState = remember { mutableStateOf("") }
    var mobile by mobileState
    val addressState = remember { mutableStateOf("") }
    var address by addressState
    val activeActionState = remember { mutableStateOf<ProfileAction?>(null) }
    var activeAction by activeActionState
    val settingsErrorState = remember { mutableStateOf(false) }
    var settingsError by settingsErrorState

    ProfileContent(
        uiState, hindi, onBack, onHouseholdClick,
        onEdit = {
            viewModel.clearSaveFeedback()
            name = uiState.name
            mobile = uiState.mobileNumber
            address = uiState.address
            showEditDialog = true
        },
        onAction = {
            viewModel.clearSaveFeedback()
            settingsError = false
            if (it == ProfileAction.ABOUT) onAboutClick() else activeAction = it
        }
    )

    ProfileDialogs(
        viewModel = viewModel,
        uiState = uiState,
        hindi = hindi,
        showEditDialogState = showEditDialogState,
        nameState = nameState,
        mobileState = mobileState,
        addressState = addressState,
        activeActionState = activeActionState,
        settingsErrorState = settingsErrorState
    )
}

@Composable
internal fun ProfileContent(
    uiState: ProfileUiState, hindi: Boolean, onBack: () -> Unit,
    onHouseholdClick: () -> Unit, onEdit: () -> Unit, onAction: (ProfileAction) -> Unit
) {
    fun t(en: String, hi: String) = if (hindi) hi else en
    val bottomSpace = mitraButtonDiameter() + 24.dp +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(Modifier.fillMaxSize().background(schemePageBrush()).imePadding()) {
        SchemePageHeader(t("My Profile", "मेरी प्रोफ़ाइल"), "", hindi, onBack)
        LazyColumn(
            Modifier.fillMaxSize().testTag("profile_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomSpace),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { ProfileHero(uiState, hindi, onEdit) }
            item {
                ProfileCard(t("Personal Information", "व्यक्तिगत जानकारी"), "profile") {
                    ProfileRow(t("Name", "नाम"), uiState.name, hindi)
                    ProfileDivider()
                    ProfileRow(t("Mobile Number (unverified)", "मोबाइल नंबर (असत्यापित)"), uiState.mobileNumber, hindi)
                    ProfileDivider()
                    ProfileRow(t("Address", "पता"), uiState.address, hindi)
                }
            }
            item {
                SchemeSourceCard(t("Household Details", "परिवार का विवरण"),
                    t("Manage family members and household information", "परिवार के सदस्य और घर की जानकारी"),
                    "home", onHouseholdClick)
            }
            item {
                ProfileCard(t("Preferences & Support", "सेटिंग्स और सहायता"), "settings") {
                    val options = listOf(
                        Triple(ProfileAction.LANGUAGE, t("Language Preferences", "भाषा चुनें"), "language"),
                        Triple(ProfileAction.SUPPORT, t("Help & Support", "सहायता"), "help"),
                        Triple(ProfileAction.PRIVACY, t("Privacy & Security", "गोपनीयता और सुरक्षा"), "shield"),
                        Triple(ProfileAction.ABOUT, t("About JanSahayak", "जनसहायक के बारे में"), "info")
                    )
                    options.forEachIndexed { index, (action, title, icon) ->
                        ProfileOption(title, icon, if (action == ProfileAction.LANGUAGE)
                            if (hindi) "हिन्दी" else uiState.language else null) { onAction(action) }
                        if (index < options.lastIndex) ProfileDivider()
                    }
                }
            }
        }
    }
}
