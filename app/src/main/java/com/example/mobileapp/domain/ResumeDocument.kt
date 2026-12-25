package com.example.mobileapp.domain

import java.time.Instant
import java.util.Locale
import java.util.UUID

internal const val MAX_RESUME_BYTES = 10 * 1024 * 1024

internal val AuthContext.canManageResumes: Boolean
    get() = role == UserRole.Candidate && organizationId == null && membershipId == null

internal val AuthContext.canReadOnboardingDocuments: Boolean
    get() = canManageResumes || role == UserRole.Hr && canReadStaffOnboarding

internal enum class ResumeFormat(val mediaType: String, vararg val extensions: String) {
    Pdf("application/pdf", "pdf"),
    Docx("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx"),
    Jpeg("image/jpeg", "jpg", "jpeg"),
    Png("image/png", "png"),
}

internal fun resumeFormat(fileName: String): ResumeFormat? {
    if (fileName.isBlank() || fileName.length > 255 ||
        fileName.any { it.isISOControl() || it in "/\\:" }
    ) return null
    val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return ResumeFormat.entries.firstOrNull { extension in it.extensions }
}

internal class ResumeUpload(val fileName: String, val bytes: ByteArray)

internal enum class DocumentScanStatus(val wireName: String) {
    Pending("pending"), Clean("clean"), Infected("infected"),
}

internal data class ResumeDocument(
    val id: UUID, val fileName: String, val format: ResumeFormat, val size: Long,
    val scanStatus: DocumentScanStatus, val createdAt: Instant, val onboardingId: UUID? = null,
)
