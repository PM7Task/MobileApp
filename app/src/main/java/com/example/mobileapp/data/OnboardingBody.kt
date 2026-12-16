package com.example.mobileapp.data

import com.example.mobileapp.domain.Onboarding
import com.example.mobileapp.domain.OnboardingStatus
import com.example.mobileapp.domain.StaffOnboarding
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class CandidateOnboardingBody(
    val id: String, val applicationId: String, val vacancyTitle: String, val startDate: String,
    val status: String, val createdAt: String,
) {
    fun toOnboarding(): Onboarding = onboarding(id, applicationId, vacancyTitle, startDate, status, createdAt)
}

@Serializable
internal class StaffOnboardingBody(
    val id: String, val applicationId: String, val offerId: String, val vacancyTitle: String, val startDate: String,
    val status: String, val version: Int, val createdAt: String,
) {
    fun toStaffOnboarding(): StaffOnboarding {
        require(version > 0)
        return StaffOnboarding(onboarding(id, applicationId, vacancyTitle, startDate, status, createdAt), onboardingId(offerId), version)
    }
}

private fun onboarding(
    id: String, applicationId: String, title: String, date: String, status: String, createdAt: String,
): Onboarding {
    require(title.isNotBlank())
    val state = requireNotNull(OnboardingStatus.entries.firstOrNull { it.wireName == status })
    return Onboarding(onboardingId(id), onboardingId(applicationId), title, LocalDate.parse(date), state, Instant.parse(createdAt))
}

private fun onboardingId(value: String): UUID = parseUuid(value).also { require(it != UUID(0, 0)) }
