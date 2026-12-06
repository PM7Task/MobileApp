package com.example.mobileapp.feature.vacancies

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.StaffVacancyDetails
import com.example.mobileapp.domain.StaffVacancyQuery
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.StaffVacancySummary
import com.example.mobileapp.domain.VacancyAction
import com.example.mobileapp.domain.VacancyOrder
import com.example.mobileapp.domain.VacancyStatus
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun StaffVacancyList(
    load: suspend (StaffVacancyQuery, Int) -> AuthResult<AccountPage<StaffVacancySummary>>,
    onOpen: (UUID) -> Unit,
    onCreate: (() -> Unit)?,
    onTemplates: (() -> Unit)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<VacancyStatus?>(null) }
    var order by remember { mutableStateOf(VacancyOrder.Recent) }
    var query by remember { mutableStateOf(StaffVacancyQuery()) }
    var page by remember { mutableIntStateOf(1) }
    var revision by remember { mutableIntStateOf(0) }
    val result by produceState<AuthResult<AccountPage<StaffVacancySummary>>?>(null, query, page, revision) {
        value = null
        value = load(query, page)
    }
    val list = rememberLazyListState()
    LaunchedEffect(query, page) { list.scrollToItem(0) }
    Scaffold { insets ->
        Column(Modifier.fillMaxSize().padding(insets).imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            LazyColumn(
                Modifier.widthIn(max = 620.dp).fillMaxWidth(), state = list,
                contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(stringResource(R.string.staff_vacancies), Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium)
                    AuthTextAction(R.string.appearance_back, onClick = onBack)
                    if (onCreate != null) AuthButton(R.string.staff_create, onClick = onCreate)
                    if (onTemplates != null) AuthTextAction(R.string.templates_title, onClick = onTemplates)
                    AuthTextField(search, { search = it.take(128) }, R.string.staff_search, false, null)
                    StaffPicker<VacancyStatus?>(R.string.staff_status, status,
                        listOf<VacancyStatus?>(null) + VacancyStatus.entries, { it?.let(::vacancyStatusLabel) ?: R.string.staff_any_status }) { status = it }
                    StaffPicker<VacancyOrder>(R.string.vacancies_order, order, VacancyOrder.entries.toList(), ::sortLabel) { order = it }
                    AuthButton(R.string.vacancies_find) {
                        query = StaffVacancyQuery(search.trim(), status, order)
                        page = 1
                        revision++
                    }
                }
                when (val response = result) {
                    null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    is AuthResult.Failure -> item {
                        AuthFailure(response, onLocalPermission)
                        AuthTextAction(R.string.auth_retry) { revision++ }
                    }
                    is AuthResult.Success -> {
                        if (response.value.items.isEmpty()) item { Text(stringResource(R.string.vacancies_empty)) }
                        items(response.value.items, key = { it.vacancy.id.toString() }) { item ->
                            ListingCard(item.vacancy.title, item.vacancy.company, { onOpen(item.vacancy.id) }) {
                                Text(item.vacancy.location)
                                Text(stringResource(vacancyStatusLabel(item.status)))
                            }
                        }
                        item {
                            DirectoryPagination(response.value, onPage = { page = it })
                            AuthTextAction(R.string.vacancies_refresh) { revision++ }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StaffVacancyDetailScreen(
    id: UUID,
    scope: StaffVacancyScope,
    load: suspend () -> AuthResult<StaffVacancyDetails>,
    act: suspend (Int, VacancyAction, String?) -> AuthResult<StaffVacancyDetails>,
    onEdit: () -> Unit,
    onPublications: () -> Unit,
    onTransfer: () -> Unit,
    onApplications: (() -> Unit)? = null,
    onPipeline: (() -> Unit)? = null,
    onCandidates: (() -> Unit)? = null,
    onIntake: (() -> Unit)? = null,
    onImport: (() -> Unit)? = null,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var revision by rememberSaveable { mutableIntStateOf(0) }
    val response by produceState<AuthResult<StaffVacancyDetails>?>(null, id, scope, revision) {
        value = null
        value = load()
    }
    var updated by remember(revision) { mutableStateOf<StaffVacancyDetails?>(null) }
    var selected by remember { mutableStateOf<VacancyAction?>(null) }
    var stale by remember(revision) { mutableStateOf<AuthResult.Failure?>(null) }
    val detail = updated ?: (response as? AuthResult.Success)?.value
    AuthPage(R.string.vacancies_detail, response == null) {
        StaffVacancyFailure(stale ?: (response as? AuthResult.Failure), onLocalPermission)
        if (detail != null) {
            Text(detail.summary.vacancy.title, style = MaterialTheme.typography.headlineSmall)
            Text(detail.summary.vacancy.company)
            Text(detail.summary.vacancy.location)
            Text(stringResource(employmentLabel(detail.summary.vacancy.employmentType)))
            Text(stringResource(vacancyStatusLabel(detail.summary.status)), style = MaterialTheme.typography.titleMedium)
            VacancySalary(detail.summary.vacancy)
            val rejectionReason = detail.rejectionReason
            if (!rejectionReason.isNullOrBlank()) {
                Text(stringResource(R.string.staff_rejection_reason), style = MaterialTheme.typography.titleMedium)
                Text(rejectionReason)
            }
            if (stale == null) {
                if (detail.canRevise(scope)) AuthTextAction(R.string.staff_edit, onClick = onEdit)
                if (detail.canReassign(scope)) AuthTextAction(R.string.staff_transfer, onClick = onTransfer)
                for (action in detail.actions(scope)) {
                    AuthButton(vacancyActionLabel(action, detail.summary.status)) { selected = action }
                }
            }
            if (stale == null && detail.summary.status == VacancyStatus.Published) {
                onIntake?.let { AuthTextAction(R.string.intake_title, onClick = it) }
                onImport?.let { AuthTextAction(R.string.candidate_import_title, onClick = it) }
            }
            onPipeline?.let { AuthTextAction(R.string.vacancy_pipeline_title, onClick = it) }
            onApplications?.let { AuthTextAction(R.string.staff_applications_title, onClick = it) }
            onCandidates?.let { AuthTextAction(R.string.recruiting_candidates_vacancy, onClick = it) }
            AuthTextAction(R.string.publication_title, onClick = onPublications)
            detail.template?.let { Text(stringResource(R.string.templates_origin, it.id.toString(), it.version)) }
            Text(detail.content.description)
            VacancyDetailList(R.string.vacancies_requirements, detail.content.requirements)
            VacancyDetailList(R.string.vacancies_responsibilities, detail.content.responsibilities)
            VacancyDetailList(R.string.vacancies_criteria, detail.content.criteria)
            if (stale == null && detail.summary.status != VacancyStatus.Archived) {
                SelectionContainer {
                    Text(stringResource(R.string.staff_transfer_reference, id.toString(), detail.summary.version))
                }
            }
        }
        AuthTextAction(R.string.staff_reload) { revision++ }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
    val action = selected
    if (action != null && detail != null) {
        StaffActionDialog(
            action, detail,
            onAction = { reason -> act(detail.summary.version, action, reason) },
            onSuccess = {
                updated = it
                selected = null
            },
            onStale = {
                stale = it
                selected = null
            },
            onClose = { selected = null },
            onLocalPermission = onLocalPermission,
        )
    }
}

@Composable
private fun StaffActionDialog(
    action: VacancyAction,
    detail: StaffVacancyDetails,
    onAction: suspend (String?) -> AuthResult<StaffVacancyDetails>,
    onSuccess: (StaffVacancyDetails) -> Unit,
    onStale: (AuthResult.Failure) -> Unit,
    onClose: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val label = vacancyActionLabel(action, detail.summary.status)
    val reject = action == VacancyAction.RejectApproval
    val trimmed = reason.trim()
    val acceptable = !reject || (trimmed.length in 1..2000 && '\u0000' !in trimmed)
    AlertDialog(
        onDismissRequest = { if (!working) onClose() },
        title = { Text(stringResource(label)) },
        text = {
            Column {
                Text(detail.summary.vacancy.title)
                if (reject) {
                    OutlinedTextField(
                        reason, { reason = it }, enabled = !working, minLines = 2, maxLines = 6,
                        label = { Text(stringResource(R.string.staff_rejection_reason)) },
                    )
                }
                StaffVacancyFailure(failure, onLocalPermission)
            }
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel, !working, onClose) },
        confirmButton = {
            AuthTextAction(R.string.staff_confirm, !working && acceptable) {
                if (working) return@AuthTextAction
                working = true
                scope.launch {
                    try {
                        when (val result = onAction(trimmed.takeIf { reject })) {
                            is AuthResult.Success -> onSuccess(result.value)
                            is AuthResult.Failure -> if (result.issue == AuthIssue.Conflict ||
                                result.issue == AuthIssue.InvalidVacancyTransition || result.issue == AuthIssue.NotFound
                            ) onStale(result) else failure = result
                        }
                    } finally {
                        working = false
                    }
                }
            }
        },
    )
}

@Composable
internal fun StaffVacancyFailure(failure: AuthResult.Failure?, onLocalPermission: () -> Unit) {
    if (failure?.issue == AuthIssue.Conflict) {
        Text(stringResource(R.string.staff_version_conflict), color = MaterialTheme.colorScheme.error)
    } else AuthFailure(failure, onLocalPermission)
}

@Composable
internal fun <T> StaffPicker(
    @StringRes label: Int,
    selected: T,
    values: List<T>,
    valueLabel: (T) -> Int,
    enabled: Boolean = true,
    onSelected: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
        AuthTextAction(valueLabel(selected), enabled) { expanded = true }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            for (option in values) {
                DropdownMenuItem(
                    text = { Text(stringResource(valueLabel(option))) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@StringRes
internal fun vacancyStatusLabel(status: VacancyStatus) = when (status) {
    VacancyStatus.Draft -> R.string.staff_draft
    VacancyStatus.PendingApproval -> R.string.staff_pending
    VacancyStatus.Approved -> R.string.staff_approved
    VacancyStatus.Published -> R.string.staff_published
    VacancyStatus.Paused -> R.string.staff_paused
    VacancyStatus.Closed -> R.string.staff_closed
    VacancyStatus.Archived -> R.string.staff_archived
}

@StringRes
internal fun vacancyActionLabel(action: VacancyAction, status: VacancyStatus) = when (action) {
    VacancyAction.Submit -> R.string.staff_submit
    VacancyAction.Approve -> R.string.staff_approve
    VacancyAction.RejectApproval -> R.string.staff_reject
    VacancyAction.Publish -> R.string.staff_publish
    VacancyAction.Pause -> R.string.staff_pause
    VacancyAction.Reopen -> if (status == VacancyStatus.Closed) R.string.staff_reopen_review else R.string.staff_reopen
    VacancyAction.Close -> R.string.staff_close
    VacancyAction.Archive -> R.string.staff_archive
}
