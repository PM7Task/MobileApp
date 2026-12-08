package com.example.mobileapp.domain

import java.time.Instant

internal val AuthContext.canReadOfferTemplates: Boolean
    get() = organizationId != null && membershipId != null && (role == UserRole.Admin || role == UserRole.Hr)

internal enum class OfferTemplateOrder(val wireName: String) {
    Recent("-updatedAt"), Oldest("updatedAt"), Name("name"), NameDescending("-name"),
}

internal data class OfferTemplateDraft(
    val name: String = "", val compensationMinor: Long = 0, val currency: String = "", val conditions: String = "",
) {
    val valid: Boolean get() = name.isNotBlank() && name.length <= 160 && '\u0000' !in name &&
        compensationMinor > 0 && currency.matches(Regex("[A-Z]{3}")) &&
        conditions.isNotBlank() && conditions.length <= 8000 && '\u0000' !in conditions

    fun normalized(): OfferTemplateDraft = copy(name = name.trim(), conditions = conditions.trim())
}

internal data class OfferTemplateSummary(val ref: VersionedTemplateRef, val name: String, val updatedAt: Instant)

internal data class OfferTemplate(
    override val ref: VersionedTemplateRef, val createdAt: Instant, override val draft: OfferTemplateDraft,
) : VersionedTemplate<OfferTemplateDraft>
