package com.kiit.jansahayak.features.schemes

import java.util.Locale

/** Translate known display labels only; never change the API value or filter key. */
internal fun schemeCategoryText(value: String, hindi: Boolean): String {
    if (!hindi) return value
    return value.split(",").joinToString(", ") { category ->
        val label = category.trim()
        when (label.lowercase(Locale.ROOT).replace('_', ' ')) {
            "all" -> "सभी"
            "agriculture", "farming" -> "कृषि"
            "health", "healthcare", "medical" -> "स्वास्थ्य"
            "education", "scholarship" -> "शिक्षा"
            "housing" -> "आवास"
            "pension" -> "पेंशन"
            "employment" -> "रोज़गार"
            "social welfare", "social security" -> "सामाजिक कल्याण"
            "finance", "financial assistance" -> "वित्तीय सहायता"
            "women", "women welfare" -> "महिला कल्याण"
            "disability" -> "दिव्यांगजन सहायता"
            else -> label
        }
    }
}

internal fun eligibilityFieldLabel(name: String, hindi: Boolean): String {
    val fallback = name.replace('_', ' ').replaceFirstChar { it.uppercase() }
    if (!hindi) return fallback
    return when (name) {
        "age" -> "उम्र"
        "gender" -> "लिंग"
        "monthly_income" -> "मासिक आय"
        "annual_family_income" -> "वार्षिक पारिवारिक आय"
        "residence_type" -> "निवास का प्रकार"
        "state" -> "राज्य"
        "district" -> "जिला"
        "occupation" -> "व्यवसाय"
        "family_has_cultivable_land" -> "परिवार के पास खेती योग्य भूमि है"
        "family_is_institutional_landholder" -> "संस्थागत भूमिधारक"
        "family_has_constitutional_post_holder" -> "परिवार में संवैधानिक पदधारक"
        "family_has_excluded_elected_office_holder" -> "परिवार में अपवर्जित निर्वाचित पदधारक"
        "family_has_excluded_government_employee" -> "सरकारी कर्मचारी से संबंधित अपात्रता"
        "family_has_excluded_pensioner" -> "पेंशन से संबंधित अपात्रता"
        "family_has_income_tax_payer" -> "परिवार में आयकरदाता"
        "family_has_practicing_registered_professional" -> "परिवार में पंजीकृत कार्यरत पेशेवर"
        "family_is_nri_new_beneficiary" -> "नए लाभार्थी पर एनआरआई अपात्रता"
        "farmer_grows_notified_crop" -> "अधिसूचित फसल उगाते हैं"
        "farm_is_in_notified_area" -> "खेत अधिसूचित क्षेत्र में है"
        "farmer_has_insurable_interest" -> "फसल में बीमा योग्य हित"
        else -> fallback
    }
}
