package com.example.mobileapp.feature.applications

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.ApplicationQuery
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.BulkTransitionItem
import com.example.mobileapp.domain.BulkTransitionOutcome
import com.example.mobileapp.domain.MAX_BULK_TRANSITIONS
import com.example.mobileapp.domain.PipelineStage
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.ListingCard
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun BulkTransitionScreen(
    list: suspend (Int, ApplicationQuery) -> AuthResult<AccountPage<StaffApplication>>,
    detail: suspend (UUID) -> AuthResult<StaffApplication>,
    submit: suspend (List<BulkTransitionItem>) -> AuthResult<List<BulkTransitionOutcome>>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var draft by remember { mutableStateOf<List<BulkTransitionItem>>(emptyList()) }
    var selected by remember { mutableStateOf<StaffApplication?>(null) }
    var reading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var detailError by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var submissionError by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var outcomes by remember { mutableStateOf<List<BulkTransitionOutcome>?>(null) }
    val coroutine = rememberCoroutineScope()
    val listState = rememberSaveableStateHolder()
    val retry = submissionError?.issue in setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected, AuthIssue.RateLimited)
    BackHandler(saving) {}

    fun send() {
        if (saving) return
        saving = true
        submissionError = null
        coroutine.launch {
            try {
                when (val result = submit(draft)) {
                    is AuthResult.Success -> outcomes = result.value
                    is AuthResult.Failure -> submissionError = result
                }
            } finally {
                saving = false
                confirm = false
            }
        }
    }

    val result = outcomes
    if (result != null) {
        val configured = draft.associateBy { it.source.id }
        AuthPage(R.string.bulk_transition_results) {
            for (outcome in result) {
                val entry = configured.getValue(outcome.applicationId)
                HorizontalDivider()
                Text(entry.source.candidateName, style = MaterialTheme.typography.titleMedium)
                Text(entry.source.vacancyTitle)
                Text(entry.target.name)
                if (outcome.issue == null) Text(stringResource(R.string.bulk_transition_applied))
                else {
                    val reason = if (outcome.issue == AuthIssue.Conflict) R.string.bulk_transition_stale
                        else if (outcome.issue == AuthIssue.InvalidVacancyTransition) R.string.bulk_transition_denied else null
                    if (reason != null) Text(stringResource(reason), color = MaterialTheme.colorScheme.error)
                    else AuthFailure(AuthResult.Failure(outcome.issue), onLocalPermission)
                }
            }
            AuthTextAction(R.string.appearance_back, onClick = onBack)
        }
        return
    }

    val application = selected
    if (application != null) {
        val existing = draft.firstOrNull { it.source.id == application.id }
        BulkTransitionEditor(application, existing, { item ->
            draft = if (existing == null) draft + item else draft.map { if (it.source.id == item.source.id) item else it }
            selected = null
        }, { selected = null })
    } else if (saving || retry) {
        AuthPage(R.string.bulk_transition_title, saving) {
            Text(stringResource(R.string.bulk_transition_selected, draft.size, MAX_BULK_TRANSITIONS))
            AuthFailure(submissionError, onLocalPermission)
            if (retry && !saving) AuthButton(R.string.bulk_transition_retry) { send() }
            AuthTextAction(R.string.appearance_back, !saving, onBack)
        }
    } else listState.SaveableStateProvider("bulk-list") {
        ApplicationListScreen(
            R.string.bulk_transition_title, R.string.staff_applications_search, list, onBack, onLocalPermission,
            header = {
                AuthFailure(submissionError ?: detailError, onLocalPermission)
                Text(stringResource(R.string.bulk_transition_selected, draft.size, MAX_BULK_TRANSITIONS))
                draft.forEach { item ->
                    Text(stringResource(R.string.bulk_transition_summary, item.source.candidateName, item.target.name))
                    AuthTextAction(R.string.bulk_transition_remove, !reading) {
                        draft = draft.filterNot { it.source.id == item.source.id }
                    }
                }
                AuthButton(R.string.bulk_transition_review, !reading && draft.isNotEmpty()) { confirm = true }
                if (reading) Text(stringResource(R.string.bulk_transition_loading))
            },
        ) { entry ->
            val existing = draft.firstOrNull { it.source.id == entry.id }
            if (existing == null && draft.size >= MAX_BULK_TRANSITIONS) return@ApplicationListScreen
            ListingCard(entry.candidateName, entry.vacancyTitle, {
                if (!reading) {
                    detailError = null
                    if (existing != null) selected = existing.source else {
                        reading = true
                        coroutine.launch {
                            try {
                                when (val item = detail(entry.id)) {
                                    is AuthResult.Success -> if (item.value.transitionTargets.isNotEmpty()) selected = item.value
                                        else detailError = AuthResult.Failure(AuthIssue.InvalidVacancyTransition)
                                    is AuthResult.Failure -> detailError = item
                                }
                            } finally {
                                reading = false
                            }
                        }
                    }
                }
            }) { Text(stringResource(stageLabel(entry.stage))) }
        }
    }

    if (confirm && !saving) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(R.string.bulk_transition_review)) },
        text = { Text(stringResource(R.string.bulk_transition_confirm, draft.size)) },
        dismissButton = { AuthTextAction(R.string.auth_cancel) { confirm = false } },
        confirmButton = { AuthTextAction(R.string.staff_confirm) { send() } },
    )
}

@Composable
private fun BulkTransitionEditor(
    item: StaffApplication,
    existing: BulkTransitionItem?,
    onSave: (BulkTransitionItem) -> Unit,
    onBack: () -> Unit,
) {
    var target by remember { mutableStateOf<PipelineStage?>(existing?.target) }
    var reason by remember { mutableStateOf(existing?.reason.orEmpty()) }
    val choice = target
    val required = choice?.canonicalStage == ApplicationStage.Rejected
    BackHandler(onBack = onBack)
    AuthPage(R.string.application_transition_title) {
        Text(item.candidateName, style = MaterialTheme.typography.titleMedium)
        Text(item.vacancyTitle)
        for (option in item.transitionTargets) {
            ListingCard(option.name, stringResource(stageLabel(option.canonicalStage)), { target = option }) {}
        }
        if (choice != null) {
            Text(stringResource(R.string.application_transition_target, choice.name))
            AuthTextField(reason, { reason = it.take(1000) },
                if (required) R.string.application_transition_reason_required else R.string.application_transition_reason_optional,
                false, null)
            AuthButton(R.string.bulk_transition_save_item, '\u0000' !in reason && (!required || reason.isNotBlank())) {
                onSave(BulkTransitionItem(item, choice, reason.trim().ifEmpty { null }))
            }
        }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}
