package com.example.mobileapp.feature.applications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.ApplicationQuery
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.pipeline.pipelineRoleLabel
import com.example.mobileapp.feature.vacancies.ListingCard
import java.time.Instant
import java.util.UUID

@Composable
internal fun PipelineBoardScreen(
    load: suspend (Int, ApplicationQuery) -> AuthResult<AccountPage<StaffApplication>>,
    onOpen: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var appliedSearch by rememberSaveable { mutableStateOf("") }
    var shortlist by rememberSaveable { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    val focus = LocalFocusManager.current
    RefreshApplicationsOnResume { revision++ }

    Scaffold { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).imePadding().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.pipeline_board_title), Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium)
            AuthTextField(search, { search = it.take(128) }, R.string.staff_applications_search, false, null)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(shortlist, { shortlist = !shortlist }, { Text(stringResource(R.string.application_shortlist_filter)) })
                AuthTextAction(R.string.vacancies_find, '\u0000' !in search) {
                    focus.clearFocus()
                    if (appliedSearch == search.trim()) revision++
                    appliedSearch = search.trim()
                }
            }
            val filters = ApplicationQuery(search = appliedSearch, shortlistedOnly = shortlist)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                if (maxWidth >= 840.dp) PipelineColumns(filters, revision, load, onOpen, onLocalPermission)
                else PipelineGroups(filters, revision, load, onOpen, onLocalPermission)
            }
            AuthTextAction(R.string.appearance_back, onClick = onBack)
        }
    }
}

@Composable
private fun PipelineGroups(
    filters: ApplicationQuery,
    revision: Int,
    load: suspend (Int, ApplicationQuery) -> AuthResult<AccountPage<StaffApplication>>,
    onOpen: (UUID) -> Unit,
    onLocalPermission: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf<ApplicationStage?>(ApplicationStage.New) }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ApplicationStage.entries, key = { it.wireName }) { stage ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val label = stringResource(stageLabel(stage))
                    TextButton({ expanded = if (expanded == stage) null else stage }, Modifier.fillMaxWidth()) {
                        Text(label, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    }
                    if (expanded == stage) PipelineLane(stage, filters, revision, load, onOpen, onLocalPermission)
                }
            }
        }
    }
}

@Composable
private fun PipelineColumns(
    filters: ApplicationQuery,
    revision: Int,
    load: suspend (Int, ApplicationQuery) -> AuthResult<AccountPage<StaffApplication>>,
    onOpen: (UUID) -> Unit,
    onLocalPermission: () -> Unit,
) {
    LazyRow(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(ApplicationStage.entries, key = { it.wireName }) { stage ->
            OutlinedCard(Modifier.width(280.dp).fillParentMaxHeight()) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(stageLabel(stage)), Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium)
                    PipelineLane(stage, filters, revision, load, onOpen, onLocalPermission)
                }
            }
        }
    }
}

@Composable
private fun PipelineLane(
    stage: ApplicationStage,
    filters: ApplicationQuery,
    revision: Int,
    load: suspend (Int, ApplicationQuery) -> AuthResult<AccountPage<StaffApplication>>,
    onOpen: (UUID) -> Unit,
    onLocalPermission: () -> Unit,
) {
    var page by rememberSaveable(filters.search, filters.shortlistedOnly) { mutableIntStateOf(1) }
    var retry by remember { mutableIntStateOf(0) }
    val records by produceState<AuthResult<AccountPage<StaffApplication>>?>(null, stage, filters, page, revision, retry) {
        value = null
        value = load(page, filters.copy(stage = stage))
    }
    when (val result = records) {
        is AuthResult.Success -> {
            val group = result.value
            Text(stringResource(R.string.pipeline_board_total, group.total))
            if (group.items.isEmpty()) Text(stringResource(R.string.applications_empty))
            for (application in group.items) {
                ListingCard(application.candidateName, application.vacancyTitle, { onOpen(application.id) }) {
                    if (application.shortlisted) Text(stringResource(R.string.application_shortlisted))
                    application.stageDueAt?.let { due ->
                        val label = if (due.isBefore(Instant.now())) R.string.application_stage_overdue else R.string.application_stage_due
                        Text(stringResource(label, applicationDate(due)))
                    }
                    application.stageAssigneeRole?.let {
                        Text(stringResource(R.string.pipeline_assignee, stringResource(pipelineRoleLabel(it))))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DirectoryPagination(group) { page = it }
            }
        }
        is AuthResult.Failure -> {
            AuthFailure(result, onLocalPermission)
            AuthTextAction(R.string.auth_retry) { retry++ }
        }
        null -> LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}
