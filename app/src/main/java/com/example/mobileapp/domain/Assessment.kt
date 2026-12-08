package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal val UserRole.canReadAssessments: Boolean get() = this == UserRole.Candidate || this == UserRole.Hr || this == UserRole.HiringManager

internal enum class AssessmentStatus(val wireName: String) {
    Assigned("assigned"), Submitted("submitted"), Reviewed("reviewed"), Expired("expired"), Cancelled("cancelled"),
}

internal data class AssessmentSummary(
    val id: UUID, val applicationId: UUID, val title: String, val type: AssessmentType,
    val assignedAt: Instant, val dueAt: Instant, val status: AssessmentStatus, val version: Int, val submittedAt: Instant?,
) {
    fun canSubmit(now: Instant): Boolean = status == AssessmentStatus.Assigned && dueAt > now && version in 1 until Int.MAX_VALUE

    fun canCancel(now: Instant): Boolean = status == AssessmentStatus.Assigned && dueAt > now && version in 1 until Int.MAX_VALUE
}

internal data class AssessmentDetails(
    val summary: AssessmentSummary, val instructions: String, val questions: List<AssessmentQuestion>,
    val staff: StaffAssessmentDetails? = null,
    val answers: List<AssessmentAnswer>? = null,
)

internal data class StaffAssessmentDetails(
    val template: AssessmentTemplateRef, val criteria: List<AssessmentCriterion>, val cancellationReason: String?, val review: AssessmentReview? = null,
)

internal data class AssessmentAnswer(val questionId: UUID, val text: String? = null, val optionIds: Set<UUID> = emptySet()) {
    fun valid(question: AssessmentQuestion): Boolean {
        if (question.id != questionId) return false
        return when (question.type) {
            AssessmentQuestionType.FreeText -> !text.isNullOrBlank() && text.length <= 8000 && '\u0000' !in text && optionIds.isEmpty()
            AssessmentQuestionType.SingleChoice, AssessmentQuestionType.MultipleChoice ->
                text == null && optionIds.size in 1..12 &&
                    (question.type != AssessmentQuestionType.SingleChoice || optionIds.size == 1) &&
                    optionIds.all { id -> question.options.any { it.id == id } }
        }
    }
}

internal fun List<AssessmentAnswer>.validFor(questions: List<AssessmentQuestion>): Boolean {
    val given = associateBy(AssessmentAnswer::questionId)
    val expected = questions.associateBy(AssessmentQuestion::id)
    return size <= 30 && given.size == size && questions.none { it.required && it.id !in given } &&
        all { answer -> expected[answer.questionId]?.let(answer::valid) == true }
}

internal data class AssessmentScore(val criterionId: UUID, val score: Int, val maxScore: Int)

internal data class AssessmentReview(val reviewedAt: Instant, val comment: String, val scores: List<AssessmentScore>)

internal data class AssessmentReviewDraft(val scores: Map<UUID, Int> = emptyMap(), val comment: String = "") {
    fun validFor(criteria: List<AssessmentCriterion>): Boolean = criteria.isNotEmpty() && criteria.size == scores.size &&
        comment.isNotBlank() && comment.length <= 2000 && '\u0000' !in comment &&
        criteria.all { criterion -> scores[criterion.id]?.let { it in 0..criterion.maxScore } == true }
}

internal data class AssessmentAssignment(val applicationId: UUID, val template: AssessmentTemplateRef, val dueAt: Instant) {
    fun valid(now: Instant): Boolean = applicationId != UUID(0, 0) && template.id != UUID(0, 0) && template.version > 0 && dueAt > now
}

internal fun String.validAssessmentCancellation(): Boolean = isNotBlank() && length <= 1000 && '\u0000' !in this
