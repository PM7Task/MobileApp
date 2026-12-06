package com.example.mobileapp.feature.applications

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.StageAssignmentEvent
import com.example.mobileapp.feature.account.DirectoryPage
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.pipeline.pipelineRoleLabel
import com.example.mobileapp.feature.vacancies.StaffPicker
import com.example.mobileapp.feature.vacancies.vacancyTransferId
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun StageAssignmentScreen(
    load: suspend () -> AuthResult<StaffApplication>,
    assign: suspend (StaffApplication, UUID?, String) -> AuthResult<Unit>,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var reload by remember { mutableIntStateOf(0) }
    val result by produceState<AuthResult<StaffApplication>?>(null, reload) {
        value = null
        value = load()
    }
    var memberText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var remove by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var failure by remember(reload) { mutableStateOf<AuthResult.Failure?>(null) }
    val coroutine = rememberCoroutineScope()

    val source = (result as? AuthResult.Success)?.value
    val member = if (remove) null else vacancyTransferId(memberText)
    val requiresReload = failure?.issue in setOf(AuthIssue.Conflict, AuthIssue.InvalidVacancyTransition, AuthIssue.Forbidden,
        AuthIssue.NotFound, AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)
    val enabled = !working && !requiresReload
    val canSave = enabled && source?.canAssignStage == true && reason.isNotBlank() && '\u0000' !in reason &&
        (member != null || (remove && source.stageAssigneeMembershipId != null))

    BackHandler(working) {}
    AuthPage(R.string.stage_assignment_title, working || result == null) {
        if (requiresReload) Text(stringResource(R.string.application_update_reload))
        else AuthFailure(failure ?: result as? AuthResult.Failure, onLocalPermission)
        if (source != null) {
            Text(source.candidateName)
            Text(source.vacancyTitle)
            source.stageAssigneeRole?.let { Text(stringResource(R.string.pipeline_assignee, stringResource(pipelineRoleLabel(it)))) }
            StageAssignmentMember(source.stageAssigneeMembershipId)
            if (source.canAssignStage) {
                if (source.stageAssigneeMembershipId != null) {
                    StaffPicker(R.string.stage_assignment_action, remove, listOf(false, true), {
                        if (it) R.string.stage_assignment_remove else R.string.stage_assignment_set
                    }, enabled) { remove = it }
                }
                if (!remove) {
                    Text(stringResource(R.string.stage_assignment_membership_hint))
                    AuthTextField(memberText, { memberText = it.take(40) }, R.string.stage_assignment_membership_id, !enabled, null)
                }
                AuthTextField(reason, { reason = it.take(1000) }, R.string.stage_assignment_reason, !enabled, null)
                AuthButton(R.string.stage_assignment_review, canSave) { confirm = true }
            } else Text(stringResource(R.string.stage_assignment_unavailable))
        }
        if (requiresReload || result is AuthResult.Failure) {
            AuthTextAction(R.string.staff_reload, !working) {
                remove = false
                reload++
            }
        }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }

    if (confirm && source != null) {
        AlertDialog(
            onDismissRequest = { if (!working) confirm = false },
            title = { Text(stringResource(R.string.stage_assignment_title)) },
            text = {
                Text(if (member == null) stringResource(R.string.stage_assignment_confirm_remove)
                    else stringResource(R.string.stage_assignment_confirm_set, member.toString()))
            },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !working) { confirm = false } },
            confirmButton = {
                AuthTextAction(R.string.staff_confirm, canSave) {
                    if (working) return@AuthTextAction
                    working = true
                    failure = null
                    coroutine.launch {
                        try {
                            when (val outcome = assign(source, member, reason.trim())) {
                                is AuthResult.Success -> onSaved()
                                is AuthResult.Failure -> failure = outcome
                            }
                        } finally {
                            working = false
                            confirm = false
                        }
                    }
                }
            },
        )
    }
}

@Composable
internal fun StageAssignmentMember(id: UUID?) {
    Text(if (id == null) stringResource(R.string.stage_assignment_unassigned)
        else stringResource(R.string.stage_assignment_current, id.toString()))
}

@Composable
internal fun StageAssignmentHistory(
    load: suspend (Int) -> AuthResult<AccountPage<StageAssignmentEvent>>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) = DirectoryPage(
    R.string.stage_assignment_history, R.string.stage_assignment_empty, load, onBack, onLocalPermission,
    backLabel = R.string.appearance_back,
) { item ->
    HorizontalDivider()
    Text(applicationDate(item.occurredAt))
    Text(stringResource(R.string.stage_assignment_event_stage, item.stageId.toString()))
    Text(stringResource(R.string.stage_assignment_event_actor, item.changedByMembershipId.toString()))
    item.previousMembershipId?.let { Text(stringResource(R.string.stage_assignment_event_previous, it.toString())) }
    StageAssignmentMember(item.membershipId)
    Text(item.reason)
}
