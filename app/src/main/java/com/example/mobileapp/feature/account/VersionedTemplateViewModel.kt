package com.example.mobileapp.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.VersionedTemplate
import com.example.mobileapp.domain.VersionedTemplateRef
import java.util.UUID
import kotlinx.coroutines.launch

internal open class VersionedTemplateViewModel<T : VersionedTemplate<D>, D : Any>(
    private val newDraft: () -> D,
    private val isValid: (D) -> Boolean,
) : ViewModel() {
    var details by mutableStateOf<T?>(null)
        private set
    var draft by mutableStateOf<D?>(null)
        private set
    var selectedVersion by mutableStateOf<Int?>(null)
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var createdId by mutableStateOf<UUID?>(null)
        private set
    var archived by mutableStateOf(false)
        private set
    private var initialized = false

    fun initialize(load: (suspend (Int?) -> AuthResult<T>)?) {
        if (initialized) return
        initialized = true
        if (load == null) draft = newDraft()
        else this.load(null, load)
    }

    fun load(version: Int?, read: suspend (Int?) -> AuthResult<T>) {
        if (busy) return
        busy = true
        details = null
        draft = null
        selectedVersion = version
        failure = null
        viewModelScope.launch {
            try {
                readVersion(version, read)
            } finally {
                busy = false
            }
        }
    }

    fun edit() {
        if (!busy && selectedVersion == null) {
            draft = details?.draft
            failure = null
        }
    }

    fun update(value: D) {
        if (!busy && draft != null) draft = value
    }

    fun cancelEdit() {
        if (!busy) {
            draft = null
            failure = null
        }
    }

    fun save(
        write: suspend (VersionedTemplateRef?, D) -> AuthResult<T>,
        read: (suspend (Int?) -> AuthResult<T>)?,
    ) {
        val pending = draft ?: return
        if (busy || selectedVersion != null || !isValid(pending) || createdId != null ||
            read == null && failure?.issue in uncertain) return
        val original = details?.ref
        busy = true
        failure = null
        viewModelScope.launch {
            try {
                when (val result = write(original, pending)) {
                    is AuthResult.Success -> {
                        draft = null
                        if (original == null) createdId = result.value.ref.id else details = result.value
                    }
                    is AuthResult.Failure -> recover(result, read)
                }
            } finally {
                busy = false
            }
        }
    }

    fun archive(
        write: suspend (VersionedTemplateRef) -> AuthResult<Unit>,
        read: suspend (Int?) -> AuthResult<T>,
    ) {
        val ref = details?.ref ?: return
        if (busy || selectedVersion != null || draft != null || archived) return
        busy = true
        failure = null
        viewModelScope.launch {
            try {
                when (val result = write(ref)) {
                    is AuthResult.Success -> archived = true
                    is AuthResult.Failure -> recover(result, read)
                }
            } finally {
                busy = false
            }
        }
    }

    val createUnconfirmed: Boolean get() = details == null && draft != null && failure?.issue in uncertain

    private suspend fun recover(result: AuthResult.Failure, read: (suspend (Int?) -> AuthResult<T>)?) {
        if (read != null && (result.issue in uncertain || result.issue in setOf(AuthIssue.Conflict, AuthIssue.NotFound, AuthIssue.Forbidden))) {
            draft = null
            details = null
            readVersion(null, read)
        }
        failure = result
    }

    private suspend fun readVersion(version: Int?, read: suspend (Int?) -> AuthResult<T>) {
        when (val result = read(version)) {
            is AuthResult.Success -> details = result.value
            is AuthResult.Failure -> failure = result
        }
    }

    private companion object {
        val uncertain = setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)
    }
}
