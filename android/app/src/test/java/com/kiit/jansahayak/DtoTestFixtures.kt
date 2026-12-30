package com.kiit.jansahayak

internal fun responseJson(condition: Boolean, emptyLists: Boolean = false): String {
        val conditionJson = if (condition) """[{"field":"income","description":"Income condition","status":"MET"}]""" else "[]"
        val benefits = if (emptyLists) "[]" else "[\"Income support paid by DBT\"]"
        val documents = if (emptyLists) "[]" else "[\"Aadhaar\"]"
        return """{"total_schemes_found":1,"recommendations":[{"scheme_id":"PM-KISAN-001","name":"Pradhan Mantri Kisan Samman Nidhi (PM-KISAN)","government_level":"central","description":"Income support for eligible farmer families.","benefits":$benefits,"issue_categories":["agriculture"],"required_documents":$documents,"official_source":"https://pmkisan.gov.in/","last_verified":"2026-12-14","status":"active","eligibility_status":"UNKNOWN","condition_results":$conditionJson,"final_government_decision":"Final approval is determined by the concerned government authority, not by JanSahayak."}]}"""
    }
