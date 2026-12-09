package com.example.mobileapp.feature.vacancies

import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mobileapp.domain.VacancyDetails
import java.util.UUID
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.domain.parseUuid

internal const val VACANCY_CATALOG = "public-vacancies"
private const val VACANCY_DETAIL = "public-vacancy"

internal fun NavController.openPublicVacancy(id: UUID) {
    navigate("$VACANCY_DETAIL/$id") { launchSingleTop = true }
}

internal fun NavGraphBuilder.vacancyRoutes(
    navigation: NavController,
    model: VacanciesViewModel?,
    onLocalPermission: () -> Unit,
    applicationAction: @Composable (UUID, VacancyDetails) -> Unit = { _, _ -> },
) {
    if (model == null) return
    composable(VACANCY_CATALOG) {
        val state by model.catalog.collectAsStateWithLifecycle()
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.open() }
        VacancyCatalogScreen(
            state, model::search, model::page, model::reload,
            navigation::openPublicVacancy,
            { navigation.popBackStack() }, onLocalPermission,
        )
    }
    composable("$VACANCY_DETAIL/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) VacancyDetailsScreen(id, model::vacancy, { navigation.popBackStack() }, onLocalPermission) {
            applicationAction(id, it)
        }
    }
}
