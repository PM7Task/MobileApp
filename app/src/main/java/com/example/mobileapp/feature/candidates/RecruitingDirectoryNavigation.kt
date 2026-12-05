package com.example.mobileapp.feature.candidates

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.applications.openStaffApplication
import java.util.UUID

internal const val RECRUITING_DIRECTORY = "recruiting-directory"
private const val CARD = "recruiting-candidate"
private const val HISTORY = "recruiting-candidate-history"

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
