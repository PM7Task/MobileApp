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
    val status: OnboardingStatus, val createdAt: Instant, val contacts: List<OnboardingContact> = emptyList(),
    val startedAt: Instant? = null,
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

internal const val MAX_ONBOARDING_CONTACTS = 5

internal data class OnboardingContact(val name: String = "", val email: String? = null, val phone: String? = null) {
    fun normalized() = copy(name = name.trim(), email = email?.trim()?.takeIf(String::isNotEmpty),
        phone = phone?.trim()?.takeIf(String::isNotEmpty))

    val valid: Boolean get() {
        val address = email
        val number = phone
        return name.length <= 160 && validMessageSubject(name) && (address != null || number != null) &&
            (address == null || address.length <= 254 && validMessageSubject(address) &&
                address.indexOf('@') in 1 until address.lastIndex && address.indexOf('@') == address.lastIndexOf('@')) &&
            (number == null || number.length <= 40 && phoneCharacters.matches(number) && number.any { it in '0'..'9' })
    }

    private companion object {
        val phoneCharacters = Regex("[+0-9() .-]+")
    }
}

internal data class OnboardingDetailsChanges(
    val startDate: LocalDate? = null, val contacts: List<OnboardingContact>? = null,
) {
    val valid: Boolean get() = (startDate != null || contacts != null) &&
        (startDate == null || startDate.year in 1..9999) &&
        (contacts == null || contacts.size <= MAX_ONBOARDING_CONTACTS && contacts.all { it.normalized().valid })
}

internal const val MAX_ONBOARDING_NO_SHOW_REASON = 1000

internal fun validOnboardingNoShowReason(reason: String): Boolean =
    reason.isNotBlank() && reason.length <= MAX_ONBOARDING_NO_SHOW_REASON && '\u0000' !in reason

internal data class OnboardingNoShow(val at: Instant, val reason: String)

internal data class StaffOnboarding(
    val summary: Onboarding, val offerId: UUID, val version: Int, val noShow: OnboardingNoShow? = null,
) {
    fun canConfirmStart(todayUtc: LocalDate): Boolean = summary.startDate <= todayUtc &&
        (summary.status == OnboardingStatus.Planned || summary.status == OnboardingStatus.Ready)

    fun canRecordNoShow(todayUtc: LocalDate): Boolean =
        summary.status.canEditChecklist && summary.startDate <= todayUtc
}
