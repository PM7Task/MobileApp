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
    fun canCancel(now: Instant): Boolean = status == AssessmentStatus.Assigned && dueAt > now && version in 1 until Int.MAX_VALUE
}

internal data class AssessmentDetails(
    val summary: AssessmentSummary, val instructions: String, val questions: List<AssessmentQuestion>,
    val staff: StaffAssessmentDetails? = null,
)

internal data class StaffAssessmentDetails(
    val template: AssessmentTemplateRef, val criteria: List<AssessmentCriterion>, val cancellationReason: String?,
)

internal data class AssessmentAssignment(val applicationId: UUID, val template: AssessmentTemplateRef, val dueAt: Instant) {
    fun valid(now: Instant): Boolean = applicationId != UUID(0, 0) && template.id != UUID(0, 0) && template.version > 0 && dueAt > now
}

internal fun String.validAssessmentCancellation(): Boolean = isNotBlank() && length <= 1000 && '\u0000' !in this
