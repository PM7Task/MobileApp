package com.example.mobileapp.feature.applications

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.ApplicationEvent
import com.example.mobileapp.domain.ApplicationQuery
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateApplication
import com.example.mobileapp.feature.account.DirectoryPage
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.ListingCard
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun ApplicationsList(
    load: suspend (Int, ApplicationQuery) -> AuthResult<AccountPage<CandidateApplication>>,
    onOpen: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) = ApplicationListScreen(
    R.string.applications_title, R.string.applications_search, load, onBack, onLocalPermission,
) { item ->
    ListingCard(item.vacancyTitle, stringResource(stageLabel(item.stage)), { onOpen(item.id) }) {
        Text(applicationDate(item.updatedAt))
    }
}

@Composable
internal fun <T> ApplicationListScreen(
    @StringRes title: Int,
    @StringRes searchLabel: Int,
    load: suspend (Int, ApplicationQuery) -> AuthResult<AccountPage<T>>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    shortlistFilter: Boolean = false,
    onBulkTransition: (() -> Unit)? = null,
    onBoard: (() -> Unit)? = null,
    header: @Composable () -> Unit = {},
    row: @Composable (T) -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var stage by rememberSaveable { mutableStateOf<ApplicationStage?>(null) }
    var oldest by rememberSaveable { mutableStateOf(false) }
    var appliedSearch by rememberSaveable { mutableStateOf("") }
    var appliedStage by rememberSaveable { mutableStateOf<ApplicationStage?>(null) }
    var appliedOldest by rememberSaveable { mutableStateOf(false) }
    var shortlistedOnly by rememberSaveable { mutableStateOf(false) }
    var appliedShortlist by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableIntStateOf(1) }
    var revision by remember { mutableIntStateOf(0) }
    RefreshApplicationsOnResume { revision++ }
    val records by produceState<AuthResult<AccountPage<T>>?>(null, page, revision) {
        value = null
        value = load(page, ApplicationQuery(appliedSearch, appliedStage, appliedOldest, shortlistFilter && appliedShortlist))
    }
    AuthPage(title, records == null) {
        onBoard?.let { AuthTextAction(R.string.pipeline_board_title, onClick = it) }
        onBulkTransition?.let { AuthTextAction(R.string.bulk_transition_title, onClick = it) }
        header()
        AuthTextField(search, { search = it.take(128) }, searchLabel, false, null)
        StaffPicker(R.string.applications_stage, stage, listOf<ApplicationStage?>(null) + ApplicationStage.entries,
            { if (it == null) R.string.applications_any_stage else stageLabel(it) }) { stage = it }
        StaffPicker(R.string.vacancies_order, oldest, listOf(false, true),
            { if (it) R.string.vacancies_oldest else R.string.vacancies_recent }) { oldest = it }
        if (shortlistFilter) FilterChip(shortlistedOnly, { shortlistedOnly = !shortlistedOnly },
            { Text(stringResource(R.string.application_shortlist_filter)) })
        AuthButton(R.string.vacancies_find, '\u0000' !in search) {
            appliedSearch = search.trim()
            appliedStage = stage
            appliedOldest = oldest
            appliedShortlist = shortlistedOnly
            page = 1
            revision++
        }
        when (val response = records) {
            is AuthResult.Success -> {
                if (response.value.items.isEmpty()) Text(stringResource(R.string.applications_empty))
                response.value.items.forEach { row(it) }
                DirectoryPagination(response.value) { page = it }
            }
            is AuthResult.Failure -> AuthFailure(response, onLocalPermission)
            null -> Unit
        }
        AuthTextAction(R.string.staff_reload, records != null) { revision++ }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

@Composable
internal fun ApplicationDetailsScreen(
    load: suspend () -> AuthResult<CandidateApplication>,
    withdraw: suspend (Int) -> AuthResult<CandidateApplication>,
    onHistory: () -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    onOffers: (() -> Unit)? = null,
    onCommunicationTimeline: (() -> Unit)? = null,
) {
    var revision by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var failure by remember(revision) { mutableStateOf<AuthResult.Failure?>(null) }
    var updated by remember(revision) { mutableStateOf<CandidateApplication?>(null) }
    RefreshApplicationsOnResume { if (!working) { confirm = false; revision++ } }
    val result by produceState<AuthResult<CandidateApplication>?>(null, revision) {
        value = null
        value = load()
    }
    val item = updated ?: (result as? AuthResult.Success)?.value
    val stale = failure?.issue in setOf(AuthIssue.Conflict, AuthIssue.InvalidVacancyTransition, AuthIssue.NotFound)
    val coroutine = rememberCoroutineScope()
    BackHandler(working) {}
    AuthPage(R.string.applications_detail, result == null || working) {
        when (failure?.issue) {
            AuthIssue.Conflict, AuthIssue.InvalidVacancyTransition ->
                Text(stringResource(R.string.applications_stale), color = MaterialTheme.colorScheme.error)
            else -> AuthFailure(failure ?: result as? AuthResult.Failure, onLocalPermission)
        }
        if (item != null) {
            Text(item.vacancyTitle, style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(stageLabel(item.stage)))
            ApplicationReason(item.statusReason)
            Text(applicationDate(item.updatedAt))
            AuthButton(R.string.applications_history, !working, onHistory)
            onOffers?.let { AuthTextAction(R.string.offers_title, !working, it) }
            onCommunicationTimeline?.let { AuthTextAction(R.string.communication_timeline, !working, it) }
            if (item.canWithdraw && !stale) AuthTextAction(R.string.applications_withdraw, !working) { confirm = true }
        }
        AuthTextAction(R.string.staff_reload, !working && result != null) { revision++ }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }
    if (confirm && item != null) {
        AlertDialog(
            onDismissRequest = { if (!working) confirm = false },
            title = { Text(stringResource(R.string.applications_withdraw)) },
            text = { Text(stringResource(R.string.applications_withdraw_confirm, item.vacancyTitle)) },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !working) { confirm = false } },
            confirmButton = { AuthTextAction(R.string.staff_confirm, !working) {
                if (working) return@AuthTextAction
                working = true
                coroutine.launch {
                    try {
                        when (val response = withdraw(item.version)) {
                            is AuthResult.Success -> {
                                updated = response.value
                                failure = null
                            }
                            is AuthResult.Failure -> failure = response
                        }
                    } finally {
                        working = false
                        confirm = false
                    }
                }
            } },
        )
    }
}

