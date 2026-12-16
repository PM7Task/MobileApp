package com.example.mobileapp.data

import com.example.mobileapp.domain.CommunicationEvent
import com.example.mobileapp.domain.CommunicationEventKind
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class CommunicationEventBody(
    val kind: String, val resourceId: String, val occurredAt: String, val version: Int?,
) {
    fun toEvent(role: UserRole): CommunicationEvent {
        val type = requireNotNull(CommunicationEventKind.entries.firstOrNull { it.wireName == kind })
        val id = parseUuid(resourceId)
        require(type.visibleTo(role) && type.acceptsVersion(version) && id != UUID(0, 0))
        return CommunicationEvent(type, id, Instant.parse(occurredAt), version)
    }
}
