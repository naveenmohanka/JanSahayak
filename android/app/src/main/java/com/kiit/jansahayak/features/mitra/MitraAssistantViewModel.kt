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
import kotlinx.coroutines.withTimeoutOrNull

class MitraAssistantViewModel(
    private val api: MitraAssistantApi = RetrofitClient.mitraAssistantApi,
    private val discovery: SchemeDiscoveryRepository = AppContainer.schemeDiscoveryRepository
) : ViewModel() {
    private val mutable = MutableStateFlow(AssistantState())
    val state = mutable.asStateFlow()

    fun setInput(value: String) {
        if (!mutable.value.busy) mutable.update { it.copy(input = value.take(2000), retryIntake = false) }
    }

    fun addVoice(text: String) = setInput(listOf(mutable.value.input.trim(), text.trim())
        .filter { it.isNotEmpty() }.joinToString(" "))

    fun edit(draft: AssistantDraft) {
        if (!mutable.value.busy) mutable.update { it.copy(draft = draft, retryIntake = false, results = null, guide = null, focus = emptyList(), error = null, messages = emptyList(), input = "") }
    }

    fun restoreMemory(lines: List<String>) {
        if (mutable.value.busy) return
        val messages = lines.takeLast(10).mapNotNull { line ->
            val role = line.substringBefore(": ")
            if (role !in setOf("user", "assistant")) null
            else MitraMessage(role, line.substringAfter(": ").take(2000))
        }
        mutable.value = AssistantState(messages = messages)
    }

    fun reset() {
        if (!mutable.value.busy) mutable.value = AssistantState()
    }

    // Re-submit only on explicit request and keep a single copy of the failed turn.
    fun retryIntake(hi: Boolean) {
        val prior = mutable.value
        if (!prior.retryIntake || prior.busy || prior.input.isNotEmpty()) return
        val last = prior.messages.takeLast(2)
        if (last.size != 2 || last.first().role != "user" || last.last().role != "assistant") return
        mutable.value = prior.copy(input = last.first().content, messages = prior.messages.dropLast(2),
            guided = false, retryIntake = false)
        send(hi)
    }

    fun send(hi: Boolean) {
        val current = mutable.value
        val message = current.input.trim()
        if (current.busy || message.isEmpty()) return
        if (!current.results.isNullOrEmpty()) {
            guide(hi, "auto", message)
            return
        }
        mutable.value = current.copy(input = "", retryIntake = false, busy = true, error = null, results = null,
            messages = current.messages + MitraMessage("user", message))
        viewModelScope.launch {
            try {
                val turn = AssistantTurn(message, current.draft, if (hi) "hi" else "en", current.messages.takeLast(10))
                val answer = if (current.guided) null else try {
                    withTimeoutOrNull(35_000L) { api.interpret(turn) }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { null }
                val fallback = answer == null
                // The first unavailable AI turn asks an explicit question rather than guessing from free text.
                val draft = answer?.draft ?: if (current.guided) guidedIntake(current.draft, message) else current.draft
                val reply = if (fallback && !current.guided) {
                    (if (hi) "AI अभी उपलब्ध नहीं है। मैं चरणबद्ध तरीके से मदद करूँगा। " else
                        "AI intake is unavailable. I can still guide you step by step. ") + assistantQuestion(draft, hi)
                } else assistantQuestion(draft, hi)
                mutable.update { it.copy(draft = draft, guided = fallback, retryIntake = fallback && !current.guided,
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
        mutable.value = current.copy(busy = true, error = null, results = null, guide = null, focus = emptyList())
        viewModelScope.launch {
            try {
                when (val result = withTimeoutOrNull(45_000L) { discovery.discoverSchemes(request) }) {
                    is SchemeDiscoveryResult.Success -> {
                        val reply = if (result.schemes.isEmpty()) {
                            if (hi) "इस खोज में कोई योजना नहीं मिली। जानकारी बदलकर फिर खोजें।" else
                                "No schemes were returned for this search. You can edit the details and try again."
                        } else {
                            if (hi) "${result.schemes.size} योजनाएँ मिलीं। तुलना करें या योजना का नंबर बताकर आवेदन के चरण पूछें।" else
                                "I found ${result.schemes.size} schemes. Compare them or ask how to apply using a scheme number."
                        }
                        mutable.update { it.copy(results = orderMatches(result.schemes),
                            messages = it.messages + MitraMessage("assistant", reply)) }
                    }
                    else -> failure(hi)
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { failure(hi) }
            finally { mutable.update { it.copy(busy = false) } }
        }
    }

    fun guide(hi: Boolean, action: String, message: String, selected: List<String> = emptyList()) {
        val current = mutable.value
        val request = current.guideRequest(hi, action, message, selected) ?: return
        mutable.value = current.copy(
            busy = true, error = null, input = if (action == "auto") "" else current.input,
            messages = current.messages + MitraMessage("user", message)
        )
        viewModelScope.launch {
            try {
                val answer = api.guide(request)
                require(answer.validFor(request))
                mutable.update {
                    it.copy(guide = answer, focus = answer.items.map { item -> item.id },
                        messages = it.messages + MitraMessage("assistant", answer.reply))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val changed = (error as? retrofit2.HttpException)?.code() == 409
                val explanation = if (changed) {
                    if (hi) "सूची बदल गई। जानकारी जाँचकर फिर खोजें।" else
                        "Results changed. Review your details and search again."
                } else if (hi) "जवाब नहीं मिला। फिर कोशिश करें।" else
                    "I couldn't check those details. Please try again."
                mutable.update {
                    it.copy(guide = null, error = explanation,
                        results = if (changed) null else current.results,
                        focus = if (changed) emptyList() else current.focus,
                        input = if (action == "auto" && !changed) message else current.input)
                }
            } finally {
                mutable.update { it.copy(busy = false) }
            }
        }
    }

    private fun failure(hi: Boolean) {
        mutable.update { it.copy(error = if (hi) "खोज पूरी नहीं हुई। फिर प्रयास करें।" else "Search could not be completed. Please try again.") }
    }
}
