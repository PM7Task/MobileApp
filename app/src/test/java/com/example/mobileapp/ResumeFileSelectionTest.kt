package com.example.mobileapp

import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.MAX_RESUME_BYTES
import com.example.mobileapp.domain.ResumeFormat
import com.example.mobileapp.domain.resumeFormat
import com.example.mobileapp.domain.ResumeUpload
import com.example.mobileapp.feature.documents.ResumeUploadViewModel
import com.example.mobileapp.feature.documents.readResumeBytes
import java.io.ByteArrayInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResumeFileSelectionTest {
    @Test
    fun appliesLimitEvenWithoutProviderSize() = runTest {
        val exact = ByteArrayInputStream(ByteArray(MAX_RESUME_BYTES + 1))
        val tooLarge = readResumeBytes("resume.pdf", exact)
        assertEquals(AuthResult.Failure(AuthIssue.ResumeTooLarge), tooLarge)
        val limit = ByteArrayInputStream(ByteArray(MAX_RESUME_BYTES))
        val accepted = (readResumeBytes("resume.pdf", limit) as AuthResult.Success).value
        assertEquals(MAX_RESUME_BYTES, accepted.bytes.size)
        assertEquals(AuthResult.Failure(AuthIssue.ResumeUnreadable), readResumeBytes("resume.pdf", ByteArrayInputStream(byteArrayOf())))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun cancellingAnUploadRefreshesTheListWithoutRetryingThePost() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val model = ResumeUploadViewModel()
            var calls = 0
            model.start(
                read = { AuthResult.Success(ResumeUpload("resume.pdf", byteArrayOf(1))) },
                send = { _, progress ->
                    calls++
                    progress(25)
                    awaitCancellation()
                },
            )
            assertEquals(25, model.progress.value)
            model.cancel()
            runCurrent()
            assertEquals(1, calls)
            assertEquals(1, model.revision)
            assertEquals(true, model.uncertain)
            assertEquals(false, model.busy)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun rejectsFileNamesThatCannotBeSentAsResumeParts() {
        assertNull(resumeFormat("dir/file.pdf"))
        assertNull(resumeFormat("file\n.pdf"))
        assertNull(resumeFormat("resume.exe"))
        assertEquals(ResumeFormat.Jpeg, resumeFormat("resume.JPEG"))
    }
}
