package com.example.mobileapp.feature.account

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.EvaluationClosure
import com.example.mobileapp.domain.EvaluationDecision
import com.example.mobileapp.domain.EvaluationDraft
import com.example.mobileapp.domain.EvaluationStatus
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewEvaluation
import com.example.mobileapp.domain.InterviewPlan
import com.example.mobileapp.domain.EvaluationRound
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.time.Instant
import java.util.UUID

@Composable
internal fun InterviewEvaluationScreen(
    membership: UUID?,
    loadInterview: suspend () -> AuthResult<Interview>,
    loadPlan: suspend () -> AuthResult<InterviewPlan>,
    loadRound: suspend () -> AuthResult<EvaluationRound>,
    save: (suspend (InterviewEvaluation?, EvaluationDraft, String?) -> AuthResult<InterviewEvaluation>)?,
    close: (suspend (EvaluationRound, EvaluationClosure) -> AuthResult<EvaluationRound>)? = null,
    submit: (suspend (InterviewEvaluation) -> AuthResult<InterviewEvaluation>)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[InterviewEvaluationViewModel::class.java] }
    val load: suspend () -> AuthResult<EvaluationSnapshot> = { loadEvaluationSnapshot(loadInterview, loadPlan, loadRound) }
    LaunchedEffect(model) { if (model.snapshot == null && model.failure == null) model.reload(membership, load) }
    val snapshot = model.snapshot
    val own = snapshot?.round?.items?.firstOrNull { it.membershipId == membership }
    val canEdit = membership != null && save != null && snapshot != null && snapshot.canEdit(own, Instant.now())
    val canSubmit = canEdit && own != null && model.draft == own.draft && model.draft.complete(snapshot.criteria)
    val canCorrect = membership != null && save != null && snapshot != null && snapshot.canCorrect(own)
    val reason = model.correctionReason
    val canClose = close != null && snapshot?.canClose == true
    val closureForm = model.closureForm
    var confirming by remember { mutableStateOf(false) }
    var confirmingClosure by remember { mutableStateOf(false) }

    BackHandler(model.busy) {}
    AuthPage(R.string.evaluation_title, model.busy || snapshot == null && model.failure == null) {
        AuthFailure(model.failure, onLocalPermission)
        if (snapshot != null) {
            if (canEdit) {
                if (own != null) Text(stringResource(evaluationStatus(own.status)))
                EvaluationEditor(snapshot.plan, model.draft, !model.busy, model::update)
                AuthButton(R.string.evaluation_save, !model.busy && model.draft.valid && model.draft != own?.draft) {
                    model.save(membership, save, load)
                }
                if (submit != null) AuthTextAction(R.string.evaluation_submit, !model.busy && canSubmit) { confirming = true }
                if (!canSubmit) Text(stringResource(R.string.evaluation_submit_hint))
            } else if (canCorrect && reason != null) {
                Text(stringResource(R.string.evaluation_revision_title), style = MaterialTheme.typography.titleMedium)
                EvaluationEditor(snapshot.plan, model.draft, !model.busy, model::update)
                EvaluationTextField(R.string.evaluation_revision_reason, reason, !model.busy, model::updateCorrectionReason)
                AuthButton(R.string.evaluation_revision_save, !model.busy && reason.isNotBlank() &&
                    model.draft.valid && model.draft.complete(snapshot.criteria) && model.draft != own?.draft) {
                    model.save(membership, save, load)
                }
                AuthTextAction(R.string.auth_cancel, !model.busy) { model.cancelCorrection(membership) }
            } else {
                EvaluationSummary(snapshot, membership)
                if (canCorrect) AuthTextAction(R.string.evaluation_revision_title, !model.busy, model::beginCorrection)
                if (canClose) {
                    if (closureForm == null) AuthTextAction(R.string.evaluation_close, !model.busy, model::beginClosure)
                    else EvaluationClosureEditor(closureForm, !model.busy, model::updateClosure, model::cancelClosure) {
                        confirmingClosure = true
                    }
                }
            }
        }
        AuthTextAction(R.string.staff_reload, !model.busy) { model.reload(membership, load) }
        AuthTextAction(R.string.appearance_back, !model.busy, onBack)
    }

    if (confirming && canSubmit && submit != null) AlertDialog(
        onDismissRequest = { confirming = false },
        title = { Text(stringResource(R.string.evaluation_submit)) },
        text = { Text(stringResource(R.string.evaluation_submit_confirm)) },
        dismissButton = { AuthTextAction(R.string.auth_cancel) { confirming = false } },
        confirmButton = {
            AuthTextAction(R.string.staff_confirm, !model.busy) {
                confirming = false
                model.submit(membership, submit, load)
            }
        },
    )

    if (confirmingClosure && canClose) AlertDialog(
        onDismissRequest = { confirmingClosure = false },
        title = { Text(stringResource(R.string.evaluation_close)) },
        text = { Text(stringResource(R.string.evaluation_close_confirm)) },
        dismissButton = { AuthTextAction(R.string.auth_cancel) { confirmingClosure = false } },
        confirmButton = {
            AuthTextAction(R.string.staff_confirm, !model.busy) {
                confirmingClosure = false
                model.close(close, load)
            }
        },
    )
}

