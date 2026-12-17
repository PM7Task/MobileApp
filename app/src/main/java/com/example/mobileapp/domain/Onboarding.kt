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

internal val OnboardingStatus.canEditChecklist: Boolean
    get() = this == OnboardingStatus.Planned || this == OnboardingStatus.InProgress || this == OnboardingStatus.Ready

internal enum class OnboardingTaskOrder(val wireName: String) {
    Oldest("createdAt"), Latest("-createdAt"),
}

internal data class OnboardingTaskQuery(val search: String = "", val order: OnboardingTaskOrder = OnboardingTaskOrder.Oldest) {
    val valid: Boolean get() = search.length <= 128 && '\u0000' !in search
}

internal data class OnboardingTask(
    val id: UUID, val assigneeMembershipId: UUID, val title: String, val required: Boolean, val dueDate: LocalDate?,
    val createdAt: Instant, val completedAt: Instant?, val version: Int,
) {
    fun canChangeCompletion(context: AuthContext): Boolean = context.canReadStaffOnboarding &&
        (context.role == UserRole.Hr || context.membershipId == assigneeMembershipId)
}

internal data class NewOnboardingTask(val title: String, val assignee: UUID, val required: Boolean, val dueDate: LocalDate?) {
    val valid: Boolean get() = validMessageSubject(title) && assignee != UUID(0, 0) && (dueDate == null || dueDate.year in 1..9999)
}

internal data class StaffOnboarding(val summary: Onboarding, val offerId: UUID, val version: Int)
