package com.kiit.jansahayak.data.remote.dto

import com.google.gson.annotations.SerializedName

/** null is unknown; false is an explicit answer. Do not infer answers from demographics. */
data class FarmerProfileDto(
    @SerializedName("state") val state: String? = null,
    @SerializedName("district") val district: String? = null,
    @SerializedName("family_has_cultivable_land") val familyHasCultivableLand: Boolean? = null,
    @SerializedName("family_is_institutional_landholder") val familyIsInstitutionalLandholder: Boolean? = null,
    @SerializedName("family_has_constitutional_post_holder") val familyHasConstitutionalPostHolder: Boolean? = null,
    @SerializedName("family_has_excluded_elected_office_holder") val familyHasExcludedElectedOfficeHolder: Boolean? = null,
    @SerializedName("family_has_excluded_government_employee") val familyHasExcludedGovernmentEmployee: Boolean? = null,
    @SerializedName("family_has_excluded_pensioner") val familyHasExcludedPensioner: Boolean? = null,
    @SerializedName("family_has_income_tax_payer") val familyHasIncomeTaxPayer: Boolean? = null,
    @SerializedName("family_has_practicing_registered_professional") val familyHasPracticingRegisteredProfessional: Boolean? = null,
    @SerializedName("family_is_nri_new_beneficiary") val familyIsNriNewBeneficiary: Boolean? = null,
    @SerializedName("farmer_grows_notified_crop") val farmerGrowsNotifiedCrop: Boolean? = null,
    @SerializedName("farm_is_in_notified_area") val farmIsInNotifiedArea: Boolean? = null,
    @SerializedName("farmer_has_insurable_interest") val farmerHasInsurableInterest: Boolean? = null,
    @SerializedName("crop") val crop: String? = null,
    @SerializedName("season") val season: String? = null,
    @SerializedName("crop_year") val cropYear: String? = null,
    @SerializedName("insurance_unit") val insuranceUnit: String? = null,
    @SerializedName("cultivation_type") val cultivationType: String? = null
)
