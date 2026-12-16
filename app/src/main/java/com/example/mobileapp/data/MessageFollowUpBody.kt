package com.example.mobileapp.data

import com.example.mobileapp.domain.MessageFollowUp
import com.example.mobileapp.domain.MessageRef
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal class SaveMessageFollowUpBody(val dueAt: String?, val version: Int? = null, val complete: Boolean = false)

@Serializable
internal class MessageFollowUpBody(
    val messageId: String, val applicationId: String, val version: Int,
    val dueAt: String, val updatedAt: String, val completedAt: String?,
) {
    fun toFollowUp(expected: MessageRef): MessageFollowUp {
        require(parseUuid(messageId) == expected.messageId && parseUuid(applicationId) == expected.applicationId && version > 0)
        val updated = Instant.parse(updatedAt)
        val completed = completedAt?.let(Instant::parse)
        require(completed == null || completed == updated)
        return MessageFollowUp(expected.messageId, expected.applicationId, version, Instant.parse(dueAt), updated, completed)
    }
}
