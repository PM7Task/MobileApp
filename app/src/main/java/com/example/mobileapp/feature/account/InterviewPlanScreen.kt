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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthIssue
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
import kotlinx.coroutines.launch

@Composable
internal fun InterviewPlanScreen(
    loadPlan: suspend () -> AuthResult<InterviewPlan>,
    loadInterview: (suspend () -> AuthResult<Interview>)?,
    save: (suspend (Interview, InterviewPlanDraft) -> AuthResult<InterviewPlan>)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var revision by remember { mutableIntStateOf(0) }
    var draft by remember(revision) { mutableStateOf<InterviewPlanDraft?>(null) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var saving by remember { mutableStateOf(false) }
    val coroutine = rememberCoroutineScope()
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
    val currentDraft = draft
    val loading = planResult == null || loadInterview != null && sourceResult == null
    val sameVersion = source?.version == plan?.interviewVersion
    BackHandler(saving) {}
    AuthPage(R.string.interview_plan_title, loading || saving) {
        AuthFailure(failure ?: planResult as? AuthResult.Failure ?: sourceResult as? AuthResult.Failure, onLocalPermission)
        if (plan != null) {
            if (currentDraft != null && save != null && source != null && sameVersion) {
                InterviewPlanEditor(currentDraft, source.interviewerMembershipIds, !saving, { draft = it })
                AuthButton(R.string.interview_plan_save, !saving && currentDraft.isValid(source.interviewerMembershipIds)) {
                    if (saving || !currentDraft.isValid(source.interviewerMembershipIds)) return@AuthButton
                    saving = true
                    failure = null
                    coroutine.launch {
                        try {
                            when (val result = save(source, currentDraft)) {
                                is AuthResult.Success -> revision++
                                is AuthResult.Failure -> {
                                    failure = result
                                    if (result.issue in setOf(AuthIssue.InterviewVersionConflict, AuthIssue.InterviewActionUnavailable,
                                            AuthIssue.NotFound, AuthIssue.Forbidden, AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)
                                    ) revision++
                                }
                            }
                        } finally {
                            saving = false
                        }
                    }
                }
                AuthTextAction(R.string.auth_cancel, !saving) { draft = null; failure = null }
            } else {
                InterviewPlanContent(plan)
                if (source != null && !sameVersion && failure == null) Text(stringResource(R.string.interview_version_conflict))
                if (source != null && sameVersion && save != null && "editPlan" in source.allowedActions) {
                    AuthTextAction(R.string.interview_plan_edit, !loading) { draft = plan.draft; failure = null }
                }
            }
        }
        AuthTextAction(R.string.staff_reload, !loading && !saving) { failure = null; revision++ }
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
