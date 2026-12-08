package com.example.mobileapp.data

import com.example.mobileapp.domain.AssessmentCriterion
import com.example.mobileapp.domain.AssessmentDetails
import com.example.mobileapp.domain.AssessmentQuestion
import com.example.mobileapp.domain.AssessmentStatus
import com.example.mobileapp.domain.AssessmentSummary
import com.example.mobileapp.domain.AssessmentTemplateRef
import com.example.mobileapp.domain.StaffAssessmentDetails
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class AssessmentSummaryBody(
    val id: String, val applicationId: String, val title: String, val type: String,
    val assignedAt: String, val dueAt: String, val status: String, val version: Int, val submittedAt: String? = null,
) {
    fun toSummary(): AssessmentSummary {
        val assessment = parseUuid(id)
        val application = parseUuid(applicationId)
        val assigned = Instant.parse(assignedAt)
        val due = Instant.parse(dueAt)
        require(assessment != UUID(0, 0) && application != UUID(0, 0) && title.isNotBlank() && due > assigned && version > 0)
        return AssessmentSummary(assessment, application, title, assessmentType(type), assigned, due,
            requireNotNull(AssessmentStatus.entries.firstOrNull { it.wireName == status }), version, submittedAt?.let(Instant::parse))
    }
}

@Serializable
internal class CandidateAssessmentBody(val assessment: AssessmentSummaryBody, val instructions: String, val questions: List<AssessmentQuestionBody>) {
    fun toDetails() = AssessmentDetails(assessment.toSummary(), instructions, questions.toQuestions())
}

@Serializable
internal class StaffAssessmentBody(
    val assessment: AssessmentSummaryBody, val templateId: String, val templateVersion: Int,
    val instructions: String, val questions: List<AssessmentQuestionBody>,
    val criteria: List<AssessmentCriterionBody>, val cancellationReason: String?,
) {
    fun toDetails(): AssessmentDetails {
        val ref = AssessmentTemplateRef(parseUuid(templateId), templateVersion)
        require(ref.id != UUID(0, 0) && ref.version > 0)
        val rubric = criteria.map { AssessmentCriterion(parseUuid(it.id), it.name, it.maxScore) }
        require(rubric.size in 1..30 && rubric.distinctBy(AssessmentCriterion::id).size == rubric.size &&
            rubric.all { it.id != UUID(0, 0) && it.name.isNotBlank() && it.maxScore in 1..100 })
        return AssessmentDetails(assessment.toSummary(), instructions, questions.toQuestions(),
            StaffAssessmentDetails(ref, rubric, cancellationReason))
    }
}

@Serializable
internal class AssignAssessmentBody(val applicationId: String, val templateId: String, val templateVersion: Int, val dueAt: String)

@Serializable
internal class CancelAssessmentBody(val version: Int, val reason: String)

private fun List<AssessmentQuestionBody>.toQuestions(): List<AssessmentQuestion> {
    val result = map(AssessmentQuestionBody::toQuestion)
    require(result.size in 1..30 && result.distinctBy(AssessmentQuestion::id).size == result.size && result.all(AssessmentQuestion::valid))
    return result
}
