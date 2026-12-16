package com.example.mobileapp.domain

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

internal val AuthContext.canReadCandidateOnboarding: Boolean
    get() = role == UserRole.Candidate && organizationId == null && membershipId == null

internal val AuthContext.canReadStaffOnboarding: Boolean
    get() = organizationId != null && membershipId != null && (role == UserRole.Hr || role == UserRole.HiringManager)

internal enum class OnboardingStatus(val wireName: String) {
    Planned("planned"),
    InProgress("inProgress"),
    Ready("ready"),
    Started("started"),
    NoShow("noShow"),
    Cancelled("cancelled"),
}

internal enum class OnboardingOrder(val wireName: String) {
    Earliest("startDate"), Latest("-startDate"),
}

internal data class OnboardingQuery(
    val search: String = "", val status: OnboardingStatus? = null, val order: OnboardingOrder = OnboardingOrder.Earliest,
) {
    val valid: Boolean get() = search.length <= 128 && '\u0000' !in search
}

internal data class Onboarding(
    val id: UUID, val applicationId: UUID, val vacancyTitle: String, val startDate: LocalDate,
    val status: OnboardingStatus, val createdAt: Instant,
)

internal data class StaffOnboarding(val summary: Onboarding, val offerId: UUID, val version: Int)
