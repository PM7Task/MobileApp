package com.example.mobileapp.data

import com.example.mobileapp.domain.AccountNotification
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class AccountNotificationBody(
    val id: String,
    val type: String,
    val title: String,
    val body: String,
    val entityType: String,
    val entityId: String?,
    val createdAt: String,
    val readAt: String?,
) {
    fun toNotification(): AccountNotification {
        val notificationId = parseUuid(id)
        val targetId = entityId?.let(::parseUuid)
        require(notificationId != UUID(0, 0) && targetId != UUID(0, 0) && title.isNotBlank() && type.isNotBlank())
        return AccountNotification(notificationId, type, title, body, entityType, targetId, Instant.parse(createdAt),
            readAt?.let(Instant::parse))
    }
}
