package com.example.mobileapp.data

import com.example.mobileapp.core.security.SessionManager
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.EmploymentType
import com.example.mobileapp.domain.PipelineDraft
import com.example.mobileapp.domain.PipelineTemplate
import com.example.mobileapp.domain.PublicationChanges
import com.example.mobileapp.domain.PublicationCost
import com.example.mobileapp.domain.VacancyPublication
import com.example.mobileapp.domain.StaffVacancyDetails
import com.example.mobileapp.domain.StaffVacancyDraft
import com.example.mobileapp.domain.StaffVacancyQuery
import com.example.mobileapp.domain.StaffVacancyRepository
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.StaffVacancySummary
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.VacancyAction
import com.example.mobileapp.domain.VacancyDetails
import com.example.mobileapp.domain.VacancyStatus
import com.example.mobileapp.domain.VacancyPipeline
import com.example.mobileapp.domain.VacancySummary
import com.example.mobileapp.domain.VacancyDraftFields
import com.example.mobileapp.domain.VacancyTemplate
import com.example.mobileapp.domain.VacancyTemplateDraft
import com.example.mobileapp.domain.VacancyTemplateOrder
import com.example.mobileapp.domain.VacancyTemplateRef
import com.example.mobileapp.domain.VacancyTemplateSummary
import com.example.mobileapp.domain.parseUuid
import java.io.IOException
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.Response

