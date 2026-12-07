package com.example.mobileapp.data

import com.example.mobileapp.domain.AuthContext
import com.example.mobileapp.domain.EvaluationDecision
import com.example.mobileapp.domain.EvaluationDraft
import com.example.mobileapp.domain.EvaluationOutcome
import com.example.mobileapp.domain.EvaluationRound
import com.example.mobileapp.domain.EvaluationStatus
import com.example.mobileapp.domain.InterviewEvaluation
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class EvaluationScoreBody(val criterionId: String, val score: Int)

@Serializable
internal class EvaluationDraftBody(val criteriaScores: List<EvaluationScoreBody>, val comment: String?)

@Serializable
internal class UpdateEvaluationBody(val version: Int, val draft: EvaluationDraftBody, val revisionReason: String? = null)

@Serializable
internal class CloseEvaluationRoundBody(val version: Int, val decision: String, val reason: String, val overrideReason: String? = null)

@Serializable
internal class EvaluationBody(
    val id: String,
    val interviewId: String,
    val evaluatorMembershipId: String,
    val criteriaScores: List<EvaluationScoreBody>,
    val comment: String?,
    val status: String,
    val version: Int,
) {
    fun toEvaluation(expectedInterview: UUID): InterviewEvaluation {
        val evaluationId = parseUuid(id)
        val membership = parseUuid(evaluatorMembershipId)
        require(evaluationId != UUID(0, 0) && membership != UUID(0, 0) && parseUuid(interviewId) == expectedInterview && version > 0)
        val draft = EvaluationDraft(criteriaScores.associate { parseUuid(it.criterionId) to it.score }, comment)
        require(draft.valid && draft.scores.size == criteriaScores.size)
        return InterviewEvaluation(evaluationId, expectedInterview, membership, draft,
            requireNotNull(EvaluationStatus.entries.firstOrNull { it.wireName == status }), version)
    }
}

@Serializable
internal class EvaluationOutcomeBody(
    val decision: String,
    val reason: String,
    val overrideReason: String?,
    val missingEvaluatorMembershipIds: List<String>,
    val closedAt: String,
)

@Serializable
internal class EvaluationRoundBody(
    val interviewId: String,
    val planVersion: Int?,
    val version: Int,
    val outcome: EvaluationOutcomeBody?,
    val items: List<EvaluationBody>,
) {
    fun toRound(expectedInterview: UUID, context: AuthContext): EvaluationRound {
        require(parseUuid(interviewId) == expectedInterview && version > 0 && (planVersion == null || planVersion > 0))
        val own = context.membershipId.takeIf { context.role == UserRole.Interviewer }
        val evaluations = items.map { it.toEvaluation(expectedInterview) }
        require(evaluations.distinctBy(InterviewEvaluation::id).size == evaluations.size &&
            evaluations.distinctBy(InterviewEvaluation::membershipId).size == evaluations.size &&
            evaluations.all { it.membershipId == own || outcome != null && it.status == EvaluationStatus.Locked })
        val closed = outcome?.let {
            val decision = requireNotNull(EvaluationDecision.entries.firstOrNull { entry -> entry.wireName == it.decision })
            EvaluationOutcome(decision, it.reason, it.overrideReason, it.missingEvaluatorMembershipIds.map(::parseUuid), Instant.parse(it.closedAt))
        }
        return EvaluationRound(expectedInterview, planVersion, version, closed, evaluations)
    }
}

internal fun EvaluationDraft.toBody() = EvaluationDraftBody(scores.map { (id, score) -> EvaluationScoreBody(id.toString(), score) },
    comment?.trim()?.takeIf(String::isNotEmpty))
