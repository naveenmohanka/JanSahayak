package com.kiit.jansahayak.features.mitra.workspace

import com.google.gson.annotations.SerializedName

data class WorkspaceMember(val label: String, val need: String, val profile: Map<String, Any> = emptyMap())
data class WorkspaceRequest(val state: String, val district: String?, val members: List<WorkspaceMember>)
data class WorkspaceResponse(val members: List<MemberPlan>)
data class MemberPlan(val label: String, val cards: List<ActionCard>)
data class ActionCard(
    val id: String, val name: String, val outcome: String, val missing: List<String>,
    val benefits: List<String>, val documents: List<String>, val steps: List<String>,
    val source: String, val checked: String?, val window: String, val application: String?
)
data class FamilyInput(val label: String, val need: String = "", val age: String = "", val income: String = "") {
    fun member(): WorkspaceMember {
        val profile = buildMap<String, Any> {
            age.toIntOrNull()?.takeIf { it in 0..120 }?.let { put("age", it) }
            income.toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..1e15 }?.let { put("annual_family_income", it) }
        }
        return WorkspaceMember(label.trim(), need.trim(), profile)
    }
    fun valid() = label.isNotBlank() && need.trim().length >= 2 &&
        (age.isBlank() || age.toIntOrNull()?.let { it in 0..120 } == true) &&
        (income.isBlank() || income.toDoubleOrNull()?.let { it.isFinite() && it in 0.0..1e15 } == true)
}

data class SavedTask(val member: String, val card: ActionCard, val stage: Int = 0)
data class WorkspaceMemory(val tasks: List<SavedTask> = emptyList(), val conversation: List<String> = emptyList())
