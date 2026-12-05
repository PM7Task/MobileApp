package com.example.mobileapp.feature.candidates

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.StaffVacancySummary
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.applications.openStaffApplication
import java.util.UUID

internal const val RECRUITING_DIRECTORY = "recruiting-directory"
private const val CARD = "recruiting-candidate"
private const val HISTORY = "recruiting-candidate-history"
private const val DUPLICATES = "recruiting-candidate-duplicates"
private const val MERGE = "recruiting-candidate-merge"
private const val SEGMENTS = "candidate-segments"
private const val SEGMENT_RESULTS = "candidate-segment-results"

internal fun NavController.openRecruitingDirectory(vacancyId: UUID? = null) {
    navigate(if (vacancyId == null) RECRUITING_DIRECTORY else "$RECRUITING_DIRECTORY?vacancyId=$vacancyId") { launchSingleTop = true }
}

internal fun NavController.openRecruitingCandidate(id: UUID) {
    navigate("$CARD/$id") { launchSingleTop = true }
}

internal fun NavGraphBuilder.recruitingDirectoryRoutes(
    navigation: NavController,
    scope: StaffVacancyScope,
    model: RecruitingDirectoryViewModel,
    onLocalPermission: () -> Unit,
    openApplication: ((UUID) -> Unit) = navigation::openStaffApplication,
    loadVacancies: (suspend (Int) -> AuthResult<AccountPage<StaffVacancySummary>>)? = null,
) {
    if (scope.role != UserRole.Hr) return
    val back = { navigation.popBackStack(); Unit }
    composable("$RECRUITING_DIRECTORY?vacancyId={vacancyId}", arguments = listOf(navArgument("vacancyId") {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    })) { entry ->
        val filter = entry.arguments?.getString("vacancyId")
        val vacancy = filter?.let(::directoryUuid)
        if (filter == null || vacancy != null) RecruitingDirectoryScreen(
            vacancy != null, { page, query -> model.candidates(scope, vacancy, page, query) },
            navigation::openRecruitingCandidate, back, onLocalPermission,
            onSegments = {
                navigation.navigate(if (vacancy == null) SEGMENTS else "$SEGMENTS?vacancyId=$vacancy") { launchSingleTop = true }
            },
        )
    }
    composable("$SEGMENTS?vacancyId={vacancyId}", arguments = listOf(navArgument("vacancyId") {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    })) { entry ->
        val vacancy = entry.arguments?.getString("vacancyId")?.let(::directoryUuid)
        CandidateSegmentsScreen(
            vacancy, { page, search -> model.segments(scope, page, search) }, loadVacancies,
            { original, name, filters -> model.saveSegment(scope, original, name, filters) },
            { model.deleteSegment(scope, it) },
            { id -> navigation.navigate("$SEGMENT_RESULTS/$id") { launchSingleTop = true } },
            back, onLocalPermission,
        )
    }
    composable("$SEGMENT_RESULTS/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::directoryUuid)
        if (id != null) CandidateSegmentResultsScreen(
            { page, sort -> model.segmentCandidates(scope, id, page, sort) },
            navigation::openRecruitingCandidate, back, onLocalPermission,
        )
    }
    composable("$CARD/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::directoryUuid)
        if (id != null) RecruitingCandidateCardScreen(
            { model.candidate(scope, id) },
            { name -> model.addTag(scope, id, name) },
            { tagId -> model.removeTag(scope, id, tagId) },
            { inReserve -> model.setReserve(scope, id, inReserve) },
            { navigation.navigate("$HISTORY/$id") { launchSingleTop = true } },
            back, onLocalPermission,
            onDuplicates = { navigation.navigate("$DUPLICATES/$id") { launchSingleTop = true } },
        )
    }
    composable("$DUPLICATES/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::directoryUuid)
        if (id != null) CandidateDuplicatesScreen(
            { page -> model.duplicates(scope, id, page) }, navigation::openRecruitingCandidate, back, onLocalPermission,
            onMerge = { other -> navigation.navigate("$MERGE/$id/$other") { launchSingleTop = true } },
        )
    }
    composable("$MERGE/{original}/{other}") { entry ->
        val original = entry.arguments?.getString("original")?.let(::directoryUuid)
        val other = entry.arguments?.getString("other")?.let(::directoryUuid)
        if (original != null && other != null && original != other) CandidateMergeScreen(
            original, other, { id -> model.candidate(scope, id) }, { model.merge(scope, it) },
            onBack = back,
            onMerged = { target ->
                navigation.popBackStack("$CARD/$original", inclusive = true)
                navigation.openRecruitingCandidate(target)
            },
            onLocalPermission = onLocalPermission,
        )
    }
    composable("$HISTORY/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::directoryUuid)
        if (id != null) RecruitingCandidateHistoryScreen(
            { page -> model.timeline(scope, id, page) }, openApplication, back, onLocalPermission,
        )
    }
}

private fun directoryUuid(value: String) = runCatching { parseUuid(value) }.getOrNull()
