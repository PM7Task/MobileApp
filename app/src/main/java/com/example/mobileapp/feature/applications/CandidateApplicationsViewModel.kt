package com.example.mobileapp.feature.applications

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mobileapp.domain.ApplicationQuery
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateApplicationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
internal class CandidateApplicationsViewModel @Inject constructor(
    private val repository: CandidateApplicationRepository,
    private val state: SavedStateHandle,
) : ViewModel() {
    private val submissions = Mutex()

    suspend fun apply(userId: UUID, vacancyId: UUID) = submissions.withLock {
        val now = System.currentTimeMillis()
        val storageKey = "application.pending.$userId.$vacancyId"
        for (key in state.keys().filter { it.startsWith("application.pending.") }) {
            val time = state.get<String>(key)?.substringBefore('|')?.toLongOrNull()
            if (time == null || now - time !in 0 until KEY_TTL_MILLIS) state.remove<String>(key)
        }
        val stored = state.get<String>(storageKey)?.substringAfter('|', "")
        val key = stored?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            ?: UUID.randomUUID().also { state[storageKey] = "$now|$it" }
        val result = repository.apply(userId, vacancyId, key)
        if (result is AuthResult.Success || result is AuthResult.Failure && result.issue in definitiveFailures) {
            state.remove<String>(storageKey)
        }
        result
    }

    suspend fun list(userId: UUID, page: Int, query: ApplicationQuery) = repository.list(userId, page, query)
    suspend fun detail(userId: UUID, id: UUID) = repository.detail(userId, id)
    suspend fun timeline(userId: UUID, id: UUID, page: Int) = repository.timeline(userId, id, page)
    suspend fun withdraw(userId: UUID, id: UUID, version: Int) = repository.withdraw(userId, id, version)

    private companion object {
        const val KEY_TTL_MILLIS = 24L * 60 * 60 * 1000
        val definitiveFailures = setOf(
            AuthIssue.ApplicationExists, AuthIssue.IdempotencyConflict, AuthIssue.InvalidInput, AuthIssue.NotFound,
        )
    }
}
