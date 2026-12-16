package com.example.mobileapp.feature.onboarding

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.R
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.canReadCandidateOnboarding
import com.example.mobileapp.domain.canReadStaffOnboarding
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.applications.openApplication
import com.example.mobileapp.feature.applications.openStaffApplication
import com.example.mobileapp.feature.auth.AuthViewModel
import java.util.UUID

private const val LIST = "onboarding-list"
private const val STAFF_DETAIL = "staff-onboarding"

internal fun NavController.openOnboarding() = navigate(LIST) { launchSingleTop = true }

internal fun NavController.openStaffOnboarding(id: UUID) = navigate("$STAFF_DETAIL/$id") { launchSingleTop = true }

internal fun NavGraphBuilder.onboardingRoutes(
    navigation: NavController, account: Account, auth: AuthViewModel,
    canOpenCandidateApplication: Boolean, canOpenStaffApplication: Boolean, onLocalPermission: () -> Unit,
) {
    val back: () -> Unit = { navigation.popBackStack() }
    if (account.context.canReadCandidateOnboarding) {
        composable(LIST) {
            OnboardingListScreen(
                load = { page, query -> auth.candidateOnboardings(account, page, query) },
                onBack = back, onLocalPermission = onLocalPermission,
            ) { item ->
                val open = if (canOpenCandidateApplication) ({ navigation.openApplication(item.applicationId) }) else null
                OnboardingCard(item, R.string.offer_open_application, open)
            }
        }
    }
    if (account.context.canReadStaffOnboarding) {
        composable(LIST) {
            OnboardingListScreen(
                load = { page, query -> auth.staffOnboardings(account, page, query) },
                onBack = back, onLocalPermission = onLocalPermission,
            ) { item ->
                OnboardingCard(item.summary, R.string.onboarding_detail) { navigation.openStaffOnboarding(item.summary.id) }
            }
        }
        composable("$STAFF_DETAIL/{id}") { entry ->
            val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
            if (id != null) StaffOnboardingDetailScreen(
                load = { auth.staffOnboarding(account, id) },
                onBack = back, onLocalPermission = onLocalPermission,
                onApplication = if (canOpenStaffApplication) navigation::openStaffApplication else null,
            )
        }
    }
}
