package com.example.mobileapp.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.UUID

internal val AuthContext.canReadStaffOffers: Boolean
    get() = organizationId != null && membershipId != null && (role == UserRole.Hr || role == UserRole.HiringManager)

internal enum class OfferStatus(val wireName: String) {
    Draft("draft"), PendingApproval("pendingApproval"), Approved("approved"), Sent("sent"),
    Accepted("accepted"), Declined("declined"), Expired("expired"), Withdrawn("withdrawn"),
}

internal enum class OfferApprovalAction(
    val allowedAction: String, val event: String, val role: UserRole, val from: OfferStatus, val to: OfferStatus,
) {
    Submit("submit", "submitted", UserRole.Hr, OfferStatus.Draft, OfferStatus.PendingApproval),
    Approve("approve", "approved", UserRole.HiringManager, OfferStatus.PendingApproval, OfferStatus.Approved),
    Return("rejectApproval", "rejected", UserRole.HiringManager, OfferStatus.PendingApproval, OfferStatus.Draft),
}

internal const val MAX_OFFER_RETURN_REASON = 1000

internal fun validOfferReturnReason(reason: String): Boolean =
    reason.isNotBlank() && reason.length <= MAX_OFFER_RETURN_REASON && '\u0000' !in reason

internal data class OfferApproval(
    val version: Int, val revision: Int, val action: OfferApprovalAction,
    val authorMembershipId: UUID, val occurredAt: Instant, val reason: String?,
)

internal data class OfferTerms(val compensationMinor: Long = 0, val currency: String = "", val conditions: String = "") {
    val valid: Boolean
        get() = compensationMinor > 0 && currency.matches(currencyCode) &&
            conditions.isNotBlank() && conditions.length <= 8000 && '\u0000' !in conditions

    fun normalized() = copy(conditions = conditions.trim())

    private companion object {
        val currencyCode = Regex("[A-Z]{3}")
    }
}

internal data class OfferChanges(val startDate: LocalDate, val expiresAt: Instant?, val terms: OfferTerms?) {
    val valid: Boolean get() = startDate.year in 1..9999 && (terms == null || terms.valid) &&
        (expiresAt == null || expiresAt >= earliestExpiry && expiresAt < expiryLimit)

    fun validAt(now: Instant): Boolean = valid && startDate >= now.atOffset(ZoneOffset.UTC).toLocalDate() &&
        (expiresAt == null || expiresAt > now)

    fun normalized() = copy(expiresAt = expiresAt?.truncatedTo(ChronoUnit.MICROS), terms = terms?.normalized())

    private companion object {
        val earliestExpiry: Instant = Instant.parse("0001-01-01T00:00:00Z")
        val expiryLimit: Instant = Instant.parse("+10000-01-01T00:00:00Z")
    }
}

internal data class CreateStaffOffer(val applicationId: UUID, val changes: OfferChanges, val template: VersionedTemplateRef?) {
    val valid: Boolean get() = applicationId != UUID(0, 0) && changes.valid && (template != null || changes.terms != null) &&
        (template == null || template.id != UUID(0, 0) && template.version > 0)
}

internal data class StaffOffer(
    val id: UUID, val applicationId: UUID, val version: Int, val revision: Int,
    val status: OfferStatus, val terms: OfferTerms, val startDate: LocalDate, val expiresAt: Instant?,
    val template: VersionedTemplateRef?, val canEditDraft: Boolean,
    val approvalActions: Set<OfferApprovalAction> = emptySet(), val lastApproval: OfferApproval? = null,
    val canSend: Boolean = false, val sentAt: Instant? = null, val response: OfferResponse? = null,
)

internal val AuthContext.canReadCandidateOffers: Boolean
    get() = role == UserRole.Candidate && organizationId == null && membershipId == null

internal enum class CandidateOfferOrder(val wireName: String) {
    Recent("-updatedAt"), Oldest("updatedAt"),
}

internal data class CandidateOfferQuery(
    val status: OfferStatus? = null, val order: CandidateOfferOrder = CandidateOfferOrder.Recent,
)

internal data class CandidateOffer(
    val id: UUID, val applicationId: UUID, val version: Int, val revision: Int, val status: OfferStatus,
    val terms: OfferTerms, val startDate: LocalDate, val expiresAt: Instant?, val sentAt: Instant,
    val canRespond: Boolean = false,
)

internal enum class OfferDecision(val wireName: String, val status: OfferStatus) {
    Accept("accept", OfferStatus.Accepted), Decline("decline", OfferStatus.Declined),
}

internal data class OfferResponse(val decision: OfferDecision, val respondedAt: Instant, val reason: String?)

internal data class OfferResponseReceipt(
    val offerId: UUID, val version: Int, val revision: Int, val status: OfferStatus,
    val respondedAt: Instant, val reason: String?, val onboardingId: UUID?,
)

internal data class OfferResponseInput(val decision: OfferDecision, val reason: String? = null) {
    val normalizedReason: String? get() = reason?.trim()?.ifEmpty { null }
    val valid: Boolean get() = (reason == null || reason.length <= MAX_OFFER_RETURN_REASON && '\u0000' !in reason) &&
        (decision != OfferDecision.Decline || normalizedReason != null)
}

internal data class OfferRevision(
    val revision: Int, val terms: OfferTerms, val startDate: LocalDate, val expiresAt: Instant?,
    val createdAt: Instant, val authorMembershipId: UUID, val template: VersionedTemplateRef?,
    val approvals: List<OfferApproval> = emptyList(),
)
