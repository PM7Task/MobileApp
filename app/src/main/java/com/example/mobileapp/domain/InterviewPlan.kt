package com.example.mobileapp.domain

import java.util.UUID

internal val UserRole.canReadInterviewPlan: Boolean
    get() = this == UserRole.Hr || this == UserRole.HiringManager || this == UserRole.Interviewer

internal data class InterviewPlan(
    val interviewId: UUID,
    val interviewVersion: Int,
    val planVersion: Int?,
    val draft: InterviewPlanDraft,
)

internal data class InterviewCriterion(val id: UUID, val name: String, val membershipIds: Set<UUID>)

internal data class InterviewPlanDraft(val questions: List<String>, val criteria: List<InterviewCriterion>) {
    fun isValid(panel: List<UUID>): Boolean =
        questions.size <= 50 && questions.all { it.isNotBlank() && it.length <= 1000 && '\u0000' !in it } &&
            criteria.size <= 30 && criteria.distinctBy(InterviewCriterion::id).size == criteria.size &&
            criteria.distinctBy { it.name.trim().uppercase() }.size == criteria.size &&
            criteria.all { criterion ->
                criterion.id != UUID(0, 0) && criterion.name.isNotBlank() && criterion.name.length <= 160 &&
                    '\u0000' !in criterion.name && criterion.membershipIds.size in 1..10 &&
                    UUID(0, 0) !in criterion.membershipIds && panel.containsAll(criterion.membershipIds)
            }

    fun normalized() = copy(questions = questions.map(String::trim), criteria = criteria.map { it.copy(name = it.name.trim()) })
}
