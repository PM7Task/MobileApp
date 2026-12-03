package com.example.mobileapp.data

import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.AuthContext
import com.example.mobileapp.domain.AuthField
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthRepository
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.AuthUser
import com.example.mobileapp.domain.IssuedSession
import com.example.mobileapp.domain.SessionPage
import com.example.mobileapp.domain.SessionSummary
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import java.io.IOException
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.Response

internal class ApiAuthRepository(
    private val api: AuthApi?,
    private val json: Json,
    private val io: CoroutineDispatcher,
    private val canReachServer: () -> Boolean,
) : AuthRepository {
    override suspend fun login(email: String, password: String, membershipId: UUID?) =
        request(200, { response: AuthResponse? -> response.toSession() }) { login(LoginRequest(email, password, membershipId?.toString())) }

    override suspend fun register(email: String, password: String, displayName: String) =
        request(201, { response: AuthResponse? -> response.toSession() }) { register(RegisterRequest(email, password, displayName)) }

    override suspend fun acceptInvitation(token: String, password: String, displayName: String) =
        request(200, { response: AuthResponse? -> response.toSession() }) {
            acceptInvitation(AcceptInvitationRequest(token, password, displayName))
        }

    override suspend fun requestPasswordReset(email: String) =
        request(204, { _: Unit? -> Unit }) { requestPasswordReset(ForgotPasswordRequest(email)) }

    override suspend fun resetPassword(token: String, password: String) =
        request(204, { _: Unit? -> Unit }) { resetPassword(ResetPasswordRequest(token, password)) }

    override suspend fun refresh(refreshToken: String) =
        request(200, { response: AuthResponse? -> response.toSession() }) { refresh(RefreshRequest(refreshToken)) }

    override suspend fun switchContext(accessToken: String, membershipId: UUID?) =
        request(200, { response: AuthResponse? -> response.toSession() }) { switchContext(accessToken.bearer(), SwitchContextRequest(membershipId?.toString())) }

    override suspend fun logout(accessToken: String, all: Boolean) =
        request(204, { _: Unit? -> Unit }) {
            if (all) logoutAll(accessToken.bearer()) else logout(accessToken.bearer())
        }

    override suspend fun sessions(accessToken: String, page: Int) =
        request(200, { response: SessionPageResponse? -> response.toPage() }) { sessions(accessToken.bearer(), page) }

    override suspend fun revoke(accessToken: String, id: UUID) =
        request(204, { _: Unit? -> Unit }) { revoke(accessToken.bearer(), id.toString()) }

    private suspend fun <T, R> request(
        expectedStatus: Int,
        map: (T?) -> R,
        call: suspend AuthApi.() -> Response<T>,
    ): AuthResult<R> = withContext(io) {
        if (api == null) return@withContext AuthResult.Failure(AuthIssue.NotConfigured)
        if (!canReachServer()) return@withContext AuthResult.Failure(AuthIssue.LocalPermission)
        try {
            val response = api.call()
            if (response.code() == expectedStatus) {
                AuthResult.Success(map(response.body()))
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

private fun Response<*>.toFailure(problem: ProblemResponse?): AuthResult.Failure {
    val issue = when (code()) {
        400 -> if (problem?.code == "registration_failed") AuthIssue.RegistrationFailed else AuthIssue.InvalidInput
        401 -> AuthIssue.Unauthorized
        403 -> if (problem?.code == "context_required") AuthIssue.ContextRequired else AuthIssue.Forbidden
        404 -> AuthIssue.NotFound
        429 -> AuthIssue.RateLimited
        in 500..599 -> AuthIssue.Unavailable
        else -> AuthIssue.Unexpected
    }
    val fields = problem?.errors.orEmpty().keys.mapNotNull { key ->
        AuthField.entries.firstOrNull { it.name.equals(key.substringAfterLast('.'), ignoreCase = true) ||
            (it == AuthField.Password && key.substringAfterLast('.').equals("newPassword", ignoreCase = true)) }
    }.toSet()
    val retryAfter = headers()["Retry-After"]?.let { value ->
        value.toLongOrNull() ?: try {
            ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toEpochSecond() - Instant.now().epochSecond
        } catch (_: DateTimeParseException) {
            null
        }
    }?.coerceAtLeast(0)
    return AuthResult.Failure(issue, fields, retryAfter)
}

private fun AuthResponse?.toSession(): IssuedSession {
    requireNotNull(this)
    require(accessToken.isNotBlank() && refreshToken.isNotBlank() && expiresIn > 0)
    val role = requireNotNull(UserRole.entries.firstOrNull { it.wireName == context.role })
    val membership = context.membershipId?.let(::parseUuid)
    val organization = context.organizationId?.let(::parseUuid)
    require(if (role == UserRole.Candidate) membership == null && organization == null else membership != null && organization != null)
    return IssuedSession(
        accessToken, refreshToken, expiresIn,
        Account(
            AuthUser(parseUuid(user.id), user.displayName),
            AuthContext(organization, membership, role, context.permissions.toSet()),
        ),
    )
}

private fun SessionPageResponse?.toPage(): SessionPage {
    requireNotNull(this)
    require(page >= 1 && pageSize in 1..100 && total >= 0)
    return SessionPage(
        items.map {
            SessionSummary(parseUuid(it.id), it.membershipId?.let(::parseUuid), Instant.parse(it.createdAt), Instant.parse(it.expiresAt), it.current)
        },
        page, pageSize, total,
    )
}

private fun String.bearer() = "Bearer $this"
