package com.example.mobileapp.feature.vacancies

import androidx.navigation.NavController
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

internal fun NavGraphBuilder.staffVacancyRoutes(
    navigation: NavController,
    model: StaffVacanciesViewModel?,
    scope: StaffVacancyScope?,
    auth: AuthViewModel,
    onLocalPermission: () -> Unit,
) {
    if (model == null || scope == null) return
    val goBack = { navigation.popBackStack(); Unit }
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
            goBack, onLocalPermission,
        )
    }
    composable("$PUBLICATIONS/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) VacancyPublicationScreen(id, scope, model, goBack, onLocalPermission)
    }
    if (canCreate) {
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
