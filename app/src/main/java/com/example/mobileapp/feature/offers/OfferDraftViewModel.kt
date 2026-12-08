package com.example.mobileapp.feature.offers

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CreateStaffOffer
import com.example.mobileapp.domain.OfferChanges
import com.example.mobileapp.domain.OfferTemplate
import com.example.mobileapp.domain.OfferTerms
import com.example.mobileapp.domain.StaffOffer
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID
import kotlinx.coroutines.launch

internal class OfferDraftViewModel : ViewModel() {
    var startDate by mutableStateOf("")
    var expiresAt by mutableStateOf("")
    var terms by mutableStateOf(OfferTerms())
    var useEnteredTerms by mutableStateOf(true)
    var busy by mutableStateOf(false)
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    var saved by mutableStateOf<UUID?>(null)
        private set
    var needsReload by mutableStateOf(false)
        private set
    private var pending by mutableStateOf<PendingCreate?>(null)
    private var initialized by mutableStateOf(false)

    val canEditFields: Boolean get() = initialized && !busy && pending == null && !needsReload && saved == null
    val hasPendingCreate: Boolean get() = pending != null

    fun initialize(existing: StaffOffer?, template: OfferTemplate?) {
        if (initialized) return
        initialized = true
        startDate = existing?.startDate?.toString().orEmpty()
        expiresAt = existing?.expiresAt?.toString().orEmpty()
        terms = existing?.terms ?: template?.draft?.terms ?: OfferTerms()
        useEnteredTerms = existing == null && template == null
    }

    fun changes(): OfferChanges? {
        val date = parseOfferDate(startDate) ?: return null
        val expiry = if (expiresAt.isBlank()) null else parseOfferExpiry(expiresAt) ?: return null
        return OfferChanges(date, expiry, terms.takeIf { useEnteredTerms && initialized }).normalized()
    }

    fun create(
        applicationId: UUID, template: OfferTemplate?,
        send: suspend (CreateStaffOffer, UUID) -> AuthResult<StaffOffer>,
    ) {
        if (!initialized || busy || needsReload || saved != null) return
        val now = Instant.now()
        val request = pending ?: run {
            val input = changes()?.takeIf { it.validAt(now) } ?: return
            val command = CreateStaffOffer(applicationId, input, template?.ref).takeIf { it.valid } ?: return
            PendingCreate(command, UUID.randomUUID(), now.plus(Duration.ofHours(24)))
        }
        if (now >= request.retryUntil) {
            needsReload = true
            return
        }
        val retry = pending != null
        pending = request
        perform({ send(request.command, request.key) }) { result ->
            when (result.issue) {
                AuthIssue.OfferExists, AuthIssue.IdempotencyConflict, AuthIssue.InvalidVacancyTransition,
                AuthIssue.Conflict, AuthIssue.NotFound, AuthIssue.Forbidden -> {
                    pending = null
                    needsReload = true
                }
                else -> if (!retry && result.issue !in uncertain) pending = null
            }
        }
    }

    fun update(source: StaffOffer, send: suspend (StaffOffer, OfferChanges) -> AuthResult<StaffOffer>) {
        if (!canEditFields || !source.canEditDraft) return
        val changes = changes()?.takeIf { it.validAt(Instant.now()) } ?: return
        perform({ send(source, changes) }) { result ->
            needsReload = result.issue in uncertain ||
                result.issue in setOf(AuthIssue.Conflict, AuthIssue.InvalidVacancyTransition, AuthIssue.NotFound, AuthIssue.Forbidden)
        }
    }

    private fun perform(
        send: suspend () -> AuthResult<StaffOffer>,
        failed: (AuthResult.Failure) -> Unit,
    ) {
        busy = true
        failure = null
        viewModelScope.launch {
            try {
                when (val result = send()) {
                    is AuthResult.Success -> {
                        pending = null
                        saved = result.value.id
                    }
                    is AuthResult.Failure -> {
                        failure = result
                        failed(result)
                    }
                }
            } finally {
                busy = false
            }
        }
    }

    private data class PendingCreate(val command: CreateStaffOffer, val key: UUID, val retryUntil: Instant)

    private companion object {
        val uncertain = setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)
    }
}

internal fun parseOfferDate(text: String): LocalDate? = try {
    LocalDate.parse(text.trim()).takeIf { it.year in 1..9999 }
} catch (_: DateTimeParseException) {
    null
}

internal fun parseOfferExpiry(text: String): Instant? = try {
    Instant.parse(text.trim())
} catch (_: DateTimeParseException) {
    null
}
