package com.example.mobileapp.feature.account

import androidx.activity.compose.BackHandler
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
import java.time.Instant
import java.util.UUID

@Composable
internal fun InterviewEvaluationScreen(
    membership: UUID?,
    loadInterview: suspend () -> AuthResult<Interview>,
    loadPlan: suspend () -> AuthResult<InterviewPlan>,
    loadRound: suspend () -> AuthResult<EvaluationRound>,
    save: (suspend (InterviewEvaluation?, EvaluationDraft) -> AuthResult<InterviewEvaluation>)?,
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
    var confirming by remember { mutableStateOf(false) }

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
            } else {
                EvaluationSummary(snapshot, membership)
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
    OutlinedTextField(draft.comment.orEmpty(), { onEdit(draft.copy(comment = it.take(2000).takeIf(String::isNotBlank))) },
        Modifier.fillMaxWidth(), enabled = enabled, label = { Text(stringResource(R.string.evaluation_comment)) }, minLines = 3)
}

@Composable
private fun EvaluationSummary(snapshot: EvaluationSnapshot, membership: UUID?) {
    val outcome = snapshot.round.outcome
    if (outcome == null) Text(stringResource(R.string.evaluation_round_open))
    else {
        Text(stringResource(R.string.evaluation_round_closed), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(when (outcome.decision) {
            EvaluationDecision.Advance -> R.string.evaluation_advance
            EvaluationDecision.Hold -> R.string.evaluation_hold
            EvaluationDecision.Reject -> R.string.evaluation_reject
        }))
        Text(outcome.reason)
        outcome.overrideReason?.let { Text(stringResource(R.string.evaluation_override, it)) }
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

private fun evaluationStatus(status: EvaluationStatus) = when (status) {
    EvaluationStatus.Draft -> R.string.evaluation_draft
    EvaluationStatus.Submitted -> R.string.evaluation_submitted
    EvaluationStatus.Locked -> R.string.evaluation_locked
}
