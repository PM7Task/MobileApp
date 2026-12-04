package com.example.mobileapp.data

import com.example.mobileapp.core.security.SessionManager
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.EmploymentType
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
import com.example.mobileapp.domain.VacancySummary
import com.example.mobileapp.domain.parseUuid
import java.io.IOException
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

    private suspend fun <T, R> request(
        scope: StaffVacancyScope,
        role: UserRole,
        expectedStatus: Int,
        map: (T) -> R,
        call: suspend StaffVacancyApi.(String) -> Response<T>,
    ): AuthResult<R> = session.staffVacancyRequest(scope, role) { token ->
        withContext(io) {
            if (api == null) return@withContext AuthResult.Failure(AuthIssue.NotConfigured)
            if (!canReachServer()) return@withContext AuthResult.Failure(AuthIssue.LocalPermission)
            try {
                val response = api.call("Bearer $token")
                if (response.code() == expectedStatus) {
                    AuthResult.Success(map(requireNotNull(response.body())))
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
            }
        }
    }
}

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
        owners, manager, wire.approvalRejectionReason,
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
