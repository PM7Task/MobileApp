package com.example.mobileapp.feature.documents

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.ResumeDocument
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class ResumeDownloadViewModel : ViewModel() {
    var ready by mutableStateOf<ResumeDocument?>(null)
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    var downloading by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var choosingLocation by mutableStateOf(false)
        private set
    var saved by mutableStateOf(false)
        private set
    private var bytes: ByteArray? = null
    private var request: Job? = null

    fun download(document: ResumeDocument, load: suspend (ResumeDocument) -> AuthResult<ByteArray>) {
        if (downloading || saving || ready != null) return
        failure = null
        saved = false
        downloading = true
        request = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                when (val result = load(document)) {
                    is AuthResult.Success -> {
                        bytes = result.value
                        ready = document
                    }
                    is AuthResult.Failure -> failure = result
                }
            } finally {
                downloading = false
            }
        }
    }

    fun cancelDownload() {
        request?.cancel()
    }

    fun chooseLocation() {
        if (ready != null && !saving) choosingLocation = true
    }

    fun discard() {
        if (saving) return
        choosingLocation = false
        ready = null
        bytes = null
    }

    fun save(write: suspend (ByteArray) -> AuthResult<Unit>) {
        if (!choosingLocation || saving) return
        val data = bytes ?: return
        choosingLocation = false
        saving = true
        failure = null
        viewModelScope.launch {
            try {
                when (val result = write(data)) {
                    is AuthResult.Success -> saved = true
                    is AuthResult.Failure -> failure = result
                }
            } finally {
                saving = false
                discard()
            }
        }
    }
}
