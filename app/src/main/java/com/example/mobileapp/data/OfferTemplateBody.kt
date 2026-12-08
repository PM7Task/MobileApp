package com.example.mobileapp.data

import com.example.mobileapp.domain.OfferTemplate
import com.example.mobileapp.domain.OfferTemplateDraft
import com.example.mobileapp.domain.OfferTemplateSummary
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class OfferTemplateDraftBody(val name: String, val compensationMinor: Long, val currency: String, val conditions: String)

@Serializable
internal class UpdateOfferTemplateBody(val version: Int, val draft: OfferTemplateDraftBody)

@Serializable
internal class OfferTemplateSummaryBody(val id: String, val name: String, val version: Int, val updatedAt: String) {
    fun toSummary(): OfferTemplateSummary {
        require(name.isNotBlank())
        return OfferTemplateSummary(offerRef(id, version), name, Instant.parse(updatedAt))
    }
}

@Serializable
internal class OfferTemplateBody(val id: String, val version: Int, val createdAt: String, val draft: OfferTemplateDraftBody) {
    fun toTemplate(): OfferTemplate {
        val input = OfferTemplateDraft(draft.name, draft.compensationMinor, draft.currency, draft.conditions)
        require(input.valid)
        return OfferTemplate(offerRef(id, version), Instant.parse(createdAt), input)
    }
}

internal fun OfferTemplateDraft.toOfferBody() = OfferTemplateDraftBody(name, compensationMinor, currency, conditions)

private fun offerRef(id: String, version: Int): VersionedTemplateRef {
    val parsed = parseUuid(id)
    require(parsed != UUID(0, 0) && version > 0)
    return VersionedTemplateRef(parsed, version)
}