@Composable
private fun EvaluationClosureEditor(
    form: EvaluationClosureForm,
    enabled: Boolean,
    onEdit: ((EvaluationClosureForm) -> EvaluationClosureForm) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    StaffPicker(R.string.evaluation_decision, form.decision, EvaluationDecision.entries, ::evaluationDecision, enabled) { decision ->
        onEdit { it.copy(decision = decision) }
    }
    EvaluationTextField(R.string.evaluation_decision_reason, form.reason, enabled) { value -> onEdit { it.copy(reason = value) } }
    if (form.canOverride) {
        EvaluationTextField(R.string.evaluation_override_reason, form.overrideReason, enabled) { value ->
            onEdit { it.copy(overrideReason = value) }
        }
    }
    AuthButton(R.string.evaluation_close_review, enabled && form.toClosure() != null, onConfirm)
    AuthTextAction(R.string.auth_cancel, enabled, onDismiss)
}

@Composable
private fun EvaluationEditor(plan: InterviewPlan, draft: EvaluationDraft, enabled: Boolean, onEdit: (EvaluationDraft) -> Unit) {
    for (criterion in plan.draft.criteria) {
        Text(criterion.name, style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (score in 1..5) {
                val selected = draft.scores[criterion.id] == score
                FilterChip(selected, {
                    val scores = if (selected) draft.scores - criterion.id else draft.scores + (criterion.id to score)
                    onEdit(draft.copy(scores = scores))
                }, { Text(score.toString()) }, enabled = enabled)
            }
        }
    }
    EvaluationTextField(R.string.evaluation_comment, draft.comment.orEmpty(), enabled) {
        onEdit(draft.copy(comment = it.takeIf(String::isNotBlank)))
    }
}

@Composable
private fun EvaluationTextField(@StringRes label: Int, value: String, enabled: Boolean, onEdit: (String) -> Unit) {
    OutlinedTextField(value, { onEdit(it.take(2000)) }, Modifier.fillMaxWidth(),
        enabled = enabled, label = { Text(stringResource(label)) }, minLines = 3)
}

@Composable
private fun EvaluationSummary(snapshot: EvaluationSnapshot, membership: UUID?) {
    val outcome = snapshot.round.outcome
    if (outcome == null) Text(stringResource(R.string.evaluation_round_open))
    else {
        Text(stringResource(R.string.evaluation_round_closed), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(evaluationDecision(outcome.decision)))
        Text(outcome.reason)
        outcome.overrideReason?.let { Text(stringResource(R.string.evaluation_override, it)) }
        if (outcome.missingMemberships.isNotEmpty()) Text(stringResource(R.string.evaluation_missing_count, outcome.missingMemberships.size))
    }
    val names = snapshot.plan.draft.criteria.associate { it.id to it.name }
    val visible = snapshot.round.items.filter { it.membershipId == membership || outcome != null && it.status == EvaluationStatus.Locked }
    visible.forEach { evaluation ->
        HorizontalDivider()
        Text(if (evaluation.membershipId == membership) stringResource(R.string.evaluation_own) else evaluation.membershipId.toString(),
            style = MaterialTheme.typography.titleMedium)
        Text(stringResource(evaluationStatus(evaluation.status)))
        evaluation.draft.scores.forEach { (id, score) ->
            Text(stringResource(R.string.evaluation_score, names[id] ?: id.toString(), score))
        }
        evaluation.draft.comment?.let { Text(it) }
    }
}

private fun evaluationDecision(decision: EvaluationDecision?) = when (decision) {
    EvaluationDecision.Advance -> R.string.evaluation_advance
    EvaluationDecision.Hold -> R.string.evaluation_hold
    EvaluationDecision.Reject -> R.string.evaluation_reject
    null -> R.string.evaluation_choose_decision
}

private fun evaluationStatus(status: EvaluationStatus) = when (status) {
    EvaluationStatus.Draft -> R.string.evaluation_draft
    EvaluationStatus.Submitted -> R.string.evaluation_submitted
    EvaluationStatus.Locked -> R.string.evaluation_locked
}
