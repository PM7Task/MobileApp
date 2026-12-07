package com.example.mobileapp.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

internal val UserRole.canReadInterviews: Boolean get() = this != UserRole.Admin

internal enum class InterviewStatus(val wireName: String) {
    Scheduled("scheduled"), Confirmed("confirmed"), Completed("completed"), Cancelled("cancelled"), NoShow("noShow"),
}

internal enum class InterviewMode(val wireName: String) {
    Online("online"), InPerson("inPerson"),
}

internal data class InterviewWindow(val from: Instant? = null, val to: Instant? = null) {
    companion object {
        fun days(first: LocalDate, until: LocalDate, zone: ZoneId) =
            InterviewWindow(first.atStartOfDay(zone).toInstant(), until.atStartOfDay(zone).toInstant())
    }
}

internal data class Interview(
    val id: UUID,
    val applicationId: UUID,
    val startAt: Instant,
    val endAt: Instant,
    val status: InterviewStatus,
    val mode: InterviewMode,
    val location: String,
    val version: Int,
    val allowedActions: Set<String>,
    val interviewerMembershipIds: List<UUID> = emptyList(),
)
