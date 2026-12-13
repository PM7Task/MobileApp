package com.example.mobileapp.data

import com.example.mobileapp.domain.ApplicationComment
import com.example.mobileapp.domain.CommentDraft
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class CreateApplicationCommentBody(val body: String, val mentionMembershipIds: List<String>)

@Serializable
internal class ApplicationCommentBody(
    val id: String, val applicationId: String, val authorMembershipId: String,
    val body: String, val mentionMembershipIds: List<String>, val createdAt: String,
) {
    fun toComment(): ApplicationComment {
        val mentions = mentionMembershipIds.map(::commentUuid).toSet()
        require(mentions.size == mentionMembershipIds.size && CommentDraft(body, mentions).valid)
        return ApplicationComment(commentUuid(id), commentUuid(applicationId), commentUuid(authorMembershipId),
            body, mentions, Instant.parse(createdAt))
    }
}

private fun commentUuid(raw: String): UUID = parseUuid(raw).also { require(it != UUID(0, 0)) }
