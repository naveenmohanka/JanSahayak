package com.kiit.jansahayak.features.prescreen

import com.kiit.jansahayak.data.remote.dto.BiharPrescreenRuleDto
import com.kiit.jansahayak.data.remote.dto.BiharPrescreenRequestDto

internal fun needsConsent(rule: BiharPrescreenRuleDto): Boolean =
    rule.fields.orEmpty().any { it.sensitivity != "ordinary" }

internal fun buildPrescreenRequest(
    rule: BiharPrescreenRuleDto, answers: Map<String, String>, consent: Boolean
): BiharPrescreenRequestDto {
    require(rule.enabled)
    require(!needsConsent(rule) || consent)
    val profile = mutableMapOf<String, Any>()
    for (field in rule.fields.orEmpty().filter { it.automatic }) {
        val raw = answers[field.key]?.trim().orEmpty()
        if (raw.isEmpty()) continue
        profile[field.key] = when (field.type) {
            "boolean" -> when (raw) {
                "true" -> true
                "false" -> false
                else -> throw IllegalArgumentException("Invalid answer")
            }
            "enum" -> raw.also { require(it in field.options.orEmpty()) }
            "number" -> {
                val number = raw.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number")
                val bounds = field.bounds ?: throw IllegalArgumentException("Missing input limits")
                require(number.isFinite() && number in bounds.minimum..bounds.maximum)
                require(!bounds.integerOnly || number % 1.0 == 0.0)
                number
            }
            "string" -> raw.also { require(it.length <= 200) }
            else -> throw IllegalArgumentException("Unsupported answer")
        }
    }
    return BiharPrescreenRequestDto(profile, consent)
}

internal fun statusLabel(status: String?, hindi: Boolean): String = when (status) {
    "POTENTIAL_MATCH" -> if (hindi) "संभावित मेल" else "Potential match"
    "MANUAL_REVIEW" -> if (hindi) "विभाग से पुष्टि आवश्यक" else "Department review required"
    "MORE_INFORMATION_REQUIRED" -> if (hindi) "और जानकारी आवश्यक" else "More information required"
    "DOES_NOT_MATCH" -> if (hindi) "इन प्रकाशित शर्तों से मेल नहीं" else "Does not match these represented conditions"
    else -> if (hindi) "पुष्टि नहीं हुई" else "Not confirmed"
}