internal class ApiStaffVacancyRepository(
    private val api: StaffVacancyApi?,
    private val session: SessionManager,
    private val json: Json,
    private val io: CoroutineDispatcher,
    private val canReachServer: () -> Boolean,
) : StaffVacancyRepository {
    override suspend fun list(scope: StaffVacancyScope, query: StaffVacancyQuery, page: Int) =
        request(scope, scope.role, 200, { result: AccountPageResponse<StaffVacancyResponse> ->
            require(result.page == page && result.pageSize in 1..100 && result.total >= 0)
            AccountPage(result.items.map { it.summary() }, result.page, result.pageSize, result.total)
        }) { bearer -> list(bearer, page, query.search.ifBlank { null }, query.status?.wireName, query.order.wireName) }

    override suspend fun detail(scope: StaffVacancyScope, id: UUID) =
        request(scope, scope.role, 200, details(scope, id)) { bearer -> detail(bearer, id.toString()) }

    override suspend fun create(scope: StaffVacancyScope, draft: StaffVacancyDraft) =
        request(scope, UserRole.Hr, 201, details(scope, null)) { bearer ->
            create(bearer, CreateStaffVacancyRequest(
                draft.title, draft.location, draft.employmentType.wireName, draft.content(),
                draft.managerMembershipId.toString(), draft.departmentId?.toString(),
            ))
        }

    override suspend fun revise(scope: StaffVacancyScope, id: UUID, version: Int, draft: StaffVacancyDraft) =
        request(scope, UserRole.Hr, 200, details(scope, id)) { bearer ->
            revise(bearer, id.toString(), ReviseStaffVacancyRequest(
                version, draft.title, draft.location, draft.employmentType.wireName, draft.content(), draft.managerMembershipId.toString(),
            ))
        }

    override suspend fun act(scope: StaffVacancyScope, id: UUID, version: Int, action: VacancyAction, reason: String?) =
        request(scope, action.role, 200, details(scope, id)) { bearer ->
            act(bearer, id.toString(), action.path, StaffVacancyActionRequest(version, reason))
        }

    override suspend fun publications(scope: StaffVacancyScope, vacancyId: UUID, page: Int) =
        request(scope, scope.role, 200, { result: AccountPageResponse<VacancyPublicationResponse> ->
            require(result.page == page && result.pageSize in 1..100 && result.total >= 0)
            AccountPage(result.items.map { it.toPublication(vacancyId) }, result.page, result.pageSize, result.total)
        }) { bearer -> publications(bearer, vacancyId.toString(), page) }

    override suspend fun registerPublication(
        scope: StaffVacancyScope, vacancyId: UUID, source: String, url: String, cost: PublicationCost?,
    ) = request(scope, UserRole.Hr, 201, { item: VacancyPublicationResponse -> item.toPublication(vacancyId) }) { bearer ->
        registerPublication(bearer, vacancyId.toString(), CreatePublicationBody(source, url, cost?.toBody()))
    }

    override suspend fun revisePublication(
        scope: StaffVacancyScope, vacancyId: UUID, publicationId: UUID, version: Int, changes: PublicationChanges,
    ) = request(scope, UserRole.Hr, 200, { item: VacancyPublicationResponse -> item.toPublication(vacancyId, publicationId) }) { bearer ->
        revisePublication(
            bearer, vacancyId.toString(), publicationId.toString(),
            RevisePublicationBody(version, changes.url, changes.cost?.toBody(), changes.end),
        )
    }

    override suspend fun vacancyPipeline(scope: StaffVacancyScope, id: UUID) =
        request(scope, scope.role, 200, { body: VacancyPipelineBody -> body.toVacancyPipeline(id) }) {
            bearer -> vacancyPipeline(bearer, id.toString())
        }

    override suspend fun assignVacancyPipeline(
        scope: StaffVacancyScope, binding: VacancyPipeline, template: PipelineTemplate,
    ): AuthResult<VacancyPipeline> {
        if (scope.role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        if (binding.version !in 0 until Int.MAX_VALUE || template.version <= 0 || template.id == UUID(0, 0)) {
            return AuthResult.Failure(AuthIssue.InvalidInput)
        }
        return request(scope, UserRole.Hr, 200, { body: VacancyPipelineBody ->
            body.toVacancyPipeline(binding.vacancyId).also {
                require(it.version == binding.version + 1 && it.template?.id == template.id &&
                    it.template.version == template.version)
            }
        }) { bearer ->
            assignVacancyPipeline(bearer, binding.vacancyId.toString(),
                AssignVacancyPipelineBody(binding.version, template.id.toString(), template.version))
        }
    }

    override suspend fun pipelineTemplates(scope: StaffVacancyScope, page: Int) =
        templateRequest(scope, scope.role, 200, { result: AccountPageResponse<PipelineTemplateSummaryBody> ->
            require(result.page == page && result.pageSize in 1..100 && result.total >= 0)
            AccountPage(result.items.map { it.toPipelineSummary() }, result.page, result.pageSize, result.total)
        }) { bearer -> pipelineTemplates(bearer, page) }

    override suspend fun pipelineTemplate(scope: StaffVacancyScope, id: UUID, version: Int?) =
        templateRequest(scope, scope.role, 200, { body: PipelineTemplateBody -> body.toPipelineTemplate(id, version) }) {
            bearer -> pipelineTemplate(bearer, id.toString(), version)
        }

    override suspend fun savePipelineTemplate(
        scope: StaffVacancyScope, original: PipelineTemplate?, draft: PipelineDraft,
    ): AuthResult<PipelineTemplate> {
        if (scope.role != UserRole.Admin) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!draft.isValid()) return AuthResult.Failure(AuthIssue.InvalidPipeline)
        val payload = draft.toPipelineBody()
        return if (original == null) {
            templateRequest(scope, UserRole.Admin, 201, { body: PipelineTemplateBody -> body.toPipelineTemplate(null, 1) }) {
                bearer -> createPipelineTemplate(bearer, payload)
            }
        } else {
            templateRequest(scope, UserRole.Admin, 200, { body: PipelineTemplateBody ->
                body.toPipelineTemplate(original.id, original.version + 1)
            }) { bearer -> updatePipelineTemplate(bearer, original.id.toString(), UpdatePipelineTemplateBody(original.version, payload)) }
        }
    }

    override suspend fun archivePipelineTemplate(scope: StaffVacancyScope, id: UUID, version: Int): AuthResult<Unit> {
        if (scope.role != UserRole.Admin) return AuthResult.Failure(AuthIssue.Forbidden)
        return responseRequest(scope, UserRole.Admin, 204, { _: Response<Unit> -> Unit }) { bearer ->
            archivePipelineTemplate(bearer, id.toString(), version)
        }
    }

    override suspend fun templates(scope: StaffVacancyScope, page: Int, search: String, order: VacancyTemplateOrder) =
        templateRequest(scope, scope.role, 200, { result: AccountPageResponse<TemplateSummaryBody> ->
            require(result.page == page && result.pageSize in 1..100 && result.total >= 0)
            AccountPage(result.items.map { VacancyTemplateSummary(readTemplateRef(it.id, it.version), it.name) },
                result.page, result.pageSize, result.total)
        }) { bearer -> templates(bearer, page, search.ifBlank { null }, order.wireName) }

    override suspend fun template(scope: StaffVacancyScope, id: UUID, version: Int?) =
        templateRequest(scope, scope.role, 200, { body: TemplateDetailBody -> body.toTemplate(id, version) }) {
            bearer -> template(bearer, id.toString(), version)
        }

    override suspend fun createTemplate(scope: StaffVacancyScope, draft: VacancyTemplateDraft) =
        templateRequest(scope, UserRole.Admin, 201, { body: TemplateDetailBody -> body.toTemplate(version = 1) }) {
            bearer -> createTemplate(bearer, draft.toBody())
        }

    override suspend fun updateTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef, draft: VacancyTemplateDraft) =
        templateRequest(scope, UserRole.Admin, 200, { body: TemplateDetailBody -> body.toTemplate(template.id, template.version + 1) }) {
            bearer -> updateTemplate(bearer, template.id.toString(), UpdateTemplateBody(template.version, draft.toBody()))
        }

    override suspend fun archiveTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef): AuthResult<Unit> {
        if (scope.role != UserRole.Admin) return AuthResult.Failure(AuthIssue.Forbidden)
        return responseRequest(scope, UserRole.Admin, 204, { _: Response<Unit> -> Unit }) { bearer ->
            archiveTemplate(bearer, template.id.toString(), template.version)
        }
    }

    override suspend fun createFromTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef, manager: UUID, department: UUID?) =
        request(scope, UserRole.Hr, 201, { body: StaffVacancyResponse ->
            details(scope, null)(body).also { require(it.template == template) }
        }) { bearer -> createFromTemplate(bearer, CreateFromTemplateBody(
            TemplateReferenceBody(template.id.toString(), template.version), manager.toString(), department?.toString(),
        )) }

    private suspend fun <T, R> templateRequest(
        scope: StaffVacancyScope, role: UserRole, expectedStatus: Int, map: (T) -> R,
        call: suspend StaffVacancyApi.(String) -> Response<T>,
    ): AuthResult<R> {
        if (!scope.canReadTemplates) return AuthResult.Failure(AuthIssue.Forbidden)
        return responseRequest(scope, role, expectedStatus, { map(requireNotNull(it.body())) }, call)
    }

    override suspend fun reassignRecruiter(
        scope: StaffVacancyScope, id: UUID, version: Int, recruiterId: UUID,
    ): AuthResult<Unit> {
        if (!scope.canReassign) return AuthResult.Failure(AuthIssue.Forbidden)
        return responseRequest(scope, scope.role, 204, { _: Response<Unit> -> Unit }) { bearer ->
            reassignRecruiter(bearer, id.toString(), ReassignRecruiterBody(version, recruiterId.toString()))
        }
    }

    private suspend fun <T, R> request(
        scope: StaffVacancyScope,
        role: UserRole,
        expectedStatus: Int,
        map: (T) -> R,
        call: suspend StaffVacancyApi.(String) -> Response<T>,
    ): AuthResult<R> {
        if (!scope.canBrowse) return AuthResult.Failure(AuthIssue.Forbidden)
        return responseRequest(scope, role, expectedStatus, { map(requireNotNull(it.body())) }, call)
    }

    private suspend fun <T, R> responseRequest(
        scope: StaffVacancyScope,
        role: UserRole,
        expectedStatus: Int,
        map: (Response<T>) -> R,
        call: suspend StaffVacancyApi.(String) -> Response<T>,
    ): AuthResult<R> = session.staffVacancyRequest(scope, role) { token ->
        withContext(io) {
            if (api == null) return@withContext AuthResult.Failure(AuthIssue.NotConfigured)
            if (!canReachServer()) return@withContext AuthResult.Failure(AuthIssue.LocalPermission)
            try {
                val response = api.call("Bearer $token")
                if (response.code() == expectedStatus) {
                    AuthResult.Success(map(response))
                } else {
                    val problem = response.errorBody()?.use { body ->
                        try {
                            json.decodeFromString<ProblemResponse>(body.string())
                        } catch (_: IllegalArgumentException) {
                            null
                        }
                    }
                    response.toFailure(problem)
                }
            } catch (_: IOException) {
                AuthResult.Failure(AuthIssue.Network)
            } catch (_: IllegalArgumentException) {
                AuthResult.Failure(AuthIssue.Unexpected)
            } catch (_: DateTimeParseException) {
                AuthResult.Failure(AuthIssue.Unexpected)
            }
        }
    }
}

