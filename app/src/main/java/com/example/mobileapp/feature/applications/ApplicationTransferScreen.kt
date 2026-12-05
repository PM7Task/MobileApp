package com.example.mobileapp.feature.applications

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.ApplicationTransferRequest
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.StaffVacancySummary
import com.example.mobileapp.domain.VacancyStatus
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.ListingCard
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun ApplicationTransferScreen(
    loadSource: suspend () -> AuthResult<StaffApplication>,
    loadVacancies: suspend (Int, String) -> AuthResult<AccountPage<StaffVacancySummary>>,
    transfer: suspend (ApplicationTransferRequest) -> AuthResult<UUID>,
    onBack: () -> Unit,
    onTransferred: (UUID) -> Unit,
    onLocalPermission: () -> Unit,
) {
    var revision by remember { mutableIntStateOf(0) }
    val sourceResult by produceState<AuthResult<StaffApplication>?>(null, revision) {
        value = null
        value = loadSource()
    }
    val source = (sourceResult as? AuthResult.Success)?.value
    var target by remember { mutableStateOf<StaffVacancySummary?>(null) }
    var reason by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var transferred by remember { mutableStateOf<UUID?>(null) }
    val coroutine = rememberCoroutineScope()
    val destination = target
    val requiresSourceReload = when (failure?.issue) {
        AuthIssue.Conflict, AuthIssue.InvalidVacancyTransition, AuthIssue.NotFound, AuthIssue.Forbidden,
        AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected -> true
        else -> false
    }

    BackHandler(saving) {}
    AuthPage(R.string.application_transfer_title, sourceResult == null || saving) {
        val receipt = transferred
        when {
            receipt != null -> {
                Text(stringResource(R.string.application_transfer_success))
                AuthButton(R.string.application_transfer_open) { onTransferred(receipt) }
            }
            source != null -> {
                Text(source.candidateName, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.application_transfer_source, source.vacancyTitle))
                if (source.canTransfer) {
                    if (destination == null) {
                        TransferVacancyPicker(source.vacancyId, loadVacancies, { target = it }, onLocalPermission)
                    } else {
                        Text(stringResource(R.string.application_transfer_target, destination.vacancy.title))
                        AuthTextAction(R.string.application_transfer_change, !saving && !requiresSourceReload) {
                            target = null
                            failure = null
                        }
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it.take(1000) },
                            enabled = !saving && !requiresSourceReload,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.application_transfer_reason)) },
                        )
                        val destinationBlocked = failure?.issue == AuthIssue.VacancyNotOpen ||
                            failure?.issue == AuthIssue.ApplicationExists
                        AuthButton(
                            R.string.application_transfer_review,
                            !saving && !requiresSourceReload && !destinationBlocked && reason.isNotBlank() && '\u0000' !in reason,
                        ) { confirm = true }
                    }
                } else {
                    Text(stringResource(R.string.application_transfer_not_available))
                }
            }
            else -> AuthFailure(sourceResult as? AuthResult.Failure, onLocalPermission)
        }
        when (failure?.issue) {
            AuthIssue.Conflict, AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected ->
                Text(stringResource(R.string.application_transfer_reload_required), color = MaterialTheme.colorScheme.error)
            AuthIssue.InvalidVacancyTransition ->
                Text(stringResource(R.string.application_transfer_not_available), color = MaterialTheme.colorScheme.error)
            else -> AuthFailure(failure, onLocalPermission)
        }
        if (requiresSourceReload || sourceResult is AuthResult.Failure) {
            AuthTextAction(R.string.staff_reload, !saving) {
                failure = null
                target = null
                revision++
            }
        }
        AuthTextAction(R.string.appearance_back, !saving, onBack)
    }

    if (confirm && source != null && destination != null) {
        AlertDialog(
            onDismissRequest = { if (!saving) confirm = false },
            title = { Text(stringResource(R.string.application_transfer_title)) },
            text = { Text(stringResource(R.string.application_transfer_confirm, source.vacancyTitle, destination.vacancy.title)) },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !saving) { confirm = false } },
            confirmButton = {
                AuthTextAction(R.string.staff_confirm, !saving) {
                    if (saving) return@AuthTextAction
                    saving = true
                    coroutine.launch {
                        try {
                            when (val result = transfer(ApplicationTransferRequest(source, destination.vacancy.id, reason))) {
                                is AuthResult.Success -> transferred = result.value
                                is AuthResult.Failure -> failure = result
                            }
                        } finally {
                            confirm = false
                            saving = false
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun TransferVacancyPicker(
    sourceVacancy: UUID,
    load: suspend (Int, String) -> AuthResult<AccountPage<StaffVacancySummary>>,
    select: (StaffVacancySummary) -> Unit,
    onLocalPermission: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var applied by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(1) }
    var revision by remember { mutableIntStateOf(0) }
    val vacancies by produceState<AuthResult<AccountPage<StaffVacancySummary>>?>(null, applied, page, revision) {
        value = null
        value = load(page, applied)
    }
    AuthTextField(search, { search = it.take(128) }, R.string.application_transfer_search, false, null)
    AuthButton(R.string.vacancies_find, '\u0000' !in search) {
        applied = search.trim()
        page = 1
        revision++
    }
    when (val result = vacancies) {
        is AuthResult.Success -> {
            val candidates = result.value.items.filter { it.vacancy.id != sourceVacancy && it.status == VacancyStatus.Published }
            if (candidates.isEmpty()) Text(stringResource(R.string.application_transfer_empty))
            candidates.forEach { option ->
                ListingCard(option.vacancy.title, option.vacancy.location, { select(option) }) {}
            }
            DirectoryPagination(result.value) { page = it }
        }
        is AuthResult.Failure -> {
            AuthFailure(result, onLocalPermission)
            AuthTextAction(R.string.staff_reload) { revision++ }
        }
        null -> Text(stringResource(R.string.application_transfer_loading))
    }
}
