package com.example.mobileapp.domain

import java.time.Instant
import java.net.URI
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

internal val StaffApplication.canScheduleInterview get() = stage == ApplicationStage.Interview && canTransfer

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
    val startAt: Instant?,
    val endAt: Instant?,
    val status: InterviewStatus,
    val mode: InterviewMode,
    val location: String,
    val version: Int,
    val allowedActions: Set<String>,
    val interviewerMembershipIds: List<UUID> = emptyList(),
    val noShowReason: String? = null,
)

internal enum class InterviewAction(val wireName: String, val outcome: InterviewStatus, val requiresReason: Boolean = false) {
    Confirm("confirm", InterviewStatus.Confirmed),
    Cancel("cancel", InterviewStatus.Cancelled, true),
    Reschedule("reschedule", InterviewStatus.Scheduled, true),
    Complete("complete", InterviewStatus.Completed),
    NoShow("noShow", InterviewStatus.NoShow, true);

    fun isAllowed(role: UserRole, interview: Interview): Boolean = wireName in interview.allowedActions && when (this) {
        Confirm -> role == UserRole.Candidate
        Cancel -> role == UserRole.Candidate || role == UserRole.Hr
        Reschedule, Complete, NoShow -> role == UserRole.Hr
    }
}

internal data class InterviewChange(
    val action: InterviewAction,
    val reason: String = "",
    val startAt: Instant? = null,
    val endAt: Instant? = null,
) {
    fun isValid(interview: Interview, now: Instant): Boolean {
        if (interview.id == UUID(0, 0) || interview.version !in 1 until Int.MAX_VALUE) return false
        if (action.requiresReason && (reason.isBlank() || reason.length > 1000 || '\u0000' in reason)) return false
        return if (action == InterviewAction.Reschedule) hasValidNewTime(interview, now) else startAt == null && endAt == null
    }

    fun hasValidNewTime(interview: Interview, now: Instant): Boolean =
        startAt != null && endAt != null && startAt > now && endAt > startAt &&
            (startAt != interview.startAt || endAt != interview.endAt)
}

internal data class InterviewSlot(val id: UUID, val startAt: Instant, val endAt: Instant, val available: Boolean, val version: Int)

internal data class InterviewSchedule(
    val applicationId: UUID,
    val startAt: Instant?,
    val endAt: Instant?,
    val mode: InterviewMode,
    val location: String,
    val interviewerMembershipIds: List<UUID>,
) {
    fun isValid(now: Instant): Boolean =
        applicationId != UUID(0, 0) && validTimes(now) && interviewLocationValid(mode, location) &&
            interviewerMembershipIds.size in 1..10 && interviewerMembershipIds.none { it == UUID(0, 0) } &&
            interviewerMembershipIds.toSet().size == interviewerMembershipIds.size

    private fun validTimes(now: Instant) = if (startAt == null) endAt == null else endAt != null && startAt >= now && endAt > startAt
}

internal fun interviewLocationValid(mode: InterviewMode, location: String): Boolean {
    val value = location.trim()
    if (value.isEmpty() || location.length > 1000 || '\u0000' in location) return false
    if (mode == InterviewMode.InPerson) return true
    val uri = runCatching { URI(value) }.getOrNull() ?: return false
    return uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank() && uri.rawUserInfo == null
}