private fun readTemplateRef(id: String, version: Int): VacancyTemplateRef {
    require(version > 0)
    return VacancyTemplateRef(parseUuid(id), version)
}

private fun TemplateDetailBody.toTemplate(id: UUID? = null, version: Int? = null): VacancyTemplate {
    val ref = readTemplateRef(this.id, this.version)
    require((id == null || ref.id == id) && (version == null || ref.version == version))
    val employment = requireNotNull(EmploymentType.entries.firstOrNull { it.wireName == draft.employmentType })
    val content = draft.content
    return VacancyTemplate(ref, VacancyTemplateDraft(draft.name, VacancyDraftFields(
        draft.title, draft.location, employment, content.description, content.requirements, content.responsibilities,
        content.criteria, content.salaryMinMinor, content.salaryMaxMinor, content.currency,
    )))
}

private fun VacancyTemplateDraft.toBody() = TemplateDraftBody(name, fields.title, fields.location, fields.employmentType.wireName,
    VacancyContentRequest(fields.description, fields.requirements, fields.responsibilities, fields.criteria,
        fields.salaryMinMinor, fields.salaryMaxMinor, fields.currency))

private fun PublicationCost.toBody() = PublicationCostBody(amountMinor, currency)

private fun VacancyPublicationResponse.toPublication(expectedVacancy: UUID, expectedId: UUID? = null): VacancyPublication {
    val publicationId = parseUuid(id)
    require(parseUuid(vacancyId) == expectedVacancy && (expectedId == null || expectedId == publicationId) && version > 0)
    val price = cost?.let {
        val amount = requireNotNull(it.amountMinor)
        require(amount >= 0)
        PublicationCost(amount, requireNotNull(it.currency))
    }
    return VacancyPublication(publicationId, source, url, price, parsePublicationTime(publishedAt),
        endedAt?.let(::parsePublicationTime), version)
}

