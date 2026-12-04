package com.example.mobileapp.domain

import java.util.UUID

internal data class AccountProfile(val account: Account, val allowedActions: Set<String>)

internal data class Membership(val id: UUID, val organizationId: UUID, val organizationName: String, val role: UserRole)

internal data class Organization(val id: UUID, val name: String, val version: Int)

internal data class Department(val id: UUID, val parentId: UUID?, val name: String)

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

internal const val READ_ORGANIZATION = "organization.read"
internal const val MANAGE_ORGANIZATION = "organization.manage"
internal const val INVITE_STAFF = "organization.inviteStaff"
