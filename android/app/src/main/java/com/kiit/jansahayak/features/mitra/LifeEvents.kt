package com.kiit.jansahayak.features.mitra

import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.data.model.effectiveStatus
import com.kiit.jansahayak.data.model.indiaToday
import java.time.LocalDate

internal enum class LifeEvent(
    val en: String, val hi: String, val need: String, val needHi: String, vararg val terms: String
) {
    COLLEGE("Starting college", "कॉलेज में प्रवेश", "scholarships or college fee support",
        "छात्रवृत्ति या कॉलेज की फीस में मदद", "scholarship", "higher education", "college", "tuition",
        "education loan", "post matric", "post-matric", "छात्रवृत्ति", "उच्च शिक्षा", "कॉलेज"),
    PARENT("Having a baby", "बच्चे का जन्म", "pregnancy or newborn care",
        "गर्भावस्था या नवजात की देखभाल में मदद", "matern", "pregnan", "newborn", "antenatal",
        "janani", "matru", "गर्भ", "मातृत्व", "नवजात", "जननी"),
    JOB("Looking for work", "नौकरी की तलाश", "job training or employment",
        "नौकरी या कौशल प्रशिक्षण में मदद", "employment", "apprentice", "job seeker", "skill development",
        "vocational", "रोजगार", "रोज़गार", "कौशल", "प्रशिक्षण"),
    BUSINESS("Starting a business", "व्यवसाय की शुरुआत", "starting a small business",
        "छोटा व्यवसाय शुरू करने में मदद", "entrepreneur", "startup", "start-up", "self-employment",
        "enterprise", "business loan", "स्वरोजगार", "उद्यम", "व्यवसाय"),
    HOME("Building a home", "घर बनाना", "housing assistance",
        "घर बनाने में सहायता", "housing", "awas", "home loan", "house construction", "आवास", "गृह ऋण"),
    RETIRE("Retirement", "सेवानिवृत्ति", "pension or senior citizen support",
        "पेंशन या वरिष्ठ नागरिक सहायता", "pension", "old age", "senior citizen", "retirement", "पेंशन", "वृद्ध", "वरिष्ठ नागरिक");

    fun label(hindi: Boolean) = if (hindi) hi else en
    fun question(hindi: Boolean) = if (hindi) "मुझे $needHi चाहिए। कौन सी योजनाएँ हैं?"
        else "Which schemes can help me with $need?"

    fun matches(scheme: Scheme): Boolean {
        val topics = listOf(scheme.name, scheme.category, scheme.description, scheme.benefits,
            scheme.issueCategories.joinToString(" ")).joinToString(" ")
        return terms.any { topics.contains(it, ignoreCase = true) }
    }
}

/** Topic suggestions only. No location, identity or eligibility inferred. */
internal fun localMatches(
    schemes: List<Scheme>, event: LifeEvent?, query: String, today: LocalDate = indiaToday()
): List<Scheme> {
    val term = query.trim()
    return schemes.filter {
        it.status == "active" && !it.isPersonalized && it.applicationLifecycle.effectiveStatus(today) != "ARCHIVED" &&
            (event == null || event.matches(it)) && (term.isEmpty() ||
            listOf(it.name, it.description, it.category, it.benefits, it.state).any { part -> part.contains(term, true) })
    }
}
