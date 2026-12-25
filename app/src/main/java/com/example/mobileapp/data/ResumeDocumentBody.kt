package com.example.mobileapp.data

import com.example.mobileapp.domain.DocumentScanStatus
import com.example.mobileapp.domain.MAX_RESUME_BYTES
import com.example.mobileapp.domain.ResumeDocument
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.domain.resumeFormat
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.Job
import java.io.IOException
import kotlinx.serialization.Serializable
import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink

@Serializable
internal class ResumeDocumentBody(
    val id: String, val fileName: String, val mediaType: String, val size: Long,
    val scanStatus: String, val createdAt: String, val purpose: String, val onboardingId: String? = null,
) {
    fun toDocument(expectedOnboarding: UUID? = null): ResumeDocument {
        val uuid = parseUuid(id)
        val format = requireNotNull(resumeFormat(fileName))
        require(uuid != UUID(0, 0) && mediaType == format.mediaType && size in 1..MAX_RESUME_BYTES.toLong())
        require(purpose == if (expectedOnboarding == null) "resume" else "onboarding")
        require(onboardingId?.let(::parseUuid) == expectedOnboarding)
        val status = requireNotNull(DocumentScanStatus.entries.firstOrNull { it.wireName == scanStatus })
        return ResumeDocument(uuid, fileName, format, size, status, Instant.parse(createdAt), expectedOnboarding)
    }
}

internal class ResumeRequestBody(
    private val bytes: ByteArray, private val mediaType: MediaType,
    private val job: Job?, private val onProgress: (Int) -> Unit,
) : RequestBody() {
    override fun contentType() = mediaType
    override fun contentLength() = bytes.size.toLong()

    override fun writeTo(sink: BufferedSink) {
        var sent = 0
        var reported = 0
        onProgress(reported)
        while (sent < bytes.size) {
            if (job?.isActive == false) throw IOException("Upload cancelled")
            val size = minOf(16 * 1024, bytes.size - sent)
            sink.write(bytes, sent, size)
            sent += size
            val progress = sent * 100 / bytes.size
            if (progress != reported) {
                reported = progress
                onProgress(progress)
            }
        }
    }
}
