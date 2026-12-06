package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal data class StaffApplication(
    val id: UUID,
    val vacancyId: UUID,
    val vacancyTitle: String,
    val candidateId: UUID,
    val candidateName: String,
    val publicationId: UUID?,
    val stage: ApplicationStage?,
    val statusReason: String?,
    val updatedAt: Instant,
    val version: Int = 0,
    val stageDueAt: Instant? = null,
    val stageAssigneeRole: UserRole? = null,
    val rejectionReason: String? = null,
    val transitionTargets: List<PipelineStage> = emptyList(),
    val stageId: UUID? = null,
    val shortlisted: Boolean = false,
    val shortlistReason: String? = null,
    val canShortlist: Boolean = false,
    val rejectionTargets: List<PipelineStage> = emptyList(),
    val stageAssigneeMembershipId: UUID? = null,
    val canAssignStage: Boolean = false,
) {
    val canTransfer: Boolean get() = version > 0 && statusReason != "application_transferred" && when (stage) {
        ApplicationStage.Hired, ApplicationStage.Rejected, ApplicationStage.Withdrawn, null -> false
        else -> true
    }
}

internal enum class StaffApplicationDecision(val wireName: String) {
    Shortlist("shortlist"), Reject("reject"),
}

internal data class ApplicationDecisionRequest(
    val decision: StaffApplicationDecision,
    val reason: String,
    val stageId: UUID? = null,
)

internal const val MAX_BULK_TRANSITIONS = 50

internal data class BulkTransitionItem(
    val source: StaffApplication,
    val target: PipelineStage,
    val reason: String?,
) {
    val normalizedReason: String? get() = reason?.trim()?.ifEmpty { null }
}

internal data class BulkTransitionOutcome(val applicationId: UUID, val issue: AuthIssue?)

internal data class StageAssignmentEvent(
    val version: Int,
    val stageId: UUID,
    val changedByMembershipId: UUID,
    val previousMembershipId: UUID?,
    val membershipId: UUID?,
    val reason: String,
    val occurredAt: Instant,
)

internal data class ApplicationTransferRequest(
    val source: StaffApplication,
    val targetVacancyId: UUID,
    val reason: String,
)

internal data class RecruitingCandidate(val id: UUID, val vacancyId: UUID, val displayName: String)

internal interface StaffApplicationRepository {
    suspend fun importCandidates(scope: StaffVacancyScope, vacancyId: UUID, rows: List<CandidateImportRow>): AuthResult<List<CandidateImportOutcome>>

    suspend fun registerCandidate(scope: StaffVacancyScope, vacancyId: UUID, name: String, email: String): AuthResult<RecruitingCandidate>

    suspend fun createStaffApplication(
        scope: StaffVacancyScope, candidate: RecruitingCandidate, publicationId: UUID?, key: UUID,
    ): AuthResult<StaffApplication>

    suspend fun assignStage(
        scope: StaffVacancyScope, source: StaffApplication, membershipId: UUID?, reason: String,
    ): AuthResult<Unit>

    suspend fun stageAssignments(scope: StaffVacancyScope, id: UUID, page: Int): AuthResult<AccountPage<StageAssignmentEvent>>

    suspend fun decide(
        scope: StaffVacancyScope, source: StaffApplication, request: ApplicationDecisionRequest,
    ): AuthResult<Unit>

    suspend fun bulkTransition(
        scope: StaffVacancyScope, items: List<BulkTransitionItem>, key: UUID,
    ): AuthResult<List<BulkTransitionOutcome>>

    suspend fun transition(
        scope: StaffVacancyScope, source: StaffApplication, stageId: UUID, reason: String?,
    ): AuthResult<Unit>

    suspend fun transfer(scope: StaffVacancyScope, request: ApplicationTransferRequest): AuthResult<UUID>

    suspend fun list(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: ApplicationQuery): AuthResult<AccountPage<StaffApplication>>
    suspend fun detail(scope: StaffVacancyScope, id: UUID): AuthResult<StaffApplication>
    suspend fun timeline(scope: StaffVacancyScope, id: UUID, page: Int): AuthResult<AccountPage<ApplicationEvent>>
}
