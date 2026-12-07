package com.example.mobileapp.data

import com.example.mobileapp.domain.InterviewCriterion
import com.example.mobileapp.domain.InterviewPlan
import com.example.mobileapp.domain.InterviewPlanDraft
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class InterviewPlanBody(
    val interviewId: String,
    val interviewVersion: Int,
    val planVersion: Int?,
    val questions: List<String>,
    val criteria: List<InterviewCriterionBody>,
)

@Serializable
internal class InterviewCriterionBody(
    val id: String,
    val name: String,
    val interviewerMembershipIds: List<String>? = null,
)

@Serializable
internal class StaffInterviewCriterionBody(val id: String, val name: String, val interviewerMembershipIds: List<String>)

@Serializable
internal class InterviewPlanDraftBody(val questions: List<String>, val criteria: List<StaffInterviewCriterionBody>)

@Serializable
internal class UpdateInterviewPlanBody(val version: Int, val plan: InterviewPlanDraftBody)

internal fun InterviewPlanDraft.toBody() = InterviewPlanDraftBody(questions, criteria.map {
    StaffInterviewCriterionBody(it.id.toString(), it.name, it.membershipIds.map(UUID::toString).sorted())
})

internal fun InterviewPlanBody.toPlan(expectedId: UUID, role: UserRole): InterviewPlan {
    require(parseUuid(interviewId) == expectedId && interviewVersion > 0)
    require(if (planVersion == null) questions.isEmpty() && criteria.isEmpty() else planVersion in 1..interviewVersion)
    require(questions.size <= 50 && questions.all { it.isNotBlank() && it.length <= 1000 && '\u0000' !in it })
    val staff = role == UserRole.Hr || role == UserRole.HiringManager
    val parsed = criteria.map { criterion ->
        require(criterion.name.isNotBlank() && criterion.name.length <= 160 && '\u0000' !in criterion.name)
        val id = parseUuid(criterion.id)
        require(id != UUID(0, 0))
        val members = if (staff) {
            val assigned = requireNotNull(criterion.interviewerMembershipIds).map(::parseUuid)
            require(assigned.size in 1..10 && assigned.distinct().size == assigned.size && UUID(0, 0) !in assigned)
            assigned.toSet()
        } else {
            require(criterion.interviewerMembershipIds == null)
            emptySet()
        }
        InterviewCriterion(id, criterion.name, members)
    }
    require(parsed.size <= 30 && parsed.distinctBy(InterviewCriterion::id).size == parsed.size)
    return InterviewPlan(expectedId, interviewVersion, planVersion, InterviewPlanDraft(questions, parsed))
}
