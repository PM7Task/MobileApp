package com.example.mobileapp.feature.documents

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.MAX_RESUME_BYTES
import com.example.mobileapp.domain.ResumeUpload
import com.example.mobileapp.domain.resumeFormat
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal suspend fun readSelectedResume(resolver: ContentResolver, uri: Uri): AuthResult<ResumeUpload> = withContext(Dispatchers.IO) {
    try {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return@withContext unreadable()
        val metadata = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use {
            if (!it.moveToFirst()) return@use null
            val name = it.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { index -> index >= 0 }?.let(it::getString)
            val size = it.getColumnIndex(OpenableColumns.SIZE).takeIf { index -> index >= 0 && !it.isNull(index) }?.let(it::getLong)
            name?.let { value -> value to size }
        } ?: return@withContext unreadable()
        val (name, size) = metadata
        if (resumeFormat(name) == null) return@withContext AuthResult.Failure(AuthIssue.ResumeUnsupported)
        if (size != null && size > MAX_RESUME_BYTES) return@withContext AuthResult.Failure(AuthIssue.ResumeTooLarge)
        resolver.openInputStream(uri)?.use { readResumeBytes(name, it) } ?: unreadable()
    } catch (_: IOException) {
        unreadable()
    } catch (_: SecurityException) {
        unreadable()
    } catch (_: IllegalArgumentException) {
        unreadable()
    }
}

internal suspend fun readResumeBytes(name: String, stream: InputStream): AuthResult<ResumeUpload> {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        currentCoroutineContext().ensureActive()
        val count = stream.read(buffer)
        if (count < 0) break
        if (count == 0) return unreadable()
        if (count > MAX_RESUME_BYTES - output.size()) return AuthResult.Failure(AuthIssue.ResumeTooLarge)
        output.write(buffer, 0, count)
    }
    return if (output.size() == 0) unreadable() else AuthResult.Success(ResumeUpload(name, output.toByteArray()))
}

internal suspend fun saveSelectedResume(resolver: ContentResolver, uri: Uri, bytes: ByteArray): AuthResult<Unit> =
    withContext(Dispatchers.IO) {
        fun failed() = AuthResult.Failure(AuthIssue.ResumeSaveFailed)
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return@withContext failed()
        try {
            val output = resolver.openOutputStream(uri, "w") ?: return@withContext failed()
            output.use { it.write(bytes) }
            AuthResult.Success(Unit)
        } catch (_: IOException) {
            failed()
        } catch (_: SecurityException) {
            failed()
        } catch (_: IllegalArgumentException) {
            failed()
        }
    }

private fun unreadable() = AuthResult.Failure(AuthIssue.ResumeUnreadable)
