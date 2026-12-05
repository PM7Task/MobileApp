package com.example.mobileapp.feature.candidates

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateOrigin
import com.example.mobileapp.domain.CandidateDuplicateHint
import com.example.mobileapp.domain.DuplicateMatchReason
import com.example.mobileapp.domain.CandidateSort
import com.example.mobileapp.domain.CandidateSegmentFilters
import com.example.mobileapp.domain.CandidateTag
import com.example.mobileapp.domain.RecruitingCandidateCard
import com.example.mobileapp.domain.RecruitingCandidateEvent
import com.example.mobileapp.domain.RecruitingDirectoryQuery
import com.example.mobileapp.feature.account.DirectoryPage
import com.example.mobileapp.feature.applications.ApplicationReason
import com.example.mobileapp.feature.applications.RefreshApplicationsOnResume
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.applications.invalidContactCharacter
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
    onSegments: (() -> Unit)? = null,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var stage by rememberSaveable { mutableStateOf<ApplicationStage?>(null) }
    var origin by rememberSaveable { mutableStateOf<CandidateOrigin?>(null) }
    var sort by rememberSaveable { mutableStateOf(CandidateSort.Recent) }
    var tag by rememberSaveable { mutableStateOf("") }
    var reserve by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var appliedTag by rememberSaveable { mutableStateOf("") }
    var appliedReserve by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var appliedSearch by rememberSaveable { mutableStateOf("") }
    var appliedStage by rememberSaveable { mutableStateOf<ApplicationStage?>(null) }
    var appliedOrigin by rememberSaveable { mutableStateOf<CandidateOrigin?>(null) }
    var appliedSort by rememberSaveable { mutableStateOf(CandidateSort.Recent) }
    var refresh by remember { mutableIntStateOf(0) }
    val query = RecruitingDirectoryQuery(appliedSearch, appliedStage, appliedOrigin, appliedSort, appliedTag, appliedReserve)
    RefreshApplicationsOnResume { refresh++ }
    key(query) {
        DirectoryPage(
            if (forVacancy) R.string.recruiting_candidates_vacancy else R.string.recruiting_candidates_title,
            R.string.recruiting_candidates_empty, { load(it, query) }, onBack, onLocalPermission,
            refreshKey = refresh,
            header = {
                onSegments?.let { AuthTextAction(R.string.segments_title, onClick = it) }
                CandidateFilterFields(CandidateSegmentFilters(search = search, stage = stage, origin = origin, tag = tag, inReserve = reserve)) {
                    search = it.search
                    stage = it.stage
                    origin = it.origin
                    tag = it.tag
                    reserve = it.inReserve
                }
                StaffPicker(R.string.vacancies_order, sort, CandidateSort.entries, ::candidateSortLabel) { sort = it }
                AuthButton(R.string.vacancies_find, '\u0000' !in search && tag.none(::invalidContactCharacter)) {
                    appliedTag = tag.trim()
                    appliedReserve = reserve
                    appliedSearch = search.trim()
                    appliedStage = stage
                    appliedOrigin = origin
                    appliedSort = sort
                    refresh++
                }
            },
        ) { candidate ->
            CandidateDirectoryRow(candidate, openCandidate)
        }
    }
}

@Composable
internal fun RecruitingCandidateCardScreen(
    load: suspend () -> AuthResult<RecruitingCandidateCard>,
    addTag: suspend (String) -> AuthResult<CandidateTag>,
    removeTag: suspend (UUID) -> AuthResult<Unit>,
    setReserve: suspend (Boolean) -> AuthResult<Unit>,
    onTimeline: () -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    onDuplicates: (() -> Unit)? = null,
) {
    var refresh by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    RefreshApplicationsOnResume { if (!saving) refresh++ }
    var result by remember { mutableStateOf<AuthResult<RecruitingCandidateCard>?>(null) }
    LaunchedEffect(refresh) {
        result = null
        result = load()
    }
    AuthPage(R.string.recruiting_candidate_card, result == null || saving) {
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
                AuthButton(R.string.recruiting_candidate_history, !saving, onTimeline)
                onDuplicates?.let { AuthTextAction(R.string.candidate_duplicates_title, !saving, it) }
                val inReserve = candidate.inReserve
                if (inReserve != null) CandidateClassificationControls(
                    candidate.tags, inReserve, addTag, removeTag, setReserve,
                    saving, { saving = it },
                    onReload = { result = null; refresh++ }, onLocalPermission = onLocalPermission,
                )
            }
            is AuthResult.Failure -> AuthFailure(current, onLocalPermission)
            null -> Unit
        }
        AuthTextAction(R.string.staff_reload, result != null && !saving) { refresh++ }
        AuthTextAction(R.string.appearance_back, !saving, onBack)
    }
}

