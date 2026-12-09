package com.example.mobileapp.feature.offers

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.OfferApprovalAction
import com.example.mobileapp.domain.StaffOffer
import com.example.mobileapp.domain.validOfferReturnReason
import kotlinx.coroutines.launch

internal class OfferApprovalViewModel : ViewModel() {
    var offer by mutableStateOf<StaffOffer?>(null)
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var pending by mutableStateOf<OfferApprovalAction?>(null)
        private set
    var reason by mutableStateOf("")
    var pendingSend by mutableStateOf(false)
        private set

    fun refresh(load: suspend () -> AuthResult<StaffOffer>) {
        if (busy) return
        busy = true
        val previousVersion = offer?.version
        offer = null
        failure = null
        viewModelScope.launch {
            try {
                read(load, previousVersion)
            } finally {
                busy = false
            }
        }
    }

    fun select(action: OfferApprovalAction?) {
        if (busy || action != null && offer?.approvalActions?.contains(action) != true) return
        pending = action
        pendingSend = false
        reason = ""
    }

    fun confirm(
        allowed: Set<OfferApprovalAction>,
        change: suspend (StaffOffer, OfferApprovalAction, String?) -> AuthResult<StaffOffer>,
        load: suspend () -> AuthResult<StaffOffer>,
    ) {
        val source = offer ?: return
        val action = pending ?: return
        if (busy || action !in allowed || action !in source.approvalActions) return
        val reason = if (action == OfferApprovalAction.Return) this.reason.takeIf(::validOfferReturnReason)?.trim() ?: return else null
        perform(source, load) { change(source, action, reason) }
    }

    fun selectSend(value: Boolean) {
        if (busy || value && offer?.canSend != true) return
        select(null)
        pendingSend = value
    }

    fun confirmSend(send: suspend (StaffOffer) -> AuthResult<StaffOffer>, load: suspend () -> AuthResult<StaffOffer>) {
        val source = offer ?: return
        if (busy || !pendingSend || !source.canSend) return
        perform(source, load) { send(source) }
    }

    private fun perform(source: StaffOffer, load: suspend () -> AuthResult<StaffOffer>, change: suspend () -> AuthResult<StaffOffer>) {
        select(null)
        busy = true
        failure = null
        viewModelScope.launch {
            try {
                when (val result = change()) {
                    is AuthResult.Success -> offer = result.value
                    is AuthResult.Failure -> {
                        offer = null
                        read(load, source.version)
                        failure = result
                    }
                }
            } finally {
                busy = false
            }
        }
    }

    private suspend fun read(load: suspend () -> AuthResult<StaffOffer>, previousVersion: Int?) {
        when (val result = load()) {
            is AuthResult.Success -> offer = result.value
            is AuthResult.Failure -> failure = result
        }
        if (previousVersion != offer?.version || offer?.canSend != true) pendingSend = false
        if (previousVersion != offer?.version || pending !in offer?.approvalActions.orEmpty()) {
            pending = null
            reason = ""
        }
    }
}
