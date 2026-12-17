package com.example.mobileapp.feature.onboarding

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.canReadOnboardingTemplates
import com.example.mobileapp.domain.canReadStaffOnboarding
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.auth.AuthViewModel
import java.util.UUID

internal const val ONBOARDING_TEMPLATES = "onboarding-templates"
private const val DETAIL = "onboarding-template"
private const val CREATE = "onboarding-template-create"
private const val PICK = "onboarding-template-picker"
private const val APPLY = "onboarding-template-apply"

internal fun NavController.openOnboardingTemplatePicker(id: UUID, version: Int) =
    navigate("$PICK/$id/$version") { launchSingleTop = true }

internal fun NavGraphBuilder.onboardingTemplateRoutes(
    navigation: NavController, account: Account, auth: AuthViewModel, onLocalPermission: () -> Unit,
) {
    if (!account.context.canReadOnboardingTemplates) return
    val canWrite = account.context.role == UserRole.Admin
    val back: () -> Unit = { navigation.popBackStack() }
    composable(ONBOARDING_TEMPLATES) {
        OnboardingTemplateCatalog(
            load = { page, search, order -> auth.onboardingTemplates(account, page, search, order) },
            onOpen = { navigation.navigate("$DETAIL/$it") { launchSingleTop = true } },
            onCreate = if (canWrite) ({ navigation.navigate(CREATE) { launchSingleTop = true } }) else null,
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    composable("$DETAIL/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.toTemplateUuid()
        if (id != null) OnboardingTemplateScreen(
            load = { version -> auth.onboardingTemplate(account, id, version) },
            save = if (canWrite) ({ ref, draft -> auth.saveOnboardingTemplate(account, ref, draft) }) else null,
            archive = if (canWrite) ({ ref -> auth.archiveOnboardingTemplate(account, ref) }) else null,
            onCreated = {}, onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    if (canWrite) composable(CREATE) {
        OnboardingTemplateScreen(
            load = null, save = { ref, draft -> auth.saveOnboardingTemplate(account, ref, draft) }, archive = null,
            onCreated = {
                navigation.popBackStack()
                navigation.navigate("$DETAIL/$it") { launchSingleTop = true }
            },
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    if (account.context.role != UserRole.Hr || !account.context.canReadStaffOnboarding) return
    composable("$PICK/{onboarding}/{version}") { entry ->
        val id = entry.arguments?.getString("onboarding")?.toTemplateUuid()
        val version = entry.arguments?.getString("version")?.toIntOrNull()?.takeIf { it > 0 }
        if (id != null && version != null) OnboardingTemplateCatalog(
            load = { page, search, order -> auth.onboardingTemplates(account, page, search, order) },
            onOpen = { navigation.navigate("$APPLY/$id/$version/$it") { launchSingleTop = true } },
            onCreate = null, onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    composable("$APPLY/{onboarding}/{version}/{id}") { entry ->
        val onboarding = entry.arguments?.getString("onboarding")?.toTemplateUuid()
        val version = entry.arguments?.getString("version")?.toIntOrNull()?.takeIf { it > 0 }
        val id = entry.arguments?.getString("id")?.toTemplateUuid()
        if (onboarding != null && version != null && id != null) OnboardingTemplateScreen(
            load = { revision -> auth.onboardingTemplate(account, id, revision) },
            save = null, archive = null, onCreated = {}, onBack = back, onLocalPermission = onLocalPermission,
            apply = { ref -> auth.applyOnboardingTemplate(account, onboarding, version, ref) },
            onApplied = { navigation.popBackStack("$CHECKLIST/$onboarding", inclusive = false) },
        )
    }
}

private fun String.toTemplateUuid(): UUID? = runCatching { parseUuid(this) }.getOrNull()
