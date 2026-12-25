package com.example.mobileapp.data

import com.example.mobileapp.domain.Onboarding
import com.example.mobileapp.domain.OnboardingContact
import com.example.mobileapp.domain.OnboardingNoShow
import com.example.mobileapp.domain.validOnboardingNoShowReason
import com.example.mobileapp.domain.MAX_ONBOARDING_CONTACTS
import com.example.mobileapp.domain.OnboardingStatus
import com.example.mobileapp.domain.OnboardingTask
import com.example.mobileapp.domain.validMessageSubject
import com.example.mobileapp.domain.StaffOnboarding
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class CandidateOnboardingBody(
    val id: String, val applicationId: String, val vacancyTitle: String, val startDate: String,
    val status: String, val createdAt: String, val contacts: List<OnboardingContactBody> = emptyList(),
    val startedAt: String? = null,
) {
    fun toOnboarding(): Onboarding = onboarding(id, applicationId, vacancyTitle, startDate, status, createdAt, contacts, startedAt)
}

@Serializable
internal class StaffOnboardingBody(
    val id: String, val applicationId: String, val offerId: String, val vacancyTitle: String, val startDate: String,
    val status: String, val version: Int, val createdAt: String, val contacts: List<OnboardingContactBody> = emptyList(),
    val startedAt: String? = null,
    val noShowAt: String? = null, val noShowReason: String? = null,
) {
    fun toStaffOnboarding(): StaffOnboarding {
        require(version > 0)
        val summary = onboarding(id, applicationId, vacancyTitle, startDate, status, createdAt, contacts, startedAt)
        require((noShowAt == null) == (noShowReason == null))
        val noShow = noShowAt?.let { time ->
            val reason = requireNotNull(noShowReason)
            require(summary.status == OnboardingStatus.NoShow && validOnboardingNoShowReason(reason))
            OnboardingNoShow(Instant.parse(time), reason)
        }
        return StaffOnboarding(summary, onboardingId(offerId), version, noShow)
    }
}

private fun onboarding(
    id: String, applicationId: String, title: String, date: String, status: String, createdAt: String,
    contacts: List<OnboardingContactBody>, startedAt: String?,
): Onboarding {
    require(title.isNotBlank() && contacts.size <= MAX_ONBOARDING_CONTACTS)
    val state = requireNotNull(OnboardingStatus.entries.firstOrNull { it.wireName == status })
    return Onboarding(onboardingId(id), onboardingId(applicationId), title, LocalDate.parse(date), state, Instant.parse(createdAt),
        contacts.map { it.toContact() }, startedAt?.let(Instant::parse).also {
            require(it == null || state == OnboardingStatus.Started)
        })
}

@Serializable
internal class OnboardingContactBody(val name: String, val email: String? = null, val phone: String? = null) {
    fun toContact(): OnboardingContact = OnboardingContact(name, email, phone).also { require(it.valid) }
}

@Serializable
internal class ConfirmOnboardingStartBody(val version: Int)

@Serializable
internal class OnboardingNoShowBody(val version: Int, val reason: String)

@Serializable
internal class UpdateOnboardingBody(
    val version: Int, val startDate: String? = null, val contacts: List<OnboardingContactBody>? = null,
)

@Serializable
internal class CreateOnboardingTaskBody(
    val title: String, val assigneeMembershipId: String, val required: Boolean, val dueDate: String? = null,
)

@Serializable
internal class CompleteOnboardingTaskBody(val version: Int, val completed: Boolean)

@Serializable
internal class OnboardingTaskBody(
    val id: String, val assigneeMembershipId: String, val title: String, val required: Boolean, val dueDate: String?,
    val createdAt: String, val completedAt: String?, val version: Int,
) {
    fun toTask(): OnboardingTask {
        require(version > 0 && validMessageSubject(title))
        return OnboardingTask(onboardingId(id), onboardingId(assigneeMembershipId), title, required,
            dueDate?.let(LocalDate::parse), Instant.parse(createdAt), completedAt?.let(Instant::parse), version)
    }
}

private fun onboardingId(value: String): UUID = parseUuid(value).also { require(it != UUID(0, 0)) }
