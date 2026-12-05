package com.example.mobileapp.feature.candidates

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateSegment
import com.example.mobileapp.domain.CandidateSegmentFilters
import com.example.mobileapp.domain.CandidateSort
import com.example.mobileapp.domain.RecruitingCandidateCard
import com.example.mobileapp.domain.StaffVacancySummary
import com.example.mobileapp.feature.account.DirectoryPage
import com.example.mobileapp.feature.applications.RefreshApplicationsOnResume
import com.example.mobileapp.feature.applications.invalidContactCharacter
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.ListingCard
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun CandidateSegmentsScreen(
    initialVacancy: UUID?,
    load: suspend (Int, String) -> AuthResult<AccountPage<CandidateSegment>>,
    loadVacancies: (suspend (Int) -> AuthResult<AccountPage<StaffVacancySummary>>)?,
    save: suspend (CandidateSegment?, String, CandidateSegmentFilters) -> AuthResult<CandidateSegment>,
    delete: suspend (CandidateSegment) -> AuthResult<Unit>,
    openResults: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var appliedSearch by rememberSaveable { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(false) }
    var original by remember { mutableStateOf<CandidateSegment?>(null) }
    RefreshApplicationsOnResume { refresh++ }
    if (editing) {
        val current = original
        CandidateSegmentEditor(
            current, initialVacancy, loadVacancies, { name, filters -> save(current, name, filters) },
            if (current == null) null else ({ delete(current) }),
            onClose = { editing = false }, onReload = { editing = false; refresh++ },
            onLocalPermission = onLocalPermission,
        )
        return
    }
    key(appliedSearch) {
        DirectoryPage(R.string.segments_title, R.string.segments_empty, { load(it, appliedSearch) }, onBack, onLocalPermission,
            refreshKey = refresh,
            header = {
                AuthButton(R.string.segments_create) {
                    original = null
                    editing = true
                }
                AuthTextField(search, { search = it.take(120) }, R.string.segments_search, false, null)
                AuthTextAction(R.string.vacancies_find, '\u0000' !in search) {
                    appliedSearch = search.trim()
                    refresh++
                }
            },
        ) { segment ->
            ListingCard(segment.name, stringResource(R.string.segments_results), { openResults(segment.id) }) {}
            AuthTextAction(R.string.segments_edit) {
                original = segment
                editing = true
            }
        }
    }
}

@Composable
private fun CandidateSegmentEditor(
    original: CandidateSegment?,
    initialVacancy: UUID?,
    loadVacancies: (suspend (Int) -> AuthResult<AccountPage<StaffVacancySummary>>)?,
    save: suspend (String, CandidateSegmentFilters) -> AuthResult<CandidateSegment>,
    delete: (suspend () -> AuthResult<Unit>)?,
    onClose: () -> Unit,
    onReload: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var name by remember { mutableStateOf(original?.name.orEmpty()) }
    var filters by remember { mutableStateOf(original?.filters ?: CandidateSegmentFilters(vacancyId = initialVacancy)) }
    var vacancyTitle by remember { mutableStateOf<String?>(null) }
    var choosingVacancy by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val coroutine = rememberCoroutineScope()
    val stale = failure?.issue == AuthIssue.Conflict
    val clean = name.trim()
    val normalized = filters.copy(search = filters.search.trim(), tag = filters.tag.trim())

    BackHandler {
        if (!working) {
            if (choosingVacancy) choosingVacancy = false else onClose()
        }
    }
    if (choosingVacancy && loadVacancies != null) {
        DirectoryPage(R.string.segments_choose_vacancy, R.string.vacancies_empty, loadVacancies,
            { choosingVacancy = false }, onLocalPermission,
        ) { vacancy ->
            ListingCard(vacancy.vacancy.title, vacancy.vacancy.company, {
                filters = filters.copy(vacancyId = vacancy.vacancy.id)
                vacancyTitle = vacancy.vacancy.title
                if (!stale) failure = null
                choosingVacancy = false
            }) {}
        }
        return
    }

    fun submit(action: suspend () -> AuthResult<*>) {
        if (working) return
        working = true
        failure = null
        coroutine.launch {
            try {
                when (val result = action()) {
                    is AuthResult.Success -> onReload()
                    is AuthResult.Failure -> failure = result
                }
            } finally {
                confirmDelete = false
                working = false
            }
        }
    }

    AuthPage(if (original == null) R.string.segments_create else R.string.segments_edit, working) {
        when (failure?.issue) {
            AuthIssue.Conflict -> {
                Text(stringResource(R.string.segments_conflict), color = MaterialTheme.colorScheme.error)
                AuthTextAction(R.string.staff_reload, !working, onReload)
            }
            AuthIssue.NotFound -> Text(stringResource(R.string.segments_not_found), color = MaterialTheme.colorScheme.error)
            else -> AuthFailure(failure, onLocalPermission)
        }
        AuthTextField(name, { name = it.take(120) }, R.string.segments_name, working, null)
        Text(vacancyTitle ?: stringResource(if (filters.vacancyId == null) R.string.segments_all_vacancies else R.string.segments_one_vacancy))
        if (loadVacancies != null) AuthTextAction(R.string.segments_choose_vacancy, !working) { choosingVacancy = true }
        if (filters.vacancyId != null) AuthTextAction(R.string.segments_clear_vacancy, !working) {
            filters = filters.copy(vacancyId = null)
            vacancyTitle = null
            if (!stale) failure = null
        }
        CandidateFilterFields(filters, !working) { filters = it }
        val valid = clean.length in 1..120 && name.none(::invalidContactCharacter) &&
            '\u0000' !in filters.search && filters.tag.none(::invalidContactCharacter)
        AuthButton(R.string.profile_save, !working && !stale && valid &&
            (original == null || clean != original.name || normalized != original.filters)) {
            submit { save(clean, normalized) }
        }
        if (delete != null) AuthTextAction(R.string.segments_delete, !working && !stale) { confirmDelete = true }
        AuthTextAction(R.string.appearance_back, !working, onClose)
    }
    if (confirmDelete && delete != null && original != null) {
        AlertDialog(
            onDismissRequest = { if (!working) confirmDelete = false },
            title = { Text(stringResource(R.string.segments_delete)) },
            text = { Text(stringResource(R.string.segments_delete_confirm, original.name)) },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !working) { confirmDelete = false } },
            confirmButton = { AuthTextAction(R.string.staff_confirm, !working) { submit(delete) } },
        )
    }
}

@Composable
internal fun CandidateSegmentResultsScreen(
    load: suspend (Int, CandidateSort) -> AuthResult<AccountPage<RecruitingCandidateCard>>,
    openCandidate: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var sort by rememberSaveable { mutableStateOf(CandidateSort.Recent) }
    var refresh by remember { mutableIntStateOf(0) }
    RefreshApplicationsOnResume { refresh++ }
    key(sort) {
        DirectoryPage(R.string.segments_results, R.string.recruiting_candidates_empty, { load(it, sort) }, onBack, onLocalPermission,
            refreshKey = refresh,
            header = {
                StaffPicker(R.string.vacancies_order, sort, CandidateSort.entries, ::candidateSortLabel) { sort = it }
            },
        ) { candidate -> CandidateDirectoryRow(candidate, openCandidate) }
    }
}
