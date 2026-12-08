package com.example.mobileapp.feature.assessments

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AssessmentTemplate
import com.example.mobileapp.domain.AssessmentTemplateDraft
import com.example.mobileapp.domain.AssessmentTemplateRef
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import java.util.UUID
import kotlinx.coroutines.launch

internal class AssessmentTemplateViewModel : ViewModel() {
    var details by mutableStateOf<AssessmentTemplate?>(null)
        private set
    var draft by mutableStateOf<AssessmentTemplateDraft?>(null)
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

    fun initialize(load: (suspend (Int?) -> AuthResult<AssessmentTemplate>)?) {
        if (initialized) return
        initialized = true
        if (load == null) draft = AssessmentTemplateDraft()
        else this.load(null, load)
    }

    fun load(version: Int?, read: suspend (Int?) -> AuthResult<AssessmentTemplate>) {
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

    fun update(value: AssessmentTemplateDraft) {
        if (!busy && draft != null) draft = value
    }

    fun cancelEdit() {
        if (!busy) {
            draft = null
            failure = null
        }
    }

    fun save(
        write: suspend (AssessmentTemplateRef?, AssessmentTemplateDraft) -> AuthResult<AssessmentTemplate>,
        read: (suspend (Int?) -> AuthResult<AssessmentTemplate>)?,
    ) {
        val pending = draft ?: return
        if (busy || selectedVersion != null || !pending.valid || createdId != null ||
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
        write: suspend (AssessmentTemplateRef) -> AuthResult<Unit>,
        read: suspend (Int?) -> AuthResult<AssessmentTemplate>,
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

    private suspend fun recover(result: AuthResult.Failure, read: (suspend (Int?) -> AuthResult<AssessmentTemplate>)?) {
        if (read != null && (result.issue in uncertain || result.issue in setOf(AuthIssue.Conflict, AuthIssue.NotFound, AuthIssue.Forbidden))) {
            draft = null
            details = null
            readVersion(null, read)
        }
        failure = result
    }

    private suspend fun readVersion(version: Int?, read: suspend (Int?) -> AuthResult<AssessmentTemplate>) {
        when (val result = read(version)) {
            is AuthResult.Success -> details = result.value
            is AuthResult.Failure -> failure = result
        }
    }

    private companion object {
        val uncertain = setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)
    }
}
