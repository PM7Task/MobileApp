package com.example.mobileapp.data

import com.example.mobileapp.domain.AssessmentAnswer
import com.example.mobileapp.domain.AssessmentReview
import com.example.mobileapp.domain.AssessmentScore
import com.example.mobileapp.domain.validFor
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
internal class CandidateAssessmentBody(
    val assessment: AssessmentSummaryBody, val instructions: String, val questions: List<AssessmentQuestionBody>,
    val answers: List<AssessmentAnswerBody>? = null,
) {
    fun toDetails(): AssessmentDetails {
        val prompts = questions.toQuestions()
        return AssessmentDetails(assessment.toSummary(), instructions, prompts, answers = answers?.toAnswers(prompts))
    }
}

@Serializable
internal class StaffAssessmentBody(
    val assessment: AssessmentSummaryBody, val templateId: String, val templateVersion: Int,
    val instructions: String, val questions: List<AssessmentQuestionBody>,
    val criteria: List<AssessmentCriterionBody>, val cancellationReason: String?,
    val answers: List<AssessmentAnswerBody>? = null, val review: AssessmentReviewBody? = null,
) {
    fun toDetails(): AssessmentDetails {
        val ref = AssessmentTemplateRef(parseUuid(templateId), templateVersion)
        require(ref.id != UUID(0, 0) && ref.version > 0)
        val rubric = criteria.map { AssessmentCriterion(parseUuid(it.id), it.name, it.maxScore) }
        require(rubric.size in 1..30 && rubric.distinctBy(AssessmentCriterion::id).size == rubric.size &&
            rubric.all { it.id != UUID(0, 0) && it.name.isNotBlank() && it.maxScore in 1..100 })
        val prompts = questions.toQuestions()
        return AssessmentDetails(assessment.toSummary(), instructions, prompts,
            StaffAssessmentDetails(ref, rubric, cancellationReason, review?.toReview(rubric)), answers?.toAnswers(prompts))
    }
}

@Serializable
internal class AssignAssessmentBody(val applicationId: String, val templateId: String, val templateVersion: Int, val dueAt: String)

@Serializable
internal class CancelAssessmentBody(val version: Int, val reason: String)

@Serializable
internal class AssessmentAnswerBody(val questionId: String, val text: String?, val optionIds: List<String>?)

@Serializable
internal class SubmitAssessmentBody(val version: Int, val answers: List<AssessmentAnswerBody>)

@Serializable
internal class AssessmentScoreInputBody(val criterionId: String, val score: Int)

@Serializable
internal class ReviewAssessmentBody(val version: Int, val scores: List<AssessmentScoreInputBody>, val comment: String)

@Serializable
internal class AssessmentScoreBody(val criterionId: String, val score: Int, val maxScore: Int)

@Serializable
internal class AssessmentReviewBody(val reviewedAt: String, val comment: String, val scores: List<AssessmentScoreBody>) {
    fun toReview(criteria: List<AssessmentCriterion>): AssessmentReview {
        val allowed = criteria.associate { it.id to it.maxScore }
        val values = scores.map { AssessmentScore(parseUuid(it.criterionId), it.score, it.maxScore) }
        require(values.size == allowed.size && values.distinctBy(AssessmentScore::criterionId).size == values.size &&
            values.all { allowed[it.criterionId] == it.maxScore && it.score in 0..it.maxScore } && comment.isNotBlank())
        return AssessmentReview(Instant.parse(reviewedAt), comment, values)
    }
}

private fun List<AssessmentAnswerBody>.toAnswers(questions: List<AssessmentQuestion>): List<AssessmentAnswer> {
    val result = map { body ->
        val options = body.optionIds.orEmpty().map(::parseUuid)
        require(options.distinct().size == options.size)
        AssessmentAnswer(parseUuid(body.questionId), body.text, options.toSet())
    }
    require(result.validFor(questions))
    return result
}

private fun List<AssessmentQuestionBody>.toQuestions(): List<AssessmentQuestion> {
    val result = map(AssessmentQuestionBody::toQuestion)
    require(result.size in 1..30 && result.distinctBy(AssessmentQuestion::id).size == result.size && result.all(AssessmentQuestion::valid))
    return result
}
