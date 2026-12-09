package com.example.mobileapp.feature.offers

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateOffer
import com.example.mobileapp.domain.OfferDecision
import com.example.mobileapp.domain.OfferResponseInput
import com.example.mobileapp.domain.OfferResponseReceipt
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.launch

internal class CandidateOfferViewModel : ViewModel() {
    var offer by mutableStateOf<CandidateOffer?>(null)
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var choice by mutableStateOf<OfferDecision?>(null)
        private set
    var reason by mutableStateOf("")
    var receipt by mutableStateOf<OfferResponseReceipt?>(null)
        private set
    private var pending by mutableStateOf<PendingResponse?>(null)
    val canRetry: Boolean get() = pending != null

    fun refresh(load: suspend () -> AuthResult<CandidateOffer>) {
        if (busy) return
        busy = true
        failure = null
        viewModelScope.launch {
            try {
                read(load)
            } finally {
                busy = false
            }
        }
    }

    fun select(decision: OfferDecision?) {
        if (busy || decision != null && (offer?.canRespond != true || pending != null)) return
        choice = decision
        reason = ""
    }

    fun respond(
        send: suspend (CandidateOffer, OfferResponseInput, UUID) -> AuthResult<OfferResponseReceipt>,
        load: suspend () -> AuthResult<CandidateOffer>,
    ) {
        if (busy) return
        val now = Instant.now()
        val retry = pending != null
        val request = pending ?: run {
            val source = offer?.takeIf { it.canRespond } ?: return
            val decision = choice ?: return
            val input = OfferResponseInput(decision, reason.takeIf { decision == OfferDecision.Decline })
            if (!input.valid) return
            val normalized = input.copy(reason = input.normalizedReason)
            PendingResponse(source, normalized, UUID.randomUUID(), now.plus(24, ChronoUnit.HOURS))
        }
        select(null)
        if (now >= request.retryUntil) {
            pending = null
            refresh(load)
            return
        }
        pending = request
        busy = true
        failure = null
        viewModelScope.launch {
            try {
                when (val result = send(request.source, request.input, request.key)) {
                    is AuthResult.Success -> {
                        pending = null
                        receipt = result.value
                        offer = request.source.copy(version = result.value.version, status = result.value.status, canRespond = false)
                    }
                    is AuthResult.Failure -> {
                        if (result.issue in requiresReload) {
                            pending = null
                            read(load)
                        } else if (!retry && result.issue !in uncertain) {
                            pending = null
                        }
                        failure = result
                    }
                }
            } finally {
                busy = false
            }
        }
    }

    private suspend fun read(load: suspend () -> AuthResult<CandidateOffer>) {
        val previousVersion = offer?.version
        offer = null
        when (val result = load()) {
            is AuthResult.Success -> offer = result.value
            is AuthResult.Failure -> failure = result
        }
        if (offer?.version != previousVersion || offer?.canRespond != true) {
            choice = null
            reason = ""
        }
    }

    private data class PendingResponse(
        val source: CandidateOffer, val input: OfferResponseInput, val key: UUID, val retryUntil: Instant,
    )

    private companion object {
        val uncertain = setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)
        val requiresReload = setOf(AuthIssue.Conflict, AuthIssue.InvalidVacancyTransition, AuthIssue.IdempotencyConflict,
            AuthIssue.NotFound, AuthIssue.Forbidden)
    }
}
