package com.example.mobileapp.domain

import java.util.UUID

internal data class StaffVacancyScope(
    val userId: UUID,
    val organizationId: UUID,
    val membershipId: UUID,
    val departmentId: UUID?,
    val role: UserRole,
) {
    val canBrowse: Boolean get() = role == UserRole.Hr || role == UserRole.HiringManager
    val canReadTemplates: Boolean get() = role == UserRole.Hr || role == UserRole.Admin
    val canReassign: Boolean get() = role == UserRole.Hr || role == UserRole.Admin

    companion object {
        fun from(account: Account): StaffVacancyScope? {
            val context = account.context
            if (context.role !in setOf(UserRole.Hr, UserRole.HiringManager, UserRole.Admin)) return null
            val organization = context.organizationId ?: return null
            val membership = context.membershipId ?: return null
            return StaffVacancyScope(account.user.id, organization, membership, context.departmentId, context.role)
        }
    }
}

internal enum class VacancyStatus(val wireName: String) {
    Draft("draft"), PendingApproval("pendingApproval"), Approved("approved"), Published("published"),
    Paused("paused"), Closed("closed"), Archived("archived"),
}

internal enum class VacancyAction(val path: String, val role: UserRole) {
    Submit("submit", UserRole.Hr),
    Approve("approve", UserRole.HiringManager),
    RejectApproval("reject-approval", UserRole.HiringManager),
    Publish("publish", UserRole.Hr),
    Pause("pause", UserRole.Hr),
    Reopen("reopen", UserRole.Hr),
    Close("close", UserRole.Hr),
    Archive("archive", UserRole.Hr),
}

internal data class StaffVacancyQuery(
    val search: String = "",
    val status: VacancyStatus? = null,
    val order: VacancyOrder = VacancyOrder.Recent,
)

internal data class StaffVacancySummary(
    val vacancy: VacancySummary,
    val status: VacancyStatus,
    val version: Int,
    val departmentId: UUID?,
)

internal data class VacancyParticipant(val id: UUID, val role: UserRole)

internal fun StaffVacancyDetails.assignedParticipants(): List<VacancyParticipant> {
    val manager = managerMembershipId?.let { VacancyParticipant(it, UserRole.HiringManager) }
    val recruiter = (owners - listOfNotNull(managerMembershipId).toSet()).singleOrNull()
        ?.let { VacancyParticipant(it, UserRole.Hr) }
    return listOfNotNull(recruiter, manager)
}

internal data class StaffVacancyDetails(
    val summary: StaffVacancySummary,
    val content: VacancyDetails,
    val owners: Set<UUID>,
    val managerMembershipId: UUID?,
    val rejectionReason: String?,
    val template: VacancyTemplateRef? = null,
) {
    private fun ownsDraft(scope: StaffVacancyScope) =
        scope.role == UserRole.Hr && scope.membershipId in owners && scope.membershipId != managerMembershipId

    fun canReassign(scope: StaffVacancyScope): Boolean = ownsDraft(scope) && summary.status != VacancyStatus.Archived

    fun canRevise(scope: StaffVacancyScope): Boolean = ownsDraft(scope) &&
        summary.status in setOf(VacancyStatus.Draft, VacancyStatus.PendingApproval, VacancyStatus.Approved, VacancyStatus.Closed)

    fun actions(scope: StaffVacancyScope): List<VacancyAction> {
        if (scope.role == UserRole.HiringManager && scope.membershipId == managerMembershipId &&
            summary.status == VacancyStatus.PendingApproval
        ) return listOf(VacancyAction.Approve, VacancyAction.RejectApproval)
        if (!ownsDraft(scope)) return emptyList()
        return when (summary.status) {
            VacancyStatus.Draft -> listOf(VacancyAction.Submit)
            VacancyStatus.Approved -> listOf(VacancyAction.Publish)
            VacancyStatus.Published -> listOf(VacancyAction.Pause, VacancyAction.Close)
            VacancyStatus.Paused -> listOf(VacancyAction.Reopen, VacancyAction.Close)
            VacancyStatus.Closed -> listOf(VacancyAction.Reopen, VacancyAction.Archive)
            VacancyStatus.PendingApproval, VacancyStatus.Archived -> emptyList()
        }
    }
}

internal data class StaffVacancyDraft(
    val title: String,
    val location: String,
    val employmentType: EmploymentType,
    val description: String,
    val requirements: List<String>,
    val responsibilities: List<String>,
    val criteria: List<String>,
    val salaryMinMinor: Long?,
    val salaryMaxMinor: Long?,
    val currency: String?,
    val managerMembershipId: UUID,
    val departmentId: UUID? = null,
)

internal interface StaffVacancyRepository {
    suspend fun list(scope: StaffVacancyScope, query: StaffVacancyQuery, page: Int): AuthResult<AccountPage<StaffVacancySummary>>
    suspend fun detail(scope: StaffVacancyScope, id: UUID): AuthResult<StaffVacancyDetails>
    suspend fun create(scope: StaffVacancyScope, draft: StaffVacancyDraft): AuthResult<StaffVacancyDetails>
    suspend fun revise(scope: StaffVacancyScope, id: UUID, version: Int, draft: StaffVacancyDraft): AuthResult<StaffVacancyDetails>
    suspend fun vacancyPipeline(scope: StaffVacancyScope, id: UUID): AuthResult<VacancyPipeline>
    suspend fun assignVacancyPipeline(
        scope: StaffVacancyScope, binding: VacancyPipeline, template: PipelineTemplate,
    ): AuthResult<VacancyPipeline>

    suspend fun pipelineTemplates(scope: StaffVacancyScope, page: Int): AuthResult<AccountPage<PipelineTemplateSummary>>
    suspend fun pipelineTemplate(scope: StaffVacancyScope, id: UUID, version: Int?): AuthResult<PipelineTemplate>
    suspend fun savePipelineTemplate(scope: StaffVacancyScope, original: PipelineTemplate?, draft: PipelineDraft): AuthResult<PipelineTemplate>
    suspend fun archivePipelineTemplate(scope: StaffVacancyScope, id: UUID, version: Int): AuthResult<Unit>

    suspend fun templates(scope: StaffVacancyScope, page: Int, search: String, order: VacancyTemplateOrder): AuthResult<AccountPage<VacancyTemplateSummary>>
    suspend fun template(scope: StaffVacancyScope, id: UUID, version: Int?): AuthResult<VacancyTemplate>
    suspend fun createTemplate(scope: StaffVacancyScope, draft: VacancyTemplateDraft): AuthResult<VacancyTemplate>
    suspend fun updateTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef, draft: VacancyTemplateDraft): AuthResult<VacancyTemplate>
    suspend fun archiveTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef): AuthResult<Unit>
    suspend fun createFromTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef, manager: UUID, department: UUID?): AuthResult<StaffVacancyDetails>
    suspend fun reassignRecruiter(scope: StaffVacancyScope, id: UUID, version: Int, recruiterId: UUID): AuthResult<Unit>
    suspend fun publications(scope: StaffVacancyScope, vacancyId: UUID, page: Int): AuthResult<AccountPage<VacancyPublication>>
    suspend fun registerPublication(scope: StaffVacancyScope, vacancyId: UUID, source: String, url: String, cost: PublicationCost?): AuthResult<VacancyPublication>
    suspend fun revisePublication(scope: StaffVacancyScope, vacancyId: UUID, publicationId: UUID, version: Int, changes: PublicationChanges): AuthResult<VacancyPublication>
    suspend fun act(scope: StaffVacancyScope, id: UUID, version: Int, action: VacancyAction, reason: String?): AuthResult<StaffVacancyDetails>
}
