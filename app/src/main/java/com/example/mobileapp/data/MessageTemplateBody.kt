package com.example.mobileapp.data

import com.example.mobileapp.domain.MessageTemplate
import com.example.mobileapp.domain.MessageTemplateDraft
import com.example.mobileapp.domain.MessageTemplateSummary
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class MessageTemplateDraftBody(val name: String, val subject: String, val body: String)

@Serializable
internal class UpdateMessageTemplateBody(val version: Int, val draft: MessageTemplateDraftBody)

@Serializable
internal class MessageTemplateSummaryBody(val id: String, val name: String, val version: Int, val updatedAt: String) {
    fun toSummary(): MessageTemplateSummary {
        require(name.isNotBlank())
        return MessageTemplateSummary(messageRef(id, version), name, Instant.parse(updatedAt))
    }
}

@Serializable
internal class MessageTemplateBody(val id: String, val version: Int, val createdAt: String, val draft: MessageTemplateDraftBody) {
    fun toTemplate(): MessageTemplate {
        val input = MessageTemplateDraft(draft.name, draft.subject, draft.body)
        require(input.valid)
        return MessageTemplate(messageRef(id, version), Instant.parse(createdAt), input)
    }
}

internal fun MessageTemplateDraft.toMessageBody() = MessageTemplateDraftBody(name, subject, body)

private fun messageRef(id: String, version: Int): VersionedTemplateRef {
    val parsed = parseUuid(id)
    require(parsed != UUID(0, 0) && version > 0)
    return VersionedTemplateRef(parsed, version)
}
