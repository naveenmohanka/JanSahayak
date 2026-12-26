package com.kiit.jansahayak.features.mitra

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiit.jansahayak.core.di.AppContainer
import com.kiit.jansahayak.data.remote.api.MitraAssistantApi
import com.kiit.jansahayak.data.remote.network.RetrofitClient
import com.kiit.jansahayak.data.repository.SchemeDiscoveryRepository
import com.kiit.jansahayak.data.repository.SchemeDiscoveryResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MitraAssistantViewModel(
    private val api: MitraAssistantApi = RetrofitClient.mitraAssistantApi,
    private val discovery: SchemeDiscoveryRepository = AppContainer.schemeDiscoveryRepository
) : ViewModel() {
    private val mutable = MutableStateFlow(AssistantState())
    val state = mutable.asStateFlow()

    fun setInput(value: String) {
        if (!mutable.value.busy) mutable.update { it.copy(input = value.take(2000)) }
    }

    fun addVoice(text: String) = setInput(listOf(mutable.value.input.trim(), text.trim())
        .filter { it.isNotEmpty() }.joinToString(" "))

    fun edit(draft: AssistantDraft) {
        if (!mutable.value.busy) mutable.update { it.copy(draft = draft, results = null, error = null) }
    }

    fun reset() {
        if (!mutable.value.busy) mutable.value = AssistantState()
    }

    fun send(hi: Boolean) {
        val current = mutable.value
        val message = current.input.trim()
        if (current.busy || message.isEmpty()) return
        mutable.value = current.copy(input = "", busy = true, error = null, results = null,
            messages = current.messages + MitraMessage("user", message))
        viewModelScope.launch {
            try {
                val turn = AssistantTurn(message, current.draft, if (hi) "hi" else "en", current.messages.takeLast(10))
                val answer = if (current.guided) null else try {
                    api.interpret(turn)
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { null }
                val fallback = answer == null
                // The first unavailable AI turn asks an explicit question rather than guessing from free text.
                val draft = answer?.draft ?: if (current.guided) guidedIntake(current.draft, message) else current.draft
                val reply = if (fallback && !current.guided) {
                    (if (hi) "AI अभी उपलब्ध नहीं है। मैं चरणबद्ध तरीके से मदद करूँगा। " else
                        "AI intake is unavailable. I can still guide you step by step. ") + assistantQuestion(draft, hi)
                } else assistantQuestion(draft, hi)
                mutable.update { it.copy(draft = draft, guided = fallback,
                    messages = it.messages + MitraMessage("assistant", reply)) }
            } finally {
                mutable.update { it.copy(busy = false) }
            }
        }
    }

    fun confirm(hi: Boolean) {
        val current = mutable.value
        val request = current.draft.request()
        if (current.busy || request == null) return
        mutable.value = current.copy(busy = true, error = null, results = null)
        viewModelScope.launch {
            try {
                when (val result = discovery.discoverSchemes(request)) {
                    is SchemeDiscoveryResult.Success -> {
                        val reply = if (result.schemes.isEmpty()) {
                            if (hi) "इस खोज में कोई योजना नहीं मिली। जानकारी बदलकर फिर खोजें।" else
                                "No schemes were returned for this search. You can edit the details and try again."
                        } else {
                            if (hi) "मिली हुई योजनाएँ नीचे हैं। अंतिम पात्रता सरकार तय करती है।" else
                                "Here are the schemes returned by the discovery service. The government makes the final eligibility decision."
                        }
                        mutable.update { it.copy(results = result.schemes,
                            messages = it.messages + MitraMessage("assistant", reply)) }
                    }
                    else -> failure(hi)
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { failure(hi) }
            finally { mutable.update { it.copy(busy = false) } }
        }
    }

    private fun failure(hi: Boolean) {
        mutable.update { it.copy(error = if (hi) "खोज पूरी नहीं हुई। फिर प्रयास करें।" else "Search could not be completed. Please try again.") }
    }
}
