package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal data class AccountProfile(
    val account: Account,
    val allowedActions: Set<String>,
    val candidateDetails: CandidateDetails? = null,
)

internal data class CandidateDetails(val phone: String?, val resumeTitle: String?)

internal const val UPDATE_CANDIDATE_DETAILS = "candidateProfile.update"

internal data class Membership(val id: UUID, val organizationId: UUID, val organizationName: String, val role: UserRole)

internal data class Organization(val id: UUID, val name: String, val version: Int)

internal data class Department(val id: UUID, val parentId: UUID?, val name: String, val version: Int)

internal data class OrganizationMember(
    val id: UUID,
    val userId: UUID,
    val displayName: String,
    val role: UserRole,
    val departmentId: UUID?,
    val version: Int?,
)

internal val delegatableRoles = listOf(UserRole.Hr, UserRole.HiringManager, UserRole.Interviewer)

internal data class AccountPage<T>(val items: List<T>, val page: Int, val pageSize: Int, val total: Long) {
    val hasMore: Boolean get() = page.toLong() * pageSize < total
}

internal data class AccountPreferences(
    val locale: String,
    val timeZone: String,
    val pushEnabled: Boolean,
    val emailEnabled: Boolean,
)

internal data class PreferencesUpdate(
    val locale: String? = null,
    val timeZone: String? = null,
    val pushEnabled: Boolean? = null,
    val emailEnabled: Boolean? = null,
) {
    val isEmpty: Boolean get() = locale == null && timeZone == null && pushEnabled == null && emailEnabled == null
}

internal data class Consent(
    val id: UUID,
    val purpose: String,
    val policyVersion: String,
    val grantedAt: Instant,
    val revokedAt: Instant?,
)

internal const val LIST_CONSENTS = "consent.list"
internal const val REVOKE_CONSENT = "consent.revoke"
internal const val UPDATE_PROFILE = "profile.update"
internal const val READ_PREFERENCES = "preferences.read"
internal const val UPDATE_PREFERENCES = "preferences.update"
internal const val READ_ORGANIZATION = "organization.read"
internal const val MANAGE_ORGANIZATION = "organization.manage"
internal const val INVITE_STAFF = "organization.inviteStaff"
