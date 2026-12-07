package com.example.mobileapp.feature.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewCriterion
import com.example.mobileapp.domain.InterviewPlan
import com.example.mobileapp.domain.InterviewPlanDraft
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import java.util.UUID

@Composable
internal fun InterviewPlanScreen(
    loadPlan: suspend () -> AuthResult<InterviewPlan>,
    loadInterview: (suspend () -> AuthResult<Interview>)?,
    save: (suspend (Interview, InterviewPlanDraft) -> AuthResult<InterviewPlan>)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val editor = remember(owner) { ViewModelProvider(owner)[InterviewPlanViewModel::class.java] }
    val revision = editor.revision
    val saving = editor.saving
    val failure = editor.failure
    val loadedPlan by produceState<Pair<Int, AuthResult<InterviewPlan>>?>(null, revision) {
        value = revision to loadPlan()
    }
    val loadedSource by produceState<Pair<Int, AuthResult<Interview>>?>(null, revision) {
        if (loadInterview != null) value = revision to loadInterview()
    }
    val planResult = loadedPlan?.takeIf { it.first == revision }?.second
    val sourceResult = loadedSource?.takeIf { it.first == revision }?.second
    val plan = (planResult as? AuthResult.Success)?.value
    val source = (sourceResult as? AuthResult.Success)?.value
    val canEdit = plan != null && source != null && save != null && canEditInterviewPlan(plan, source)
    val currentDraft = editor.draft?.takeIf { canEdit && editor.matches(source) }
    val loading = planResult == null || loadInterview != null && sourceResult == null
    LaunchedEffect(plan, source, saving) {
        if (plan != null && source != null) editor.reconcile(plan, source)
    }
    BackHandler(saving) {}
    AuthPage(R.string.interview_plan_title, loading || saving) {
        AuthFailure(failure ?: planResult as? AuthResult.Failure ?: sourceResult as? AuthResult.Failure, onLocalPermission)
        if (plan != null) {
            if (currentDraft != null && save != null && source != null) {
                InterviewPlanEditor(currentDraft, source.interviewerMembershipIds, !saving, editor::update)
                AuthButton(R.string.interview_plan_save, !saving && currentDraft.isValid(source.interviewerMembershipIds)) {
                    editor.save(source, save)
                }
                AuthTextAction(R.string.auth_cancel, !saving, editor::close)
            } else {
                InterviewPlanContent(plan)
                if (source != null && source.version != plan.interviewVersion && failure == null) {
                    Text(stringResource(R.string.interview_version_conflict))
                }
                if (canEdit) {
                    AuthTextAction(R.string.interview_plan_edit, !loading && !saving) { editor.open(plan, source) }
                }
            }
        }
        AuthTextAction(R.string.staff_reload, !loading && !saving, editor::reload)
        AuthTextAction(R.string.appearance_back, !saving, onBack)
    }
}

@Composable
private fun InterviewPlanContent(plan: InterviewPlan) {
    if (plan.planVersion == null) {
        Text(stringResource(R.string.interview_plan_empty))
        return
    }
    Text(stringResource(R.string.interview_plan_questions), style = MaterialTheme.typography.titleMedium)
    if (plan.draft.questions.isEmpty()) Text(stringResource(R.string.interview_plan_no_questions))
    plan.draft.questions.forEach { Text(it) }
    Text(stringResource(R.string.interview_plan_criteria), style = MaterialTheme.typography.titleMedium)
    if (plan.draft.criteria.isEmpty()) Text(stringResource(R.string.interview_plan_no_criteria))
    plan.draft.criteria.forEach { criterion ->
        Text(criterion.name)
        if (criterion.membershipIds.isNotEmpty()) Text(criterion.membershipIds.joinToString("\n"))
    }
}

@Composable
private fun InterviewPlanEditor(draft: InterviewPlanDraft, panel: List<UUID>, editable: Boolean, onEdit: (InterviewPlanDraft) -> Unit) {
    Text(stringResource(R.string.interview_plan_questions), style = MaterialTheme.typography.titleMedium)
    draft.questions.forEachIndexed { index, question ->
        AuthTextField(question, { value ->
            onEdit(draft.copy(questions = draft.questions.toMutableList().apply { set(index, value.take(1000)) }))
        }, R.string.interview_plan_question, !editable, null)
        AuthTextAction(R.string.interview_plan_remove_question, editable) {
            onEdit(draft.copy(questions = draft.questions.toMutableList().apply { removeAt(index) }))
        }
    }
    AuthTextAction(R.string.interview_plan_add_question, editable && draft.questions.size < 50) {
        onEdit(draft.copy(questions = draft.questions + ""))
    }
    Text(stringResource(R.string.interview_plan_criteria), style = MaterialTheme.typography.titleMedium)
    if (panel.isEmpty()) Text(stringResource(R.string.interview_plan_no_panel))
    draft.criteria.forEach { criterion ->
        key(criterion.id) {
            InterviewCriterionEditor(criterion, panel, editable, onChange = { changed ->
                onEdit(draft.copy(criteria = draft.criteria.map { if (it.id == changed.id) changed else it }))
            }, onRemove = { onEdit(draft.copy(criteria = draft.criteria.filterNot { it.id == criterion.id })) })
        }
    }
    AuthTextAction(R.string.interview_plan_add_criterion, editable && panel.isNotEmpty() && draft.criteria.size < 30) {
        onEdit(draft.copy(criteria = draft.criteria + InterviewCriterion(UUID.randomUUID(), "", emptySet())))
    }
    if (!draft.isValid(panel)) Text(stringResource(R.string.interview_plan_invalid))
}

@Composable
private fun InterviewCriterionEditor(
    criterion: InterviewCriterion,
    panel: List<UUID>,
    editable: Boolean,
    onChange: (InterviewCriterion) -> Unit,
    onRemove: () -> Unit,
) {
    AuthTextField(criterion.name, { onChange(criterion.copy(name = it.take(160))) }, R.string.interview_plan_criterion, !editable, null)
    Text(stringResource(R.string.interview_plan_assign_panel))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        panel.forEach { membership ->
            val selected = membership in criterion.membershipIds
            FilterChip(selected = selected, onClick = {
                val memberships = if (selected) criterion.membershipIds - membership else criterion.membershipIds + membership
                onChange(criterion.copy(membershipIds = memberships))
            }, label = { Text(membership.toString()) }, enabled = editable)
        }
    }
    AuthTextAction(R.string.interview_plan_remove_criterion, editable, onRemove)
}
