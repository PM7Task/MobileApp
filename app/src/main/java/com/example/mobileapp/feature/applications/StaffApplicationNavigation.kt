package com.example.mobileapp.feature.applications

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.StaffVacancyQuery
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.VacancyStatus
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.candidates.openRecruitingCandidate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.vacancies.ListingCard
import com.example.mobileapp.feature.vacancies.StaffVacanciesViewModel
import java.util.UUID

private const val LIST = "staff-applications"
private const val DETAIL = "staff-application"
private const val TIMELINE = "staff-application-timeline"
private const val TRANSFER = "staff-application-transfer"

internal fun NavController.openStaffApplications(vacancyId: UUID? = null) {
    navigate(if (vacancyId == null) LIST else "$LIST?vacancyId=$vacancyId") { launchSingleTop = true }
}

internal fun NavController.openStaffApplication(id: UUID) {
    navigate("$DETAIL/$id") { launchSingleTop = true }
}

internal fun NavGraphBuilder.staffApplicationRoutes(
    navigation: NavController,
    scope: StaffVacancyScope,
    model: StaffApplicationsViewModel,
    onLocalPermission: () -> Unit,
    showCandidate: Boolean = false,
    vacancies: StaffVacanciesViewModel? = null,
) {
    if (!scope.canBrowse) return
    val back = { navigation.popBackStack(); Unit }
    val canTransfer = scope.role == UserRole.Hr && vacancies != null
    composable("$LIST?vacancyId={vacancyId}", arguments = listOf(navArgument("vacancyId") {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    })) { entry ->
        val filter = entry.arguments?.getString("vacancyId")
        val vacancyId = filter?.let(::applicationId)
        if (filter == null || vacancyId != null) ApplicationListScreen(
            if (vacancyId == null) R.string.staff_applications_title else R.string.staff_applications_vacancy,
            R.string.staff_applications_search,
            { page, query -> model.list(scope, vacancyId, page, query) },
            back, onLocalPermission,
        ) { application ->
            ListingCard(application.candidateName, application.vacancyTitle, {
                navigation.openStaffApplication(application.id)
            }) {
                Text(stringResource(stageLabel(application.stage)))
                Text(applicationDate(application.updatedAt))
            }
        }
    }
    composable("$DETAIL/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::applicationId)
        if (id != null) StaffApplicationDetailScreen(
            { model.detail(scope, id) },
            { navigation.navigate("$TIMELINE/$id") { launchSingleTop = true } },
            if (showCandidate) navigation::openRecruitingCandidate else null,
            if (canTransfer) ({ navigation.navigate("$TRANSFER/$id") { launchSingleTop = true } }) else null,
            back, onLocalPermission,
        )
    }
    if (vacancies != null && canTransfer) composable("$TRANSFER/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::applicationId)
        if (id != null) ApplicationTransferScreen(
            loadSource = { model.detail(scope, id) },
            loadVacancies = { page, search ->
                vacancies.list(scope, StaffVacancyQuery(search = search, status = VacancyStatus.Published), page)
            },
            transfer = { model.transfer(scope, it) },
            onBack = back,
            onTransferred = { target ->
                navigation.popBackStack()
                navigation.openStaffApplication(target)
            },
            onLocalPermission = onLocalPermission,
        )
    }
    composable("$TIMELINE/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::applicationId)
        if (id != null) ApplicationTimelineScreen({ page -> model.timeline(scope, id, page) }, back, onLocalPermission)
    }
}

private fun applicationId(value: String) = runCatching { parseUuid(value) }.getOrNull()

@Composable
private fun StaffApplicationDetailScreen(
    load: suspend () -> AuthResult<StaffApplication>,
    onHistory: () -> Unit,
    onCandidate: ((UUID) -> Unit)?,
    onTransfer: (() -> Unit)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var revision by remember { mutableIntStateOf(0) }
    RefreshApplicationsOnResume { revision++ }
    val result by produceState<AuthResult<StaffApplication>?>(null, revision) {
        value = null
        value = load()
    }
    AuthPage(R.string.applications_detail, result == null) {
        when (val response = result) {
            is AuthResult.Success -> {
                val item = response.value
                Text(item.candidateName, style = MaterialTheme.typography.headlineSmall)
                Text(item.vacancyTitle)
                Text(stringResource(stageLabel(item.stage)))
                ApplicationReason(item.statusReason)
                Text(applicationDate(item.updatedAt))
                item.publicationId?.let { Text(stringResource(R.string.staff_applications_source, it.toString())) }
                AuthButton(R.string.applications_history, onClick = onHistory)
                if (onTransfer != null && item.canTransfer) AuthTextAction(R.string.application_transfer_title, onClick = onTransfer)
                onCandidate?.let { AuthTextAction(R.string.recruiting_candidate_card) { it(item.candidateId) } }
            }
            is AuthResult.Failure -> AuthFailure(response, onLocalPermission)
            null -> Unit
        }
        AuthTextAction(R.string.staff_reload, result != null) { revision++ }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}
