package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal const val MAX_COMMENT_LENGTH = 4000

internal val AuthContext.canReadApplicationComments: Boolean
    get() = organizationId != null && membershipId != null && (role == UserRole.Hr || role == UserRole.HiringManager)

internal data class ApplicationComment(
    val id: UUID, val applicationId: UUID, val authorMembershipId: UUID, val body: String,
    val mentionMembershipIds: Set<UUID>, val createdAt: Instant,
)

internal data class CommentDraft(val body: String = "", val mentions: Set<UUID> = emptySet()) {
    val valid: Boolean get() = body.length <= MAX_COMMENT_LENGTH && validMessageBody(body) &&
        mentions.size <= 10 && UUID(0, 0) !in mentions
}

internal data class CommentParticipant(val id: UUID, val role: UserRole)

internal fun StaffVacancyDetails.commentParticipants(): List<CommentParticipant> {
    val manager = managerMembershipId?.let { CommentParticipant(it, UserRole.HiringManager) }
    val recruiter = (owners - listOfNotNull(managerMembershipId).toSet()).singleOrNull()
        ?.let { CommentParticipant(it, UserRole.Hr) }
    return listOfNotNull(recruiter, manager)
}
