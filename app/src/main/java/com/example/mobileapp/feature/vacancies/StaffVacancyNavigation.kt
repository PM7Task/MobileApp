package com.example.mobileapp.feature.vacancies

import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.StaffVacancyDetails
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.auth.AuthViewModel
import java.util.UUID

internal const val STAFF_VACANCIES = "staff-vacancies"
private const val DETAILS = "staff-vacancy"
private const val CREATE = "staff-vacancy-create"
private const val EDIT = "staff-vacancy-edit"
private const val PUBLICATIONS = "staff-vacancy-publications"
private const val TRANSFER = "staff-vacancy-transfer"
internal const val ADMIN_RECRUITER_TRANSFER = "admin-vacancy-transfer"

internal fun NavGraphBuilder.staffVacancyRoutes(
    navigation: NavController,
    model: StaffVacanciesViewModel?,
    scope: StaffVacancyScope?,
    auth: AuthViewModel,
    onLocalPermission: () -> Unit,
) {
    if (model == null || scope == null) return
    val goBack = { navigation.popBackStack(); Unit }
    if (scope.role == UserRole.Admin) {
        composable("$ADMIN_RECRUITER_TRANSFER/{id}") { entry ->
            val recruiter = entry.arguments?.getString("id")?.let(::vacancyTransferId)
            if (recruiter != null) RecruiterTransferScreen(
                vacancy = null, recruiter = recruiter,
                submit = { id, version, target -> model.reassignRecruiter(scope, id, version, target) },
                onBack = goBack, onDone = goBack, onLocalPermission = onLocalPermission,
            )
        }
    }
    if (!scope.canBrowse) return
    val canCreate = scope.role == UserRole.Hr
    fun openSaved(id: UUID) {
        navigation.navigate("$DETAILS/$id") {
            popUpTo(STAFF_VACANCIES)
            launchSingleTop = true
        }
    }
    composable(STAFF_VACANCIES) {
        StaffVacancyList(
            load = { query, page -> model.list(scope, query, page) },
            onOpen = { id -> navigation.navigate("$DETAILS/$id") { launchSingleTop = true } },
            onCreate = if (canCreate) ({ navigation.navigate(CREATE) { launchSingleTop = true } }) else null,
            onBack = goBack,
            onLocalPermission = onLocalPermission,
        )
    }
    composable("$DETAILS/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) StaffVacancyDetailScreen(
            id, scope, { model.detail(scope, id) },
            { version, action, reason -> model.act(scope, id, version, action, reason) },
            { navigation.navigate("$EDIT/$id") { launchSingleTop = true } },
            { navigation.navigate("$PUBLICATIONS/$id") { launchSingleTop = true } },
            { navigation.navigate("$TRANSFER/$id") { launchSingleTop = true } },
            goBack, onLocalPermission,
        )
    }
    composable("$PUBLICATIONS/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) VacancyPublicationScreen(id, scope, model, goBack, onLocalPermission)
    }
    if (canCreate) {
        composable("$TRANSFER/{id}") { entry ->
            val id = entry.arguments?.getString("id")?.let(::vacancyTransferId)
            if (id != null) {
                val result by produceState<AuthResult<StaffVacancyDetails>?>(null, id, scope) {
                    value = model.detail(scope, id)
                }
                val detail = (result as? AuthResult.Success)?.value
                if (detail?.canReassign(scope) == true) {
                    RecruiterTransferScreen(
                        vacancy = detail.summary, recruiter = null,
                        submit = { vacancyId, version, target -> model.reassignRecruiter(scope, vacancyId, version, target) },
                        onBack = goBack,
                        onDone = {
                            navigation.navigate(STAFF_VACANCIES) {
                                popUpTo(STAFF_VACANCIES) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onLocalPermission = onLocalPermission,
                    )
                } else AuthPage(R.string.staff_transfer, result == null) {
                    StaffVacancyFailure(result as? AuthResult.Failure, onLocalPermission)
                    if (detail != null) Text(stringResource(R.string.staff_invalid_transition))
                    AuthTextAction(R.string.appearance_back, onClick = goBack)
                }
            }
        }
        composable(CREATE) {
            StaffVacancyForm(
                scope, id = null, load = { model.detail(scope, it) },
                loadDepartments = { auth.departments(scope.organizationId, it) },
                save = { _, draft -> model.create(scope, draft) },
                onSaved = ::openSaved, onBack = goBack, onLocalPermission = onLocalPermission,
            )
        }
        composable("$EDIT/{id}") { entry ->
            val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
            if (id != null) StaffVacancyForm(
                scope, id, { model.detail(scope, it) },
                loadDepartments = { auth.departments(scope.organizationId, it) },
                save = { version, draft -> model.revise(scope, id, checkNotNull(version), draft) },
                onSaved = ::openSaved, onBack = goBack, onLocalPermission = onLocalPermission,
            )
        }
    }
}
