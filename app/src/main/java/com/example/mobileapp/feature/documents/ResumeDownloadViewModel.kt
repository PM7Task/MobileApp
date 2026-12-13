package com.example.mobileapp.feature.documents

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthIssue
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
    var previewing by mutableStateOf(false)
        private set
    var confirmingDelete by mutableStateOf(false)
        private set
    var deleting by mutableStateOf(false)
        private set
    var deleted by mutableStateOf(false)
        private set
    private var bytes: ByteArray? = null
    private var request: Job? = null

    fun download(document: ResumeDocument, preview: Boolean = false, load: suspend (ResumeDocument) -> AuthResult<ByteArray>) {
        if (downloading || saving || deleting || ready != null) return
        failure = null
        saved = false
        downloading = true
        request = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                when (val result = load(document)) {
                    is AuthResult.Success -> {
                        bytes = result.value
                        ready = document
                        previewing = preview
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

    fun previewBytes(): ByteArray? = bytes.takeIf { previewing }

    fun showPreview(value: Boolean) {
        if (ready != null && !saving && !deleting) previewing = value
    }

    fun confirmDelete(value: Boolean) {
        if (!downloading && !saving && !choosingLocation && !deleting) confirmingDelete = value
    }

    fun delete(document: ResumeDocument, remove: suspend (ResumeDocument) -> AuthResult<Unit>) {
        if (!confirmingDelete || deleting) return
        confirmingDelete = false
        deleting = true
        failure = null
        viewModelScope.launch {
            try {
                when (val result = remove(document)) {
                    is AuthResult.Success -> deleted = true
                    is AuthResult.Failure -> {
                        if (result.issue == AuthIssue.NotFound) deleted = true
                        else failure = result
                    }
                }
                if (deleted) discard()
            } finally {
                deleting = false
            }
        }
    }

    fun discard() {
        if (saving) return
        choosingLocation = false
        ready = null
        previewing = false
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
