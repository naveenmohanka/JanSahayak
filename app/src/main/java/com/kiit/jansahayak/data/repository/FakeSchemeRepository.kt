
package com.kiit.jansahayak.data.repository

import com.kiit.jansahayak.data.model.Scheme

class FakeSchemeRepository : SchemeRepository {

    override suspend fun getSchemes(): List<Scheme> {
        return listOf(
            Scheme(
                id = "1",
                name = "PM-KISAN",
                category = "Agriculture",
                description = "Financial support for eligible farmer families.",
                benefits = "₹6,000 per year in three installments.",
                eligibility = listOf("Eligible landholding farmer families"),
                requiredDocuments = listOf("Aadhaar", "Land Records")
            ),
            Scheme(
                id = "2",
                name = "National Scholarship Portal",
                category = "Education",
                description = "A platform for various government scholarships.",
                benefits = "Scholarship assistance as per scheme.",
                eligibility = listOf("Students meeting specific scheme criteria"),
                requiredDocuments = listOf("Aadhaar", "Academic Records")
            ),
            Scheme(
                id = "3",
                name = "Ayushman Bharat PM-JAY",
                category = "Healthcare",
                description = "Health coverage for eligible beneficiaries.",
                benefits = "Health cover as per scheme provisions.",
                eligibility = listOf("Eligible beneficiary households"),
                requiredDocuments = listOf("Identity Proof")
            ),
            Scheme(
                id = "4",
                name = "PM Awas Yojana",
                category = "Housing",
                description = "Housing assistance for eligible households.",
                benefits = "Housing assistance as per applicable guidelines.",
                eligibility = listOf("Criteria depend on scheme category"),
                requiredDocuments = listOf("Identity Proof", "Address Proof")
            ),
            Scheme(
                id = "5",
                name = "PM Kaushal Vikas Yojana",
                category = "Employment",
                description = "Skill development and training opportunities.",
                benefits = "Skill training under available programs.",
                eligibility = listOf("As per training program requirements"),
                requiredDocuments = listOf("Identity Proof")
            ),
            Scheme(
                id = "6",
                name = "PM Fasal Bima Yojana",
                category = "Agriculture",
                description = "Crop insurance support for eligible farmers.",
                benefits = "Insurance protection as per scheme rules.",
                eligibility = listOf("Eligible farmers and notified crops"),
                requiredDocuments = listOf("Aadhaar", "Land Records")
            )
        )
    }
}
