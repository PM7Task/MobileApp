package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal enum class EvaluationStatus(val wireName: String) {
    Draft("draft"), Submitted("submitted"), Locked("locked"),
}

internal enum class EvaluationDecision(val wireName: String) {
    Advance("advance"), Hold("hold"), Reject("reject"),
}

internal data class EvaluationDraft(val scores: Map<UUID, Int> = emptyMap(), val comment: String? = null) {
    val valid: Boolean get() = scores.size <= 30 && scores.all { (id, score) -> id != UUID(0, 0) && score in 1..5 } &&
        (comment == null || comment.length <= 2000 && '\u0000' !in comment)

    fun complete(criteria: Set<UUID>): Boolean = criteria.isNotEmpty() && scores.keys == criteria && !comment.isNullOrBlank()
}

internal data class InterviewEvaluation(
    val id: UUID,
    val interviewId: UUID,
    val membershipId: UUID,
    val draft: EvaluationDraft,
    val status: EvaluationStatus,
    val version: Int,
)

internal data class EvaluationOutcome(
    val decision: EvaluationDecision,
    val reason: String,
    val overrideReason: String?,
    val missingMemberships: List<UUID>,
    val closedAt: Instant,
)

internal data class EvaluationClosure(val decision: EvaluationDecision, val reason: String, val overrideReason: String? = null) {
    val valid: Boolean get() = reason.isNotBlank() && reason.isEvaluationReason() &&
        (overrideReason == null || overrideReason.isNotBlank() && overrideReason.isEvaluationReason())
}

internal fun String.isEvaluationReason(): Boolean = length <= 2000 && '\u0000' !in this

internal data class EvaluationRound(
    val interviewId: UUID,
    val planVersion: Int?,
    val version: Int,
    val outcome: EvaluationOutcome?,
    val items: List<InterviewEvaluation>,
)
