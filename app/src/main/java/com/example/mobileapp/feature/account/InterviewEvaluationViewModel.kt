package com.example.mobileapp.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.EvaluationClosure
import com.example.mobileapp.domain.EvaluationDecision
import com.example.mobileapp.domain.EvaluationDraft
import com.example.mobileapp.domain.isEvaluationReason
import com.example.mobileapp.domain.EvaluationRound
import com.example.mobileapp.domain.EvaluationStatus
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewEvaluation
import com.example.mobileapp.domain.InterviewPlan
import com.example.mobileapp.domain.InterviewStatus
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.launch

internal data class EvaluationSnapshot(val interview: Interview, val plan: InterviewPlan, val round: EvaluationRound) {
    val criteria = plan.draft.criteria.map { it.id }.toSet()

    private val ready = round.planVersion != null && round.planVersion == plan.planVersion &&
        plan.interviewVersion == interview.version && criteria.isNotEmpty()

    fun canEdit(own: InterviewEvaluation?, now: Instant): Boolean =
        ready && round.outcome == null && (own == null || own.status == EvaluationStatus.Draft) &&
            interview.startAt?.let { it <= now } == true && interview.status !in setOf(InterviewStatus.Cancelled, InterviewStatus.NoShow)

    fun canCorrect(own: InterviewEvaluation?): Boolean = ready && round.outcome != null && own?.status == EvaluationStatus.Locked

    val canClose: Boolean get() = ready && round.outcome == null && interview.status == InterviewStatus.Completed
}

internal data class EvaluationClosureForm(
    val decision: EvaluationDecision? = null,
    val reason: String = "",
    val overrideReason: String = "",
    val canOverride: Boolean = false,
) {
    fun toClosure(): EvaluationClosure? = decision?.let {
        EvaluationClosure(it, reason, overrideReason.takeIf { canOverride && it.isNotBlank() }).takeIf(EvaluationClosure::valid)
    }
}

internal class InterviewEvaluationViewModel : ViewModel() {
    var snapshot by mutableStateOf<EvaluationSnapshot?>(null)
        private set
    var draft by mutableStateOf(EvaluationDraft())
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    var busy by mutableStateOf(false)
        private set

    var correctionReason by mutableStateOf<String?>(null)
        private set
    var closureForm by mutableStateOf<EvaluationClosureForm?>(null)
        private set

    fun beginCorrection() { if (!busy) correctionReason = "" }

    fun updateCorrectionReason(reason: String) { if (!busy && correctionReason != null) correctionReason = reason }

    fun cancelCorrection(membership: UUID?) {
        if (busy) return
        correctionReason = null
        failure = null
        draft = snapshot?.round?.items?.firstOrNull { it.membershipId == membership }?.draft ?: EvaluationDraft()
    }

    fun beginClosure() { if (!busy && snapshot?.canClose == true) closureForm = EvaluationClosureForm() }

    fun updateClosure(transform: (EvaluationClosureForm) -> EvaluationClosureForm) {
        if (!busy) closureForm = closureForm?.let(transform)
    }

    fun cancelClosure() {
        if (!busy) {
            closureForm = null
            failure = null
        }
    }

    fun update(draft: EvaluationDraft) {
        if (!busy) this.draft = draft
    }

    fun reload(membership: UUID?, load: suspend () -> AuthResult<EvaluationSnapshot>) {
        if (!busy) run(membership, load)
    }

    fun save(
        membership: UUID,
        save: suspend (InterviewEvaluation?, EvaluationDraft, String?) -> AuthResult<InterviewEvaluation>,
        load: suspend () -> AuthResult<EvaluationSnapshot>,
    ) {
        val current = snapshot ?: return
        val own = current.round.items.firstOrNull { it.membershipId == membership }
        val reason = correctionReason
        if (busy || !draft.valid || !current.criteria.containsAll(draft.scores.keys)) return
        if (reason == null) {
            if (!current.canEdit(own, Instant.now())) return
        } else if (!current.canCorrect(own) || reason.isBlank() || !reason.isEvaluationReason() || !draft.complete(current.criteria)) return
        val pending = draft
        run(membership, load) { save(own, pending, reason) }
    }

    fun close(
        close: suspend (EvaluationRound, EvaluationClosure) -> AuthResult<EvaluationRound>,
        load: suspend () -> AuthResult<EvaluationSnapshot>,
    ) {
        val current = snapshot ?: return
        val closure = closureForm?.toClosure() ?: return
        if (busy || !current.canClose) return
        run(null, load) {
            val result = close(current.round, closure)
            if (result is AuthResult.Failure && result.issue == AuthIssue.EvaluationsMissing) {
                closureForm = closureForm?.copy(canOverride = true, overrideReason = "")
            }
            result
        }
    }

    fun submit(
        membership: UUID,
        submit: suspend (InterviewEvaluation) -> AuthResult<InterviewEvaluation>,
        load: suspend () -> AuthResult<EvaluationSnapshot>,
    ) {
        val current = snapshot ?: return
        val own = current.round.items.firstOrNull { it.membershipId == membership } ?: return
        if (busy || !current.canEdit(own, Instant.now()) || draft != own.draft || !draft.complete(current.criteria)) return
        run(membership, load) { submit(own) }
    }

    private fun run(
        membership: UUID?, load: suspend () -> AuthResult<EvaluationSnapshot>,
        mutation: (suspend () -> AuthResult<*>)? = null,
    ) {
        busy = true
        failure = null
        viewModelScope.launch {
            try {
                val writeFailure = mutation?.invoke() as? AuthResult.Failure
                if (writeFailure != null && writeFailure.issue in setOf(AuthIssue.InvalidEvaluation, AuthIssue.EvaluationIncomplete,
                        AuthIssue.RateLimited, AuthIssue.LocalPermission, AuthIssue.EvaluationsMissing, AuthIssue.InvalidInput)) {
                    failure = writeFailure
                    return@launch
                }
                snapshot = null
                correctionReason = null
                closureForm = null
                when (val result = load()) {
                    is AuthResult.Success -> {
                        val current = result.value
                        snapshot = current
                        draft = current.round.items.firstOrNull { it.membershipId == membership }?.draft ?: EvaluationDraft()
                        failure = writeFailure
                    }
                    is AuthResult.Failure -> failure = result
                }
            } finally {
                busy = false
            }
        }
    }
}

internal suspend fun loadEvaluationSnapshot(
    loadInterview: suspend () -> AuthResult<Interview>,
    loadPlan: suspend () -> AuthResult<InterviewPlan>,
    loadRound: suspend () -> AuthResult<EvaluationRound>,
): AuthResult<EvaluationSnapshot> {
    val interview = when (val result = loadInterview()) {
        is AuthResult.Success -> result.value
        is AuthResult.Failure -> return result
    }
    val plan = when (val result = loadPlan()) {
        is AuthResult.Success -> result.value
        is AuthResult.Failure -> return result
    }
    return when (val result = loadRound()) {
        is AuthResult.Success -> AuthResult.Success(EvaluationSnapshot(interview, plan, result.value))
        is AuthResult.Failure -> result
    }
}
