package com.kiit.jansahayak.features.eligibility.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import com.kiit.jansahayak.ui.theme.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kiit.jansahayak.data.remote.dto.FarmerProfileDto

/** Only answers explicitly selected by the farmer are stored or transmitted. */
@Composable
fun FarmerProfileEditor(
    profile: FarmerProfileDto,
    onChange: (FarmerProfileDto) -> Unit,
    enabled: Boolean,
    isHindi: Boolean
) {
    fun label(english: String, hindi: String) = if (isHindi) hindi else english
    var landExpanded by rememberSaveable { mutableStateOf(false) }
    var cropExpanded by rememberSaveable { mutableStateOf(false) }

    Text(label(
        "Answer only what you know. If you are unsure whether a specific scheme exclusion applies, choose Not sure. Your answers are sent to the scheme backend and used in Mitra for this search. They are saved on this device when you discover schemes.",
        "केवल वही जानकारी दें जो आपको पता हो। किसी नियम के बारे में संदेह हो तो पता नहीं चुनें। योजना खोजने और मित्र से पूछने के लिए ये उत्तर सर्वर पर भेजे जाएँगे। योजना खोजने पर उत्तर इस फ़ोन पर सहेजे जाएँगे।"
    ), style = MaterialTheme.typography.bodySmall)

    TextButton(onClick = { landExpanded = !landExpanded }) {
        Text(label("PM-KISAN: land and family", "पीएम-किसान: भूमि और परिवार") +
                if (landExpanded) " −" else " +")
    }
    if (landExpanded) {
        Text(label("For these questions, use the family definition in the scheme rules (husband, wife and minor children).",
            "इन सवालों के लिए योजना की परिवार की परिभाषा (पति, पत्नी और नाबालिग बच्चे) देखें।"),
            style = MaterialTheme.typography.bodySmall)
        FarmerAnswer(label("Does the farmer family own cultivable land under the scheme rules?", "क्या किसान परिवार योजना के नियमों के अनुसार खेती योग्य भूमि का मालिक है?"), profile.familyHasCultivableLand, enabled, isHindi) { onChange(profile.copy(familyHasCultivableLand = it)) }
        FarmerAnswer(label("Is the landholder an institution rather than an individual farmer family?", "क्या भूमि का मालिक किसान परिवार के बजाय कोई संस्था है?"), profile.familyIsInstitutionalLandholder, enabled, isHindi) { onChange(profile.copy(familyIsInstitutionalLandholder = it)) }
        FarmerAnswer(label("Does the family have a current or former constitutional post holder?", "क्या परिवार में कोई वर्तमान या पूर्व संवैधानिक पदधारक है?"), profile.familyHasConstitutionalPostHolder, enabled, isHindi) { onChange(profile.copy(familyHasConstitutionalPostHolder = it)) }
        FarmerAnswer(label("Does any family member hold or previously hold an elected office excluded by the scheme (minister, MP, MLA, mayor or district panchayat chairperson)?", "क्या परिवार में कोई वर्तमान या पूर्व मंत्री, सांसद, विधायक, महापौर या जिला पंचायत अध्यक्ष है?"), profile.familyHasExcludedElectedOfficeHolder, enabled, isHindi) { onChange(profile.copy(familyHasExcludedElectedOfficeHolder = it)) }
        FarmerAnswer(label("Does the government/public sector employment exclusion apply? Check the scheme exceptions for MTS, Class IV and Group D.", "क्या सरकारी या सार्वजनिक क्षेत्र की नौकरी से जुड़ी अपात्रता लागू है? एमटीएस, चतुर्थ श्रेणी और समूह डी के अपवाद देखें।"), profile.familyHasExcludedGovernmentEmployee, enabled, isHindi) { onChange(profile.copy(familyHasExcludedGovernmentEmployee = it)) }
        FarmerAnswer(label("Does the pensioner exclusion apply (including the specified ₹10,000/month threshold and employee-category exceptions)?", "क्या पेंशन से जुड़ी अपात्रता लागू है? ₹10,000 मासिक की सीमा और कर्मचारी वर्ग के अपवाद देखें।"), profile.familyHasExcludedPensioner, enabled, isHindi) { onChange(profile.copy(familyHasExcludedPensioner = it)) }
        FarmerAnswer(label("Did a family member pay income tax in the last assessment year?", "क्या परिवार के किसी सदस्य ने पिछले निर्धारण वर्ष में आयकर दिया था?"), profile.familyHasIncomeTaxPayer, enabled, isHindi) { onChange(profile.copy(familyHasIncomeTaxPayer = it)) }
        FarmerAnswer(label("Is any family member a registered practicing professional covered by the exclusion?", "क्या परिवार का कोई सदस्य संबंधित नियम के तहत पंजीकृत और कार्यरत पेशेवर है?"), profile.familyHasPracticingRegisteredProfessional, enabled, isHindi) { onChange(profile.copy(familyHasPracticingRegisteredProfessional = it)) }
        FarmerAnswer(label("Does the NRI exclusion for new landholding farmer beneficiaries apply?", "क्या नए भूमिधारक लाभार्थियों के लिए एनआरआई अपात्रता लागू है?"), profile.familyIsNriNewBeneficiary, enabled, isHindi) { onChange(profile.copy(familyIsNriNewBeneficiary = it)) }
    }

    TextButton(onClick = { cropExpanded = !cropExpanded }) {
        Text(label("PMFBY: crop and insurance", "पीएमएफबीवाई: फसल और बीमा") +
                if (cropExpanded) " −" else " +")
    }
    if (cropExpanded) {
        FarmerTextField(label("Crop", "फसल"), profile.crop, enabled) { onChange(profile.copy(crop = it)) }
        FarmerChoice(label("Season", "मौसम"), profile.season,
            listOf("kharif" to label("Kharif", "खरीफ"), "rabi" to label("Rabi", "रबी"), "other" to label("Other", "अन्य")),
            enabled, isHindi) { onChange(profile.copy(season = it)) }
        FarmerTextField(label("Crop year (as in the notification)", "फसल वर्ष (अधिसूचना के अनुसार)"), profile.cropYear, enabled) {
            onChange(profile.copy(cropYear = it))
        }
        FarmerTextField(label("Insurance unit (if known)", "बीमा इकाई (यदि पता हो)"), profile.insuranceUnit, enabled) {
            onChange(profile.copy(insuranceUnit = it))
        }
        FarmerChoice(label("Cultivation type", "खेती का प्रकार"), profile.cultivationType,
            listOf("owner" to label("Owner", "मालिक"), "tenant" to label("Tenant", "किरायेदार"),
                "sharecropper" to label("Sharecropper", "बटाईदार"), "other" to label("Other", "अन्य")),
            enabled, isHindi) { onChange(profile.copy(cultivationType = it)) }
        FarmerAnswer(label("Is your crop notified for this season and year?", "क्या आपकी फसल इस मौसम और वर्ष के लिए अधिसूचित है?"), profile.farmerGrowsNotifiedCrop, enabled, isHindi) { onChange(profile.copy(farmerGrowsNotifiedCrop = it)) }
        FarmerAnswer(label("Is your cultivated area notified for this crop and season?", "क्या आपकी खेती का क्षेत्र इस फसल और मौसम के लिए अधिसूचित है?"), profile.farmIsInNotifiedArea, enabled, isHindi) { onChange(profile.copy(farmIsInNotifiedArea = it)) }
        FarmerAnswer(label("Do you have an insurable interest in the crop under the scheme rules?", "क्या योजना के नियमों के अनुसार फसल में आपका बीमा योग्य हित है?"), profile.farmerHasInsurableInterest, enabled, isHindi) { onChange(profile.copy(farmerHasInsurableInterest = it)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FarmerAnswer(
    question: String, value: Boolean?, enabled: Boolean, isHindi: Boolean,
    onChange: (Boolean?) -> Unit
) {
    Text(question, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val options: List<Pair<Boolean?, String>> = listOf(
            true to (if (isHindi) "हाँ" else "Yes"),
            false to (if (isHindi) "नहीं" else "No"),
            null to (if (isHindi) "पता नहीं" else "Not sure")
        )
        options.forEach { (answer, text) ->
            FilterChip(
                selected = value == answer,
                onClick = { onChange(answer) },
                label = { Text(text) },
                enabled = enabled,
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = HomeNavMint,
                    selectedLabelColor = CivicDeep)
            )
        }
    }
}

@Composable
private fun FarmerTextField(label: String, value: String?, enabled: Boolean, onChange: (String?) -> Unit) {
    OutlinedTextField(
        value = value.orEmpty(),
        onValueChange = { onChange(it.takeIf(String::isNotBlank)) },
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CivicGreen, unfocusedBorderColor = CivicLine),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    )
}

@Composable
private fun FarmerChoice(
    label: String, value: String?, choices: List<Pair<String, String>>,
    enabled: Boolean, isHindi: Boolean, onChange: (String?) -> Unit
) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
    val options: List<Pair<String?, String>> = choices + (null to (if (isHindi) "पता नहीं" else "Not sure"))
    Column(Modifier.selectableGroup()) {
        options.forEach { (key, text) ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .selectable(selected = value == key, enabled = enabled, role = Role.RadioButton,
                    onClick = { onChange(key) }), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RadioButton(selected = value == key, onClick = null, enabled = enabled)
                Text(text)
            }
        }
    }
}
