package com.example.mobileapp.data

import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewMode
import com.example.mobileapp.domain.InterviewStatus
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class InterviewBody(
    val id: String,
    val applicationId: String,
    val startAt: String,
    val endAt: String,
    val status: String,
    val mode: String,
    val locationOrJoinUrl: String,
    val version: Int,
    val allowedActions: List<String>,
    val interviewerMembershipIds: List<String> = emptyList(),
)

internal fun InterviewBody.toInterview(role: UserRole): Interview {
    val interviewId = parseUuid(id)
    val application = parseUuid(applicationId)
    val start = Instant.parse(startAt)
    val end = Instant.parse(endAt)
    require(interviewId != UUID(0, 0) && application != UUID(0, 0) && start < end && version > 0 &&
        locationOrJoinUrl.isNotBlank())
    val interviewers = if (role == UserRole.Hr || role == UserRole.HiringManager) {
        interviewerMembershipIds.map(::parseUuid)
    } else emptyList()
    return Interview(
        interviewId, application, start, end, InterviewStatus.entries.firstOrNull { it.wireName == status }
            ?: throw IllegalArgumentException("Unknown interview status"),
        InterviewMode.entries.firstOrNull { it.wireName == mode } ?: throw IllegalArgumentException("Unknown interview mode"),
        locationOrJoinUrl, version, allowedActions.toSet(), interviewers,
    )
}
