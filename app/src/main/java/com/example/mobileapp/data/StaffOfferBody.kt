package com.example.mobileapp.data

import com.example.mobileapp.domain.CreateStaffOffer
import com.example.mobileapp.domain.OfferChanges
import com.example.mobileapp.domain.OfferRevision
import com.example.mobileapp.domain.OfferStatus
import com.example.mobileapp.domain.OfferTerms
import com.example.mobileapp.domain.StaffOffer
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class OfferTemplateReferenceBody(val id: String, val version: Int) {
    fun toRef() = VersionedTemplateRef(offerId(id), version.also { require(it > 0) })
}

@Serializable
internal class OfferTermsBody(val compensationMinor: Long, val currency: String, val conditions: String)

@Serializable
internal class CreateStaffOfferBody(
    val applicationId: String, val startDate: String, val expiresAt: String?,
    val template: OfferTemplateReferenceBody?, val terms: OfferTermsBody?,
)

@Serializable
internal class UpdateStaffOfferBody(val version: Int, val startDate: String, val expiresAt: String?, val terms: OfferTermsBody?)

@Serializable
internal class StaffOfferBody(
    val id: String, val applicationId: String, val version: Int, val revision: Int, val status: String,
    val compensationMinor: Long, val currency: String, val conditions: String, val startDate: String, val expiresAt: String?,
    val allowedActions: List<String>, val template: OfferTemplateReferenceBody?,
) {
    fun toOffer(): StaffOffer {
        val state = requireNotNull(OfferStatus.entries.firstOrNull { it.wireName == status })
        require(revision in 1..version && ("editDraft" !in allowedActions || state == OfferStatus.Draft))
        return StaffOffer(offerId(id), offerId(applicationId), version, revision, state,
            offerTerms(compensationMinor, currency, conditions), LocalDate.parse(startDate), expiresAt?.let(Instant::parse),
            template?.toRef(), "editDraft" in allowedActions)
    }
}

@Serializable
internal class OfferRevisionBody(
    val revision: Int, val compensationMinor: Long, val currency: String, val conditions: String, val startDate: String,
    val expiresAt: String?, val createdAt: String, val authorMembershipId: String, val template: OfferTemplateReferenceBody?,
) {
    fun toRevision(): OfferRevision {
        require(revision > 0)
        return OfferRevision(revision, offerTerms(compensationMinor, currency, conditions), LocalDate.parse(startDate),
            expiresAt?.let(Instant::parse), Instant.parse(createdAt), offerId(authorMembershipId), template?.toRef())
    }
}

internal fun CreateStaffOffer.toOfferBody() = CreateStaffOfferBody(applicationId.toString(), changes.startDate.toString(),
    changes.expiresAt?.toString(), template?.let { OfferTemplateReferenceBody(it.id.toString(), it.version) }, changes.terms?.toBody())

internal fun OfferChanges.toOfferBody(version: Int) =
    UpdateStaffOfferBody(version, startDate.toString(), expiresAt?.toString(), terms?.toBody())

private fun OfferTerms.toBody() = OfferTermsBody(compensationMinor, currency, conditions)

private fun offerTerms(compensation: Long, currency: String, conditions: String) =
    OfferTerms(compensation, currency, conditions).also { require(it.valid) }

private fun offerId(raw: String): UUID = parseUuid(raw).also { require(it != UUID(0, 0)) }
