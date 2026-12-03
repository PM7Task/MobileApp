package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal enum class UserRole(val wireName: String) {
    Candidate("candidate"),
    Hr("hr"),
    HiringManager("hiringManager"),
    Interviewer("interviewer"),
    Admin("admin"),
}

internal data class AuthUser(val id: UUID, val displayName: String)

internal data class AuthContext(
    val organizationId: UUID?,
    val membershipId: UUID?,
    val role: UserRole,
    val permissions: Set<String>,
)

internal data class Account(val user: AuthUser, val context: AuthContext)

internal class IssuedSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Int,
    val account: Account,
)

internal data class SessionSummary(
    val id: UUID,
    val membershipId: UUID?,
    val createdAt: Instant,
    val expiresAt: Instant,
    val current: Boolean,
)

internal data class SessionPage(val items: List<SessionSummary>, val page: Int, val pageSize: Int, val total: Long)

internal enum class AuthIssue {
    InvalidInput, RegistrationFailed, Unauthorized, ContextRequired, Forbidden, NotFound,
    RateLimited, Unavailable, Network, Unexpected, NotConfigured, LocalPermission, Storage,
}

internal enum class AuthField { Email, Password, DisplayName, MembershipId, Token }

internal sealed interface AuthResult<out T> {
    data class Success<T>(val value: T) : AuthResult<T>
    data class Failure(
        val issue: AuthIssue,
        val fields: Set<AuthField> = emptySet(),
        val retryAfterSeconds: Long? = null,
    ) : AuthResult<Nothing>
}

internal interface AuthRepository {
    suspend fun login(email: String, password: String, membershipId: UUID?): AuthResult<IssuedSession>
    suspend fun register(email: String, password: String, displayName: String): AuthResult<IssuedSession>
    suspend fun acceptInvitation(token: String, password: String, displayName: String): AuthResult<IssuedSession>
    suspend fun requestPasswordReset(email: String): AuthResult<Unit>
    suspend fun resetPassword(token: String, password: String): AuthResult<Unit>
    suspend fun refresh(refreshToken: String): AuthResult<IssuedSession>
    suspend fun switchContext(accessToken: String, membershipId: UUID?): AuthResult<IssuedSession>
    suspend fun logout(accessToken: String, all: Boolean): AuthResult<Unit>
    suspend fun sessions(accessToken: String, page: Int): AuthResult<SessionPage>
    suspend fun revoke(accessToken: String, id: UUID): AuthResult<Unit>
}

internal fun parseUuid(value: String): UUID =
    UUID.fromString(value).also { require(it.toString().equals(value, ignoreCase = true)) }
