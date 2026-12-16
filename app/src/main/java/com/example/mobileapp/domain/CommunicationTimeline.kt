package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal val AuthContext.canReadCommunicationTimeline: Boolean
    get() = canReadCandidateMessages || canReadApplicationComments

internal enum class CommunicationOrder(val wireName: String) {
    Recent("-occurredAt"), Oldest("occurredAt"),
}

internal enum class CommunicationEventKind(val wireName: String) {
    MessageSent("messageSent"),
    MessageReplied("messageReplied"),
    CommentAdded("commentAdded"),
    FollowUpScheduled("followUpScheduled"),
    FollowUpRescheduled("followUpRescheduled"),
    FollowUpCompleted("followUpCompleted");

    fun visibleTo(role: UserRole) = when (role) {
        UserRole.Hr -> true
        UserRole.HiringManager -> this == CommentAdded
        UserRole.Candidate -> this == MessageSent || this == MessageReplied
        else -> false
    }

    fun acceptsVersion(version: Int?) = when (this) {
        MessageSent, MessageReplied, CommentAdded -> version == null
        FollowUpScheduled -> version == 1
        FollowUpRescheduled, FollowUpCompleted -> version != null && version >= 2
    }
}

internal data class CommunicationEvent(
    val kind: CommunicationEventKind, val resourceId: UUID, val occurredAt: Instant, val version: Int?,
)
