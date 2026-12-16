package com.example.mobileapp.feature.applications

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.domain.parseUuid
import java.util.UUID

internal const val MY_APPLICATIONS = "my-applications"
private const val APPLICATION = "candidate-application"
private const val APPLICATION_HISTORY = "candidate-application-timeline"

internal fun NavController.openApplication(id: UUID) {
    navigate("$APPLICATION/$id") { launchSingleTop = true }
}

internal fun NavGraphBuilder.applicationRoutes(
    navigation: NavController, userId: UUID, model: CandidateApplicationsViewModel, onLocalPermission: () -> Unit,
    onOffers: ((UUID) -> Unit)? = null,
    onCommunicationTimeline: ((UUID) -> Unit)? = null,
) {
    val back = { navigation.popBackStack(); Unit }
    composable(MY_APPLICATIONS) {
        ApplicationsList({ page, query -> model.list(userId, page, query) }, navigation::openApplication, back, onLocalPermission)
    }
    composable("$APPLICATION/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) ApplicationDetailsScreen(
            { model.detail(userId, id) }, { version -> model.withdraw(userId, id, version) },
            { navigation.navigate("$APPLICATION_HISTORY/$id") { launchSingleTop = true } }, back, onLocalPermission,
            onOffers = onOffers?.let { open -> { open(id) } },
            onCommunicationTimeline = onCommunicationTimeline?.let { open -> { open(id) } },
        )
    }
    composable("$APPLICATION_HISTORY/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) ApplicationTimelineScreen({ page -> model.timeline(userId, id, page) }, back, onLocalPermission)
    }
}
