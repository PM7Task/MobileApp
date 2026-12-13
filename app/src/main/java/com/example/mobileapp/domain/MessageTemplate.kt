package com.example.mobileapp.domain

import java.time.Instant

internal val AuthContext.canReadMessageTemplates: Boolean
    get() = organizationId != null && membershipId != null && (role == UserRole.Admin || role == UserRole.Hr)

internal enum class MessageTemplateOrder(val wireName: String) {
    Recent("-updatedAt"), Oldest("updatedAt"),
}

internal data class MessageTemplateDraft(val name: String = "", val subject: String = "", val body: String = "") {
    val valid: Boolean get() = name.isSingleLine(160) && subject.isSingleLine(250) &&
        body.isNotBlank() && body.length <= 8000 && '\u0000' !in body &&
        hasValidMessagePlaceholders(subject) && hasValidMessagePlaceholders(body)

    fun normalized() = copy(name = name.trim(), subject = subject.trim(), body = body.trim())
}

private fun String.isSingleLine(limit: Int) = isNotBlank() && length <= limit &&
    none { it.isISOControl() || it == '\u2028' || it == '\u2029' }

private val messagePlaceholders = setOf("candidateName", "vacancyTitle", "organizationName")

internal fun hasValidMessagePlaceholders(text: String): Boolean {
    var from = 0
    while (true) {
        val open = text.indexOf("{{", from)
        val close = text.indexOf("}}", from)
        if (open < 0 || close < open + 2) return open < 0 && close < 0
        if (text.substring(open + 2, close) !in messagePlaceholders) return false
        from = close + 2
    }
}

internal data class MessageTemplateSummary(val ref: VersionedTemplateRef, val name: String, val updatedAt: Instant)

internal data class MessageTemplate(
    override val ref: VersionedTemplateRef, val createdAt: Instant, override val draft: MessageTemplateDraft,
) : VersionedTemplate<MessageTemplateDraft>