private fun parsePublicationTime(value: String): Instant =
    requireNotNull(runCatching { Instant.parse(value) }.getOrNull())

private fun details(scope: StaffVacancyScope, expectedId: UUID?): (StaffVacancyResponse) -> StaffVacancyDetails = { wire ->
    val summary = wire.summary()
    require(expectedId == null || summary.vacancy.id == expectedId)
    val owners = requireNotNull(wire.ownerIds).map(::parseUuid).toSet()
    val manager = wire.hiringManagerMembershipId?.let(::parseUuid)
    require(scope.membershipId in owners)
    require(if (scope.role == UserRole.HiringManager) manager == scope.membershipId else manager != scope.membershipId)
    StaffVacancyDetails(
        summary,
        VacancyDetails(summary.vacancy, requireNotNull(wire.description), requireNotNull(wire.requirements),
            requireNotNull(wire.responsibilities), requireNotNull(wire.criteria)),
        owners, manager, wire.approvalRejectionReason, wire.template?.let { readTemplateRef(it.id, it.version) },
    )
}

private fun StaffVacancyResponse.summary(): StaffVacancySummary {
    require(version > 0)
    val type = requireNotNull(EmploymentType.entries.firstOrNull { it.wireName == employmentType })
    val state = requireNotNull(VacancyStatus.entries.firstOrNull { it.wireName == status })
    return StaffVacancySummary(
        VacancySummary(parseUuid(id), title, companyName, location, type, salaryMinMinor, salaryMaxMinor, currency),
        state, version, departmentId?.let(::parseUuid),
    )
}

private fun StaffVacancyDraft.content() =
    VacancyContentRequest(description, requirements, responsibilities, criteria, salaryMinMinor, salaryMaxMinor, currency)
