package com.example.mobileapp.data

import com.example.mobileapp.domain.ApplicationMessage
import com.example.mobileapp.domain.MessageDelivery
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
    val template: MessageTemplateReferenceBody? = null, val subject: String? = null, val body: String? = null,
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
internal class ApplicationMessageDeliveryBody(val messageId: String, val channel: String, val status: String, val deliveredAt: String) {
    fun toDelivery(): MessageDelivery {
        require(channel == "inApp" && status == "delivered")
        return MessageDelivery(messageUuid(messageId), Instant.parse(deliveredAt))
    }
}

internal fun MessageDraft.toRequest() = when (this) {
    is MessageDraft.Text -> SendMessageBody(subject = subject.trim(), body = body.trim())
    is MessageDraft.Template -> SendMessageBody(template = MessageTemplateReferenceBody(reference.id.toString(), reference.version))
}

private fun messageUuid(raw: String): UUID = parseUuid(raw).also { require(it != UUID(0, 0)) }
