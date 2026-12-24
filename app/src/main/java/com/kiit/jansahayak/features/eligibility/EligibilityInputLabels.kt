package com.kiit.jansahayak.features.eligibility

import java.util.Locale

/** Map only explicit known category aliases; do not infer a person's need. */
internal fun canonicalIssueCategory(value: String): String {
    val trimmed = value.trim()
    return when (trimmed.lowercase(Locale.ROOT)) {
        "agriculture", "farming", "crop insurance", "कृषि", "खेती", "किसान", "फसल बीमा" -> "agriculture"
        else -> trimmed
    }
}

internal fun eligibilityErrorText(message: String?, hindi: Boolean): String? {
    if (!hindi || message == null) return message
    return when (message) {
        "State is required" -> "राज्य भरना आवश्यक है।"
        "District is required" -> "जिला भरना आवश्यक है।"
        "Issue is required" -> "योजना की श्रेणी भरें।"
        "Enter a valid income amount" -> "सही आय राशि दर्ज करें।"
        "Income cannot be negative" -> "आय ऋणात्मक नहीं हो सकती।"
        "Please correct the highlighted fields." -> "कृपया चिह्नित जानकारी ठीक करें।"
        "Saved farmer details could not be loaded. Retry before including farmer information." -> "सहेजी हुई किसान जानकारी लोड नहीं हुई। फिर प्रयास करें।"
        "Could not save farmer details. Please retry." -> "किसान जानकारी सहेजी नहीं गई। फिर प्रयास करें।"
        "Farmer scheme checks require an updated server. Your answers are saved; try again later or turn off farmer information for a general search." -> "किसान जानकारी की जाँच अभी उपलब्ध नहीं है। जवाब सहेजे गए हैं; बाद में प्रयास करें या सामान्य खोज करें।"
        else -> if (message.startsWith("Network error:")) "नेटवर्क उपलब्ध नहीं है। कनेक्शन जाँचें और फिर प्रयास करें।"
            else if (message.startsWith("The server returned HTTP")) "सर्वर में त्रुटि आई है। बाद में प्रयास करें।"
            else "जानकारी प्राप्त नहीं हुई। कृपया दोबारा प्रयास करें।"
    }
}
