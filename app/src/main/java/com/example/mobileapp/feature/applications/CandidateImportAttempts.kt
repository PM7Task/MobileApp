package com.example.mobileapp.feature.applications

import androidx.lifecycle.SavedStateHandle
import com.example.mobileapp.domain.CandidateImportEntry
import com.example.mobileapp.domain.CandidateImportRow
import com.example.mobileapp.domain.StaffVacancyScope
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import java.util.UUID

internal class CandidateImportAttempts(private val state: SavedStateHandle) {
    fun prepare(scope: StaffVacancyScope, vacancyId: UUID, entries: List<CandidateImportEntry>): List<CandidateImportRow> {
        val now = System.currentTimeMillis()
        val salt = state.get<ByteArray>(SALT) ?: ByteArray(32).also {
            SecureRandom().nextBytes(it)
            state[SALT] = it
        }
        val digest = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(salt, "HmacSHA256")) }
        val fingerprint = digest.doFinal(buildString {
            append("${scope.userId}|${scope.organizationId}|$vacancyId|")
            for (entry in entries) {
                append("${entry.displayName.length}:${entry.displayName}")
                append("${entry.email.length}:${entry.email}|${entry.publicationId}|")
            }
        }.toByteArray()).joinToString("") { "%02x".format(it) }
        val storageKey = "$PREFIX$fingerprint"
        val states = state.keys().filter { it.startsWith(PREFIX) }.mapNotNull { key ->
            val timestamp = state.get<String>(key)?.substringBefore('|')?.toLongOrNull()
            if (timestamp != null && now - timestamp in 0 until TTL) key to timestamp
            else {
                state.remove<String>(key)
                null
            }
        }
        val stored = state.get<String>(storageKey)?.substringAfter('|', "")
        val seed = stored?.let { runCatching { UUID.fromString(it) }.getOrNull() } ?: UUID.randomUUID().also { id ->
            states.filter { it.first != storageKey }.sortedByDescending { it.second }.drop(MAX_SAVED_BATCHES - 1)
                .forEach { state.remove<String>(it.first) }
            state[storageKey] = "$now|$id"
        }
        return entries.mapIndexed { index, entry ->
            CandidateImportRow(entry, UUID.nameUUIDFromBytes("$seed:$index".toByteArray()))
        }
    }

    private companion object {
        const val PREFIX = "candidate.import.batch."
        const val SALT = "candidate.import.salt"
        const val TTL = 24L * 60 * 60 * 1000
        const val MAX_SAVED_BATCHES = 40
    }
}
