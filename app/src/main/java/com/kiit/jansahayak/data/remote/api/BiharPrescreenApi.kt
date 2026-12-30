package com.kiit.jansahayak.data.remote.api

import com.kiit.jansahayak.data.remote.dto.BiharPrescreenRequestDto
import com.kiit.jansahayak.data.remote.dto.BiharPrescreenResultDto
import com.kiit.jansahayak.data.remote.dto.BiharPrescreenRuleDto
import com.kiit.jansahayak.data.remote.dto.BiharPrescreenRulesDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface BiharPrescreenApi {
    @GET("v2/eligibility-prescreen/rules")
    suspend fun rules(): BiharPrescreenRulesDto

    @GET("v2/eligibility-prescreen/rules/{ruleId}")
    suspend fun detail(@Path("ruleId") ruleId: String): BiharPrescreenRuleDto

    @POST("v2/eligibility-prescreen/rules/{ruleId}/evaluate")
    suspend fun evaluate(
        @Path("ruleId") ruleId: String,
        @Body request: BiharPrescreenRequestDto
    ): BiharPrescreenResultDto
}
