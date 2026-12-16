package com.example.mobileapp.data

import com.example.mobileapp.domain.ApplicationMessage
import com.example.mobileapp.domain.MessageDelivery
import com.example.mobileapp.domain.MessageEmailDelivery
import com.example.mobileapp.domain.MessageEmailStatus
import com.example.mobileapp.domain.MessageDirection
import com.example.mobileapp.domain.MessageDraft
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.domain.validMessageBody
import com.example.mobileapp.domain.validMessageSubject
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class MessageTemplateReferenceBody(val id: String, val version: Int)

@Serializable
internal class SendMessageBody(
    val template: MessageTemplateReferenceBody?, val subject: String?, val body: String?, val sendEmail: Boolean = false,
)

@Serializable
internal class ReplyMessageBody(val body: String)

@Serializable
internal class ApplicationMessageBody(
    val id: String, val applicationId: String, val replyToId: String?, val direction: String,
    val subject: String, val body: String, val createdAt: String,
) {
    fun toMessage(): ApplicationMessage {
        val messageId = messageUuid(id)
        val parent = replyToId?.let(::messageUuid)
        val flow = requireNotNull(MessageDirection.entries.firstOrNull { it.wireName == direction })
        require(parent != messageId && validMessageSubject(subject) && validMessageBody(body))
        return ApplicationMessage(messageId, messageUuid(applicationId), parent, flow, subject, body, Instant.parse(createdAt))
    }
}

@Serializable
internal class MessageEmailDeliveryBody(val status: String, val sentAt: String?) {
    fun toEmailDelivery(): MessageEmailDelivery {
        val emailStatus = requireNotNull(MessageEmailStatus.entries.firstOrNull { it.wireName == status })
        val sent = sentAt?.let(Instant::parse)
        require((emailStatus == MessageEmailStatus.Sent) == (sent != null))
        return MessageEmailDelivery(emailStatus, sent)
    }
}

@Serializable
internal class ApplicationMessageDeliveryBody(
    val messageId: String, val channel: String, val status: String, val deliveredAt: String,
    val email: MessageEmailDeliveryBody? = null,
) {
    fun toDelivery(includeEmail: Boolean): MessageDelivery {
        require(channel == "inApp" && status == "delivered")
        val emailDelivery = if (includeEmail) email?.toEmailDelivery() else null
        return MessageDelivery(messageUuid(messageId), Instant.parse(deliveredAt), emailDelivery)
    }
}

internal fun MessageDraft.toRequest() = when (this) {
    is MessageDraft.Text -> SendMessageBody(null, subject.trim(), body.trim(), sendEmail)
    is MessageDraft.Template -> SendMessageBody(
        MessageTemplateReferenceBody(reference.id.toString(), reference.version), null, null, sendEmail,
    )
}

private fun messageUuid(raw: String): UUID = parseUuid(raw).also { require(it != UUID(0, 0)) }