@Composable
internal fun ApplicationTimelineScreen(
    load: suspend (Int) -> AuthResult<AccountPage<ApplicationEvent>>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var revision by remember { mutableIntStateOf(0) }
    RefreshApplicationsOnResume { revision++ }
    DirectoryPage(R.string.applications_history, R.string.applications_history_empty, load, onBack, onLocalPermission,
        refreshKey = revision,
    ) { event ->
        HorizontalDivider()
        Text(stringResource(stageLabel(event.stage)), style = MaterialTheme.typography.titleMedium)
        ApplicationReason(event.statusReason)
        Text(applicationDate(event.occurredAt))
    }
}

@Composable
internal fun VacancyApplicationAction(
    title: String,
    apply: suspend () -> AuthResult<CandidateApplication>,
    onApplied: (UUID) -> Unit,
    onApplications: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val coroutine = rememberCoroutineScope()
    BackHandler(working) {}
    if (failure?.issue == AuthIssue.NotFound) {
        Text(stringResource(R.string.applications_unpublished), color = MaterialTheme.colorScheme.error)
    } else AuthFailure(failure, onLocalPermission)
    if (failure?.issue == AuthIssue.ApplicationExists || failure?.issue == AuthIssue.IdempotencyConflict) {
        AuthTextAction(R.string.applications_title, onClick = onApplications)
    } else if (failure?.issue != AuthIssue.NotFound) {
        AuthButton(R.string.applications_apply, !working) { confirm = true }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { if (!working) confirm = false },
            title = { Text(stringResource(R.string.applications_apply)) },
            text = { Text(stringResource(R.string.applications_apply_confirm, title)) },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !working) { confirm = false } },
            confirmButton = { AuthTextAction(R.string.staff_confirm, !working) {
                if (working) return@AuthTextAction
                working = true
                coroutine.launch {
                    try {
                        when (val result = apply()) {
                            is AuthResult.Success -> onApplied(result.value.id)
                            is AuthResult.Failure -> failure = result
                        }
                    } finally {
                        working = false
                        confirm = false
                    }
                }
            } },
        )
    }
}

@Composable
internal fun RefreshApplicationsOnResume(refresh: () -> Unit) {
    var paused by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { paused = true }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (paused) {
            paused = false
            refresh()
        }
    }
}

@Composable
internal fun applicationDate(value: Instant): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale) }
    return format.withZone(ZoneId.systemDefault()).format(value)
}

@Composable
internal fun ApplicationReason(value: String?) {
    val label = when (value) {
        "candidate_merged" -> R.string.candidate_merge_history
        "candidate_withdrew" -> R.string.applications_candidate_withdrew
        "application_rejected" -> R.string.application_transition_rejected
        "application_transferred" -> R.string.application_transfer_history_source
        "application_received_by_transfer" -> R.string.application_transfer_history_target
        else -> null
    }
    if (label != null) Text(stringResource(label))
    else if (!value.isNullOrBlank()) Text(value)
}

internal fun stageLabel(stage: ApplicationStage?) = when (stage) {
    ApplicationStage.New -> R.string.applications_new
    ApplicationStage.Screening -> R.string.applications_screening
    ApplicationStage.Interview -> R.string.applications_interview
    ApplicationStage.Assessment -> R.string.applications_assessment
    ApplicationStage.FinalDecision -> R.string.applications_final
    ApplicationStage.Offer -> R.string.applications_offer
    ApplicationStage.Hired -> R.string.applications_hired
    ApplicationStage.Rejected -> R.string.applications_rejected
    ApplicationStage.Withdrawn -> R.string.applications_withdrawn
    null -> R.string.applications_unknown
}
