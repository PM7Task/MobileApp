package com.example.mobileapp.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewPlan
import com.example.mobileapp.domain.InterviewPlanDraft
import java.util.UUID
import kotlinx.coroutines.launch

internal class InterviewPlanViewModel : ViewModel() {
    var draft by mutableStateOf<InterviewPlanDraft?>(null)
        private set
    var saving by mutableStateOf(false)
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    var revision by mutableIntStateOf(0)
        private set
    private var interviewId: UUID? = null
    private var interviewVersion: Int? = null

    fun open(plan: InterviewPlan, source: Interview) {
        if (saving || !canEditInterviewPlan(plan, source)) return
        interviewId = source.id
        interviewVersion = source.version
        draft = plan.draft
        failure = null
    }

    fun matches(source: Interview): Boolean = interviewId == source.id && interviewVersion == source.version &&
        "editPlan" in source.allowedActions

    fun reconcile(plan: InterviewPlan, source: Interview) {
        if (saving || draft == null || plan.interviewVersion != source.version || matches(source)) return
        close()
        val issue = if ("editPlan" in source.allowedActions) AuthIssue.InterviewVersionConflict else AuthIssue.InterviewActionUnavailable
        failure = AuthResult.Failure(issue)
    }

    fun update(draft: InterviewPlanDraft) {
        if (!saving && this.draft != null) this.draft = draft
    }

    fun close() {
        if (saving) return
        clearDraft()
        failure = null
    }

    fun reload() {
        if (saving) return
        close()
        revision++
    }

    fun save(source: Interview, submit: suspend (Interview, InterviewPlanDraft) -> AuthResult<InterviewPlan>) {
        val pending = draft ?: return
        if (saving || !matches(source) || !pending.isValid(source.interviewerMembershipIds)) return
        saving = true
        failure = null
        viewModelScope.launch {
            try {
                when (val result = submit(source, pending)) {
                    is AuthResult.Success -> invalidate()
                    is AuthResult.Failure -> {
                        failure = result
                        when (result.issue) {
                            AuthIssue.InterviewVersionConflict, AuthIssue.InterviewActionUnavailable,
                            AuthIssue.NotFound, AuthIssue.Forbidden, AuthIssue.Network, AuthIssue.Unavailable,
                            AuthIssue.Unexpected -> invalidate()
                            else -> Unit
                        }
                    }
                }
            } finally {
                saving = false
            }
        }
    }

    private fun invalidate() {
        clearDraft()
        revision++
    }

    private fun clearDraft() {
        draft = null
        interviewId = null
        interviewVersion = null
    }
}

internal fun canEditInterviewPlan(plan: InterviewPlan, source: Interview): Boolean =
    plan.interviewId == source.id && plan.interviewVersion == source.version && "editPlan" in source.allowedActions
