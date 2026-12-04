package com.example.mobileapp.data

import com.example.mobileapp.core.security.SessionManager
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.ApplicationEvent
import com.example.mobileapp.domain.ApplicationQuery
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateApplication
import com.example.mobileapp.domain.CandidateApplicationRepository
import com.example.mobileapp.domain.parseUuid
import java.io.IOException
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.Response

internal class ApiCandidateApplicationRepository(
    private val api: CandidateApplicationApi?,
    private val session: SessionManager,
    private val json: Json,
    private val io: CoroutineDispatcher,
    private val canReachServer: () -> Boolean,
) : CandidateApplicationRepository {
    override suspend fun apply(userId: UUID, vacancyId: UUID, key: UUID) =
        request(userId, 201, { body: ApplicationBody ->
            body.toApplication().also { require(it.vacancyId == vacancyId) }
        }) { bearer -> apply(bearer, key.toString(), ApplyBody(vacancyId.toString())) }

    override suspend fun list(userId: UUID, page: Int, query: ApplicationQuery) =
        request(userId, 200, { body: AccountPageResponse<ApplicationBody> -> body.applicationPage(page) { it.toApplication() } }) {
            bearer -> list(bearer, page, query.search.ifBlank { null }, query.stage?.wireName,
                if (query.oldestFirst) "updatedAt" else "-updatedAt")
        }

    override suspend fun detail(userId: UUID, id: UUID) =
        request(userId, 200, { body: ApplicationBody -> body.toApplication(id) }) { bearer -> detail(bearer, id.toString()) }

    override suspend fun timeline(userId: UUID, id: UUID, page: Int) =
        request(userId, 200, { body: AccountPageResponse<ApplicationEventBody> ->
            body.applicationPage(page) {
                require(it.version > 0)
                ApplicationEvent(it.version, stage(it.canonicalStage), it.statusReason, Instant.parse(it.occurredAt))
            }
        }) { bearer -> timeline(bearer, id.toString(), page) }

    override suspend fun withdraw(userId: UUID, id: UUID, version: Int) =
        request(userId, 200, { body: ApplicationBody -> body.toApplication(id) }) {
            bearer -> withdraw(bearer, id.toString(), WithdrawBody(version))
        }

    private suspend fun <T, R> request(
        userId: UUID, expected: Int, map: (T) -> R, call: suspend CandidateApplicationApi.(String) -> Response<T>,
    ): AuthResult<R> = session.candidateRequest(userId) { token ->
        withContext(io) {
            if (api == null) return@withContext AuthResult.Failure(AuthIssue.NotConfigured)
            if (!canReachServer()) return@withContext AuthResult.Failure(AuthIssue.LocalPermission)
            try {
                val response = api.call("Bearer $token")
                if (response.code() == expected) {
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
            } catch (_: DateTimeParseException) {
                AuthResult.Failure(AuthIssue.Unexpected)
            }
        }
    }
}

private fun stage(value: String) = ApplicationStage.entries.firstOrNull { it.wireName == value }

private fun ApplicationBody.toApplication(expected: UUID? = null): CandidateApplication {
    val applicationId = parseUuid(id)
    require(version > 0 && (expected == null || expected == applicationId))
    return CandidateApplication(applicationId, parseUuid(vacancyId), vacancyTitle, stage(canonicalStage),
        statusReason, version, Instant.parse(updatedAt), allowedActions.toSet())
}

private fun <T, R> AccountPageResponse<T>.applicationPage(expected: Int, map: (T) -> R): AccountPage<R> {
    require(page == expected && pageSize in 1..100 && total >= 0)
    return AccountPage(items.map(map), page, pageSize, total)
}
