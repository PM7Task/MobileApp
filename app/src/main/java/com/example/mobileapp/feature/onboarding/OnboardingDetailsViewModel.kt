package com.example.mobileapp.feature.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.OnboardingContact
import com.example.mobileapp.domain.OnboardingDetailsChanges
import com.example.mobileapp.domain.StaffOnboarding
import com.example.mobileapp.domain.canEditChecklist
import com.example.mobileapp.domain.validOnboardingNoShowReason
import java.time.LocalDate
import java.time.ZoneOffset
import com.example.mobileapp.feature.offers.parseOfferDate
import kotlinx.coroutines.launch

internal data class OnboardingDetailsDraft(val date: String, val contacts: List<OnboardingContact>) {
    fun changesFrom(source: StaffOnboarding): OnboardingDetailsChanges? {
        val parsed = parseOfferDate(date) ?: return null
        val normalized = contacts.map(OnboardingContact::normalized)
        return OnboardingDetailsChanges(parsed.takeIf { it != source.summary.startDate },
            normalized.takeIf { it != source.summary.contacts }).takeIf { it.valid }
    }
}

internal class OnboardingDetailsViewModel : ViewModel() {
    var details by mutableStateOf<StaffOnboarding?>(null)
        private set
    var draft by mutableStateOf<OnboardingDetailsDraft?>(null)
        private set
    var noShowReason by mutableStateOf<String?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    var unconfirmed by mutableStateOf(false)
        private set

    fun refresh(load: suspend () -> AuthResult<StaffOnboarding>) {
        if (busy || draft != null || noShowReason != null) return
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

    fun startEdit() {
        val source = details ?: return
        if (busy || !source.summary.status.canEditChecklist) return
        failure = null
        unconfirmed = false
        draft = OnboardingDetailsDraft(source.summary.startDate.toString(), source.summary.contacts)
    }

    fun edit(value: OnboardingDetailsDraft?) {
        if (busy) return
        draft = value
        failure = null
    }

    fun save(
        update: suspend (StaffOnboarding, OnboardingDetailsChanges) -> AuthResult<StaffOnboarding>,
        load: suspend () -> AuthResult<StaffOnboarding>,
    ) {
        val source = details ?: return
        val changes = draft?.changesFrom(source) ?: return
        if (busy || !source.summary.status.canEditChecklist) return
        write(load) { update(source, changes) }
    }

    fun editNoShow(reason: String?) {
        if (busy) return
        noShowReason = reason
        failure = null
        unconfirmed = false
    }

    fun recordNoShow(
        record: suspend (StaffOnboarding, String) -> AuthResult<StaffOnboarding>,
        load: suspend () -> AuthResult<StaffOnboarding>,
    ) {
        val source = details ?: return
        val reason = noShowReason ?: return
        if (busy || !source.canRecordNoShow(LocalDate.now(ZoneOffset.UTC)) || !validOnboardingNoShowReason(reason)) return
        write(load) { record(source, reason) }
    }

    fun confirmStart(
        confirm: suspend (StaffOnboarding) -> AuthResult<StaffOnboarding>,
        load: suspend () -> AuthResult<StaffOnboarding>,
    ) {
        val source = details ?: return
        if (busy || !source.canConfirmStart(LocalDate.now(ZoneOffset.UTC))) return
        write(load) { confirm(source) }
    }

    private fun write(load: suspend () -> AuthResult<StaffOnboarding>, submit: suspend () -> AuthResult<StaffOnboarding>) {
        busy = true
        failure = null
        unconfirmed = false
        viewModelScope.launch {
            try {
                when (val result = submit()) {
                    is AuthResult.Success -> {
                        details = result.value
                        draft = null
                        noShowReason = null
                    }
                    is AuthResult.Failure -> {
                        val issue = result.issue
                        unconfirmed = issue in uncertain
                        if (unconfirmed || issue in stale) {
                            draft = null
                            noShowReason = null
                            read(load)
                            if (failure == null && !unconfirmed) failure = result
                        } else {
                            failure = result
                        }
                    }
                }
            } finally {
                busy = false
            }
        }
    }

    private suspend fun read(load: suspend () -> AuthResult<StaffOnboarding>) {
        when (val result = load()) {
            is AuthResult.Success -> details = result.value
            is AuthResult.Failure -> {
                details = null
                failure = result
            }
        }
    }

    private companion object {
        val uncertain = setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)
        val stale = setOf(AuthIssue.Conflict, AuthIssue.InvalidVacancyTransition, AuthIssue.Forbidden, AuthIssue.NotFound)
    }
}
