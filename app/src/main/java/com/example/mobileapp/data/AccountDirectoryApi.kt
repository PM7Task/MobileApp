package com.example.mobileapp.data

import kotlinx.serialization.Serializable

@Serializable
internal class AccountProfileResponse(
    val user: AuthUserResponse,
    val context: AuthContextResponse,
    val allowedActions: List<String>,
    val candidateProfile: CandidateProfileResponse? = null,
)

@Serializable
internal class UpdateProfileRequest(val displayName: String?, val candidateProfile: CandidateDetailsUpdateRequest? = null)

@Serializable
internal class CandidateProfileResponse(val phone: String?, val resumeTitle: String?)

@Serializable
internal class CandidateDetailsUpdateRequest(val phone: String?, val resumeTitle: String?)

@Serializable
internal class PreferencesResponse(val locale: String, val timeZone: String, val pushEnabled: Boolean, val emailEnabled: Boolean)

@Serializable
internal class UpdatePreferencesRequest(
    val locale: String? = null,
    val timeZone: String? = null,
    val pushEnabled: Boolean? = null,
    val emailEnabled: Boolean? = null,
)

@Serializable
internal class ConsentResponse(
    val id: String,
    val purpose: String,
    val policyVersion: String,
    val grantedAt: String,
    val revokedAt: String?,
)

@Serializable
internal class AccountPageResponse<T>(val items: List<T>, val page: Int, val pageSize: Int, val total: Long)

@Serializable
internal class MembershipResponse(val id: String, val organizationId: String, val organizationName: String, val role: String)

@Serializable
internal class OrganizationResponse(val id: String, val name: String, val version: Int)

@Serializable
internal class DepartmentResponse(val id: String, val organizationId: String, val parentId: String?, val name: String, val version: Int)

@Serializable
internal class CreateDepartmentRequest(val name: String, val parentId: String?)

@Serializable
internal class UpdateDepartmentRequest(val name: String, val parentId: String?, val version: Int)

@Serializable
internal class OrganizationMemberResponse(
    val id: String,
    val userId: String,
    val displayName: String,
    val role: String,
    val departmentId: String? = null,
    val version: Int? = null,
)

@Serializable
internal class CreateMembershipRequest(val userId: String, val role: String, val departmentId: String?)

@Serializable
internal class UpdateMembershipRequest(val role: String, val departmentId: String?, val version: Int)

@Serializable
internal class UpdateOrganizationRequest(val name: String, val version: Int)

@Serializable
internal class InviteStaffRequest(val email: String, val role: String)

@Serializable
internal class InvitationReceiptResponse(val id: String, val role: String, val expiresAt: String)
