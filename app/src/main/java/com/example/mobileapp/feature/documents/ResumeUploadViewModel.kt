package com.example.mobileapp.feature.documents

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.ResumeDocument
import com.example.mobileapp.domain.ResumeUpload
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class ResumeUploadViewModel : ViewModel() {
    private val progressState = MutableStateFlow<Int?>(null)
    val progress = progressState.asStateFlow()
    var busy by mutableStateOf(false)
        private set
    var revision by mutableIntStateOf(0)
        private set
    var saved by mutableStateOf(false)
        private set
    var uncertain by mutableStateOf(false)
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    private var upload: Job? = null

    fun start(
        read: suspend () -> AuthResult<ResumeUpload>,
        send: suspend (ResumeUpload, (Int) -> Unit) -> AuthResult<ResumeDocument>,
    ) {
        if (busy) return
        busy = true
        saved = false
        uncertain = false
        failure = null
        progressState.value = null
        upload = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            var sending = false
            try {
                when (val selected = read()) {
                    is AuthResult.Failure -> failure = selected
                    is AuthResult.Success -> {
                        sending = true
                        when (val result = send(selected.value) { progressState.value = it }) {
                            is AuthResult.Success -> {
                                saved = true
                                revision++
                            }
                            is AuthResult.Failure -> {
                                failure = result
                                uncertain = result.issue in setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)
                                if (uncertain) revision++
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                uncertain = sending
                if (sending) revision++
                throw cancelled
            } finally {
                busy = false
            }
        }
    }

    fun cancel() {
        upload?.cancel()
    }
}
