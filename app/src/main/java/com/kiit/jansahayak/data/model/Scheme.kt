
package com.kiit.jansahayak.data.model

data class Scheme(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val benefits: String,
    val eligibility: List<String>,
    val requiredDocuments: List<String>,
    val state: String = "All India",
    val officialUrl: String = "",
    val applyMode: String = "Online"
)
