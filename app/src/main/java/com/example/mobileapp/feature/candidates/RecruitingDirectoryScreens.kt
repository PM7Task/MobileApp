package com.example.mobileapp.feature.candidates

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateOrigin
import com.example.mobileapp.domain.CandidateSort
import com.example.mobileapp.domain.RecruitingCandidateCard
import com.example.mobileapp.domain.RecruitingCandidateEvent
import com.example.mobileapp.domain.RecruitingDirectoryQuery
import com.example.mobileapp.feature.account.DirectoryPage
import com.example.mobileapp.feature.applications.ApplicationReason
import com.example.mobileapp.feature.applications.RefreshApplicationsOnResume
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.applications.stageLabel
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.ListingCard
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.UUID

@Composable
internal fun RecruitingDirectoryScreen(
    forVacancy: Boolean,
    load: suspend (Int, RecruitingDirectoryQuery) -> AuthResult<AccountPage<RecruitingCandidateCard>>,
    openCandidate: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var stage by rememberSaveable { mutableStateOf<ApplicationStage?>(null) }
    var origin by rememberSaveable { mutableStateOf<CandidateOrigin?>(null) }
    var sort by rememberSaveable { mutableStateOf(CandidateSort.Recent) }
    var appliedSearch by rememberSaveable { mutableStateOf("") }
    var appliedStage by rememberSaveable { mutableStateOf<ApplicationStage?>(null) }
    var appliedOrigin by rememberSaveable { mutableStateOf<CandidateOrigin?>(null) }
    var appliedSort by rememberSaveable { mutableStateOf(CandidateSort.Recent) }
    var refresh by remember { mutableIntStateOf(0) }
    val query = RecruitingDirectoryQuery(appliedSearch, appliedStage, appliedOrigin, appliedSort)
    RefreshApplicationsOnResume { refresh++ }
    key(query) {
        DirectoryPage(
            if (forVacancy) R.string.recruiting_candidates_vacancy else R.string.recruiting_candidates_title,
            R.string.recruiting_candidates_empty, { load(it, query) }, onBack, onLocalPermission,
            refreshKey = refresh,
            header = {
                AuthTextField(search, { search = it.take(128) }, R.string.recruiting_candidates_search, false, null)
                StaffPicker(R.string.applications_stage, stage, listOf<ApplicationStage?>(null) + ApplicationStage.entries,
                    { if (it == null) R.string.applications_any_stage else stageLabel(it) }) { stage = it }
                StaffPicker(R.string.recruiting_candidates_origin, origin, listOf<CandidateOrigin?>(null) + CandidateOrigin.entries,
                    { if (it == null) R.string.recruiting_candidates_all_origins else originLabel(it) }) { origin = it }
                StaffPicker(R.string.vacancies_order, sort, CandidateSort.entries, ::candidateSortLabel) { sort = it }
                AuthButton(R.string.vacancies_find, '\u0000' !in search) {
                    appliedSearch = search.trim()
                    appliedStage = stage
                    appliedOrigin = origin
                    appliedSort = sort
                    refresh++
                }
            },
        ) { candidate ->
            ListingCard(candidate.name, stringResource(originLabel(candidate.origin)), { openCandidate(candidate.id) }) {
                Text(stringResource(R.string.recruiting_candidates_count, candidate.applicationCount))
            }
        }
    }
}

@Composable
internal fun RecruitingCandidateCardScreen(
    load: suspend () -> AuthResult<RecruitingCandidateCard>,
    onTimeline: () -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var refresh by remember { mutableIntStateOf(0) }
    RefreshApplicationsOnResume { refresh++ }
    val result by produceState<AuthResult<RecruitingCandidateCard>?>(null, refresh) {
        value = null
        value = load()
    }
    AuthPage(R.string.recruiting_candidate_card, result == null) {
        when (val current = result) {
            is AuthResult.Success -> {
                val candidate = current.value
                Text(candidate.name, style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(originLabel(candidate.origin)))
                Text(stringResource(R.string.recruiting_candidates_since, applicationDate(candidate.createdAt)))
                Text(stringResource(R.string.recruiting_candidates_count, candidate.applicationCount))
                candidate.lastApplicationAt?.let {
                    Text(stringResource(R.string.recruiting_candidates_last_application, applicationDate(it)))
                }
                AuthButton(R.string.recruiting_candidate_history, onClick = onTimeline)
            }
            is AuthResult.Failure -> AuthFailure(current, onLocalPermission)
            null -> Unit
        }
        AuthTextAction(R.string.staff_reload, result != null) { refresh++ }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

@Composable
internal fun RecruitingCandidateHistoryScreen(
    load: suspend (Int) -> AuthResult<AccountPage<RecruitingCandidateEvent>>,
    openApplication: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var refresh by remember { mutableIntStateOf(0) }
    RefreshApplicationsOnResume { refresh++ }
    DirectoryPage(R.string.recruiting_candidate_history, R.string.applications_history_empty, load, onBack, onLocalPermission,
        refreshKey = refresh,
    ) { event ->
        ListingCard(event.vacancyTitle, stringResource(stageLabel(event.stage)), { openApplication(event.applicationId) }) {
            ApplicationReason(event.statusReason)
            Text(applicationDate(event.occurredAt))
        }
    }
}

private fun originLabel(origin: CandidateOrigin?): Int = when (origin) {
    CandidateOrigin.SelfApplied -> R.string.recruiting_candidates_self_applied
    CandidateOrigin.StaffIntake -> R.string.recruiting_candidates_staff_intake
    null -> R.string.recruiting_candidates_origin_unknown
}

private fun candidateSortLabel(sort: CandidateSort): Int = when (sort) {
    CandidateSort.Recent -> R.string.vacancies_recent
    CandidateSort.Oldest -> R.string.vacancies_oldest
    CandidateSort.Name -> R.string.recruiting_candidates_name_order
    CandidateSort.NameDescending -> R.string.recruiting_candidates_name_reverse
}
