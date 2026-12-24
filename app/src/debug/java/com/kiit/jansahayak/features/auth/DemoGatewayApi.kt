package com.kiit.jansahayak.features.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

data class QueuedDemoSms(val id: String, val phone: String, val text: String)

/** Gateway operator API. The secret stays in memory; never store or log it. */
internal object DemoGatewayApi {
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build()
    private const val base = "https://jansahayak-backend-bxv9.onrender.com/demo-auth/"

    suspend fun next(secret: String): QueuedDemoSms? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(base + "gateway/next")
            .header("X-Gateway-Secret", secret).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Gateway request failed (HTTP ${response.code})")
            val json = JSONObject(response.body?.string() ?: "{}")
            if (json.isNull("message")) null
            else json.getJSONObject("message").let {
                QueuedDemoSms(it.getString("message_id"), it.getString("phone"), it.getString("text"))
            }
        }
    }

    suspend fun acknowledge(secret: String, id: String) = withContext(Dispatchers.IO) {
        val body = JSONObject().put("message_id", id).toString()
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(base + "gateway/ack")
            .header("X-Gateway-Secret", secret).post(body).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Acknowledgment failed (HTTP ${response.code})")
        }
    }
}