@Composable
internal fun CandidateDuplicatesScreen(
    load: suspend (Int) -> AuthResult<AccountPage<CandidateDuplicateHint>>,
    openCandidate: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    onMerge: (UUID) -> Unit,
) {
    var refresh by remember { mutableIntStateOf(0) }
    RefreshApplicationsOnResume { refresh++ }
    DirectoryPage(R.string.candidate_duplicates_title, R.string.candidate_duplicates_empty, load, onBack, onLocalPermission,
        refreshKey = refresh, backLabel = R.string.appearance_back,
        header = { Text(stringResource(R.string.candidate_duplicates_hint)) },
    ) { duplicate ->
        ListingCard(duplicate.displayName, stringResource(R.string.recruiting_candidate_card), { openCandidate(duplicate.candidateId) }) {
            duplicate.reasons.forEach { Text(stringResource(duplicateReasonLabel(it))) }
        }
        TextButton(onClick = { onMerge(duplicate.candidateId) }) {
            Text(stringResource(R.string.candidate_merge_review_named, duplicate.displayName))
        }
    }
}

private fun duplicateReasonLabel(reason: DuplicateMatchReason): Int = when (reason) {
    DuplicateMatchReason.SameEmail -> R.string.candidate_duplicates_same_email
    DuplicateMatchReason.SamePhone -> R.string.candidate_duplicates_same_phone
    DuplicateMatchReason.SameDisplayName -> R.string.candidate_duplicates_same_name
    DuplicateMatchReason.Unknown -> R.string.candidate_duplicates_unknown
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

@Composable
internal fun CandidateDirectoryRow(candidate: RecruitingCandidateCard, openCandidate: (UUID) -> Unit) {
    ListingCard(candidate.name, stringResource(originLabel(candidate.origin)), { openCandidate(candidate.id) }) {
        Text(stringResource(R.string.recruiting_candidates_count, candidate.applicationCount))
        if (candidate.inReserve == true) Text(stringResource(R.string.recruiting_reserve_active))
        if (candidate.tags.isNotEmpty()) Text(candidate.tags.joinToString(", ") { it.name })
    }
}

@Composable
internal fun CandidateFilterFields(
    filters: CandidateSegmentFilters,
    enabled: Boolean = true,
    onChange: (CandidateSegmentFilters) -> Unit,
) {
    AuthTextField(filters.search, { onChange(filters.copy(search = it.take(128))) }, R.string.recruiting_candidates_search, !enabled, null)
    StaffPicker(R.string.applications_stage, filters.stage, listOf<ApplicationStage?>(null) + ApplicationStage.entries,
        { if (it == null) R.string.applications_any_stage else stageLabel(it) }, enabled) { onChange(filters.copy(stage = it)) }
    StaffPicker(R.string.recruiting_candidates_origin, filters.origin, listOf<CandidateOrigin?>(null) + CandidateOrigin.entries,
        { if (it == null) R.string.recruiting_candidates_all_origins else originLabel(it) }, enabled) { onChange(filters.copy(origin = it)) }
    AuthTextField(filters.tag, { onChange(filters.copy(tag = it.take(64))) }, R.string.recruiting_tag_filter, !enabled, null)
    StaffPicker(R.string.recruiting_reserve_title, filters.inReserve, listOf(null, true, false), ::reserveLabel, enabled) {
        onChange(filters.copy(inReserve = it))
    }
}

private fun originLabel(origin: CandidateOrigin?): Int = when (origin) {
    CandidateOrigin.SelfApplied -> R.string.recruiting_candidates_self_applied
    CandidateOrigin.StaffIntake -> R.string.recruiting_candidates_staff_intake
    null -> R.string.recruiting_candidates_origin_unknown
}

internal fun candidateSortLabel(sort: CandidateSort): Int = when (sort) {
    CandidateSort.Recent -> R.string.vacancies_recent
    CandidateSort.Oldest -> R.string.vacancies_oldest
    CandidateSort.Name -> R.string.recruiting_candidates_name_order
    CandidateSort.NameDescending -> R.string.recruiting_candidates_name_reverse
}
