package com.kiit.jansahayak.features.documents

import java.text.Normalizer
import java.util.Locale

internal data class DocumentNeed(
    val name: String,
    val mandatory: Boolean? = null,
    val note: String? = null
)

internal enum class ScanState { READING, SUGGESTION, UNCLEAR, AMBIGUOUS, UNLISTED, ERROR }

// Only the outcome and public checklist position may leave the reader.
internal data class ScanResult(val state: ScanState, val position: Int? = null)

private fun words(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKC)
    .lowercase(Locale.ROOT)
    .replace(Regex("[^\\p{L}\\p{M}]+"), " ").trim()

private fun String.containsTerm(term: String) = " $this ".contains(" $term ")

private class Kind(requirements: String, headings: String = requirements) {
    private val labels = requirements.split('|').map(::words)
    private val titles = headings.split('|').map(::words)
    fun fits(label: String) = labels.any { label.containsTerm(it) }
    fun detected(header: String) = titles.any { header.containsTerm(it) }
}

// Look for document titles and issuing bodies. Personal identifiers are never matching signals.
private val kinds = listOf(
    Kind("aadhaar|aadhar|आधार", "unique identification authority of india|भारतीय विशिष्ट पहचान प्राधिकरण|" +
        "आधार कार्ड|aadhaar card|mera aadhaar meri pehchan|मेरा आधार मेरी पहचान"),
    Kind("bank passbook|bank account|savings account|bank or post office|jan dhan account|बैंक खाता|पासबुक",
        "passbook|pass book|पासबुक|पास बुक|savings bank account|बचत खाता"),
    Kind("land ownership|land possession|land record|भूमि स्वामित्व|जमाबंदी",
        "land ownership|land possession certificate|record of rights|खतियान|जमाबंदी|भूमि स्वामित्व|खसरा खतौनी"),
    Kind("tenant|sharecropper|tenancy|बटाईदार",
        "tenancy agreement|lease agreement|sharecropper agreement|बटाईदार प्रमाण पत्र"),
    Kind("sowing certificate|intent to sow|बुवाई प्रमाण पत्र"),
    Kind("ration card|राशन कार्ड|खाद्य सुरक्षा कार्ड"),
    Kind("income certificate|आय प्रमाण पत्र|आय प्रमाणपत्र"),
    Kind("caste certificate|जाति प्रमाण पत्र|जाति प्रमाणपत्र"),
    Kind("domicile certificate|residence certificate|निवास प्रमाण पत्र|आवासीय प्रमाण पत्र"),
    Kind("disability certificate|दिव्यांगता प्रमाण पत्र|विकलांगता प्रमाण पत्र"),
    Kind("birth certificate|जन्म प्रमाण पत्र|जन्म प्रमाणपत्र"),
    Kind("death certificate|मृत्यु प्रमाण पत्र|मृत्यु प्रमाणपत्र"),
    Kind("mark sheet|marksheet|statement of marks|अंक पत्र|अंकपत्र|अंक तालिका"),
    Kind("mcp|rchi|mother and child protection card|मातृ एवं बाल सुरक्षा कार्ड",
        "mother and child protection card|mcp card|rchi card|मातृ एवं बाल सुरक्षा कार्ड"),
    Kind("kyc application form|know your customer application form|केवाईसी आवेदन पत्र"),
    Kind("apy registration form|atal pension yojana registration form|अटल पेंशन योजना पंजीकरण"),
    Kind("deprivation declaration|वंचना घोषणा"),
    Kind("voter id|elector photo identity card|मतदाता पहचान पत्र"),
    Kind("pan card|permanent account number card|स्थायी लेखा संख्या कार्ड")
)

internal fun matchDocument(readings: List<String>, needs: List<DocumentNeed>): ScanResult {
    val titles = readings.map { value ->
        value.lineSequence().filter { it.isNotBlank() }.take(7)
            .joinToString(" ").take(500).let(::words)
    }
    if (titles.none { it.length >= 6 }) return ScanResult(ScanState.UNCLEAR)
    val found = kinds.filter { kind -> titles.any(kind::detected) }
    if (found.size > 1) return ScanResult(ScanState.AMBIGUOUS)
    val kind = found.singleOrNull() ?: return ScanResult(ScanState.UNCLEAR)
    val indexes = needs.indices.filter {
        val label = words(needs[it].name).replace("aadhaar seeded ", "").replace("aadhar seeded ", "")
        kind.fits(label)
    }
    return when (indexes.size) {
        0 -> ScanResult(ScanState.UNLISTED)
        1 -> ScanResult(ScanState.SUGGESTION, indexes.single())
        else -> ScanResult(ScanState.AMBIGUOUS)
    }
}
