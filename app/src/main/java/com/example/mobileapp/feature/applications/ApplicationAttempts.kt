package com.example.mobileapp.feature.applications

import androidx.lifecycle.SavedStateHandle
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import java.util.UUID
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class ApplicationAttempts(private val state: SavedStateHandle) {
    private val submissions = Mutex()

    suspend fun <T> submit(attempt: String, send: suspend (UUID) -> AuthResult<T>): AuthResult<T> = submissions.withLock {
        val now = System.currentTimeMillis()
        val storageKey = "$PREFIX$attempt"
        for (key in state.keys().filter { it.startsWith(PREFIX) }) {
            val time = state.get<String>(key)?.substringBefore('|')?.toLongOrNull()
            if (time == null || now - time !in 0 until KEY_TTL_MILLIS) state.remove<String>(key)
        }
        val stored = state.get<String>(storageKey)?.substringAfter('|', "")
        val key = stored?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            ?: UUID.randomUUID().also { state[storageKey] = "$now|$it" }
        val result = send(key)
        if (result is AuthResult.Success || result is AuthResult.Failure && result.issue in definitiveFailures) {
            state.remove<String>(storageKey)
        }
        result
    }

    private companion object {
        const val PREFIX = "application.pending."
        const val KEY_TTL_MILLIS = 24L * 60 * 60 * 1000
        val definitiveFailures = setOf(
            AuthIssue.ApplicationExists, AuthIssue.IdempotencyConflict, AuthIssue.InvalidInput, AuthIssue.NotFound,
            AuthIssue.InvalidPublication, AuthIssue.InvalidVacancyTransition, AuthIssue.InterviewSlotTaken,
        )
    }
}
