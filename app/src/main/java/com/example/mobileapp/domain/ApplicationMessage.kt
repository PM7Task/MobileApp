package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal val AuthContext.canReadCandidateMessages: Boolean
    get() = role == UserRole.Candidate && organizationId == null && membershipId == null

internal val AuthContext.canReadRecruiterMessages: Boolean
    get() = role == UserRole.Hr && organizationId != null && membershipId != null

internal enum class MessageDirection(val wireName: String) {
    ToCandidate("toCandidate"), ToRecruiter("toRecruiter"),
}

internal enum class MessageOrder(val wireName: String) {
    Recent("-createdAt"), Oldest("createdAt"),
}

internal data class MessageQuery(val search: String = "", val order: MessageOrder = MessageOrder.Recent) {
    val valid get() = search.length <= 128 && '\u0000' !in search
}

internal data class ApplicationMessage(
    val id: UUID, val applicationId: UUID, val replyToId: UUID?, val direction: MessageDirection,
    val subject: String, val body: String, val createdAt: Instant,
) {
    fun canReply(context: AuthContext) = when (direction) {
        MessageDirection.ToCandidate -> context.canReadCandidateMessages
        MessageDirection.ToRecruiter -> context.canReadRecruiterMessages
    }
}

internal data class MessageFollowUp(
    val messageId: UUID, val applicationId: UUID, val version: Int,
    val dueAt: Instant, val updatedAt: Instant, val completedAt: Instant?,
)

internal data class MessageRef(val applicationId: UUID, val messageId: UUID)

internal data class FollowUpChange(val current: MessageFollowUp?, val dueAt: Instant?) {
    val complete: Boolean get() = dueAt == null
}

internal enum class MessageEmailStatus(val wireName: String) {
    Pending("pending"), Sent("sent"), Failed("failed"),
}

internal data class MessageEmailDelivery(val status: MessageEmailStatus, val sentAt: Instant?)

internal data class MessageDelivery(
    val messageId: UUID, val deliveredAt: Instant, val email: MessageEmailDelivery? = null,
)

internal sealed interface MessageDraft {
    val sendEmail: Boolean

    data class Text(val subject: String, val body: String, override val sendEmail: Boolean = false) : MessageDraft
    data class Template(val reference: VersionedTemplateRef, override val sendEmail: Boolean = false) : MessageDraft
}

internal fun validMessageSubject(subject: String) = subject.isNotBlank() && subject.length <= 250 &&
    subject.none { it.isISOControl() || it == '\u2028' || it == '\u2029' }

internal fun validMessageBody(body: String) = body.isNotBlank() && body.length <= 8000 &&
    body.none { it.isISOControl() && it != '\r' && it != '\n' && it != '\t' }
