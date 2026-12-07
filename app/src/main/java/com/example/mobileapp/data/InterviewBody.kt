package com.example.mobileapp.data

import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewMode
import com.example.mobileapp.domain.InterviewStatus
import com.example.mobileapp.domain.InterviewSlot
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class InterviewBody(
    val id: String,
    val applicationId: String,
    val startAt: String?,
    val endAt: String?,
    val status: String,
    val mode: String,
    val locationOrJoinUrl: String,
    val version: Int,
    val allowedActions: List<String>,
    val interviewerMembershipIds: List<String> = emptyList(),
    val noShowReason: String? = null,
)

@Serializable
internal class ScheduleInterviewBody(
    val applicationId: String,
    val startAt: String?,
    val endAt: String?,
    val mode: String,
    val locationOrJoinUrl: String,
    val interviewerMembershipIds: List<String>,
)

@Serializable
internal class InterviewSlotBody(val id: String, val startAt: String, val endAt: String, val available: Boolean, val version: Int)

@Serializable
internal class PublishInterviewSlotBody(val startAt: String, val endAt: String)

@Serializable
internal class InterviewVersionBody(val version: Int)

@Serializable
internal class InterviewReasonBody(val version: Int, val reason: String)

@Serializable
internal class RescheduleInterviewBody(val version: Int, val startAt: String, val endAt: String, val reason: String)

@Serializable
internal class InterviewLifecycleBody(val id: String, val status: String, val version: Int, val startAt: String?, val endAt: String?)

@Serializable
internal class BookInterviewBody(val slotId: String)

@Serializable
internal class InterviewBookingBody(val interviewId: String, val slotId: String, val startAt: String, val endAt: String, val version: Int)

internal fun InterviewSlotBody.toSlot(): InterviewSlot {
    val slot = parseUuid(id)
    val start = Instant.parse(startAt)
    val end = Instant.parse(endAt)
    require(slot != UUID(0, 0) && end > start && version > 0)
    return InterviewSlot(slot, start, end, available, version)
}

internal fun InterviewBody.toInterview(role: UserRole): Interview {
    val interviewId = parseUuid(id)
    val application = parseUuid(applicationId)
    val start = startAt?.let(Instant::parse)
    val end = endAt?.let(Instant::parse)
    require(interviewId != UUID(0, 0) && application != UUID(0, 0) && version > 0 && locationOrJoinUrl.isNotBlank())
    require(if (start == null) end == null else end != null && start < end)
    val interviewers = if (role == UserRole.Hr || role == UserRole.HiringManager) {
        interviewerMembershipIds.map(::parseUuid)
    } else emptyList()
    return Interview(
        interviewId, application, start, end, InterviewStatus.entries.firstOrNull { it.wireName == status }
            ?: throw IllegalArgumentException("Unknown interview status"),
        InterviewMode.entries.firstOrNull { it.wireName == mode } ?: throw IllegalArgumentException("Unknown interview mode"),
        locationOrJoinUrl, version, allowedActions.toSet(), interviewers,
        noShowReason.takeIf { role == UserRole.Hr || role == UserRole.HiringManager },
    )
}
