package com.example.mobileapp.feature.onboarding

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.R
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.canEditChecklist
import com.example.mobileapp.domain.canReadOnboardingDocuments
import com.example.mobileapp.feature.documents.ResumeDocumentsScreen
import com.example.mobileapp.feature.documents.ResumeDocumentScreen
import com.example.mobileapp.domain.VacancyParticipant
import com.example.mobileapp.domain.canReadCandidateOnboarding
import com.example.mobileapp.domain.canReadStaffOnboarding
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.applications.openApplication
import com.example.mobileapp.feature.applications.openStaffApplication
import com.example.mobileapp.feature.auth.AuthViewModel
import java.util.UUID

private const val LIST = "onboarding-list"
internal const val CHECKLIST = "onboarding-checklist"
private const val DOCUMENTS = "onboarding-documents"
private const val DOCUMENT = "onboarding-document"
private const val STAFF_DETAIL = "staff-onboarding"

internal fun NavController.openOnboarding() = navigate(LIST) { launchSingleTop = true }

internal fun NavController.openStaffOnboarding(id: UUID) = navigate("$STAFF_DETAIL/$id") { launchSingleTop = true }

internal fun NavGraphBuilder.onboardingRoutes(
    navigation: NavController, account: Account, auth: AuthViewModel,
    canOpenCandidateApplication: Boolean, canOpenStaffApplication: Boolean, onLocalPermission: () -> Unit,
    loadParticipants: (suspend (UUID) -> AuthResult<List<VacancyParticipant>>)? = null,
) {
    val back: () -> Unit = { navigation.popBackStack() }
    val candidate = account.context.canReadCandidateOnboarding
    fun openDocuments(id: UUID, upload: Boolean) =
        navigation.navigate("$DOCUMENTS/$id/$upload") { launchSingleTop = true }
    if (account.context.canReadOnboardingDocuments) {
        composable("$DOCUMENTS/{id}/{upload}") { entry ->
            val id = entry.arguments?.getString("id")?.asOnboardingUuid()
            if (id != null) ResumeDocumentsScreen(
                load = { page -> auth.onboardingDocuments(account, id, page) },
                upload = if (candidate && entry.arguments?.getString("upload") == "true") {
                    { file, progress -> auth.uploadResume(account, file, progress, id) }
                } else null,
                onDocument = { document -> navigation.navigate("$DOCUMENT/$id/$document") { launchSingleTop = true } },
                onBack = back, onLocalPermission = onLocalPermission, onboarding = true,
            )
        }
        composable("$DOCUMENT/{id}/{document}") { entry ->
            val id = entry.arguments?.getString("id")?.asOnboardingUuid()
            val document = entry.arguments?.getString("document")?.asOnboardingUuid()
            if (id != null && document != null) ResumeDocumentScreen(
                load = { auth.resumeDocument(account, document, id) },
                onBack = back, onLocalPermission = onLocalPermission,
                download = { auth.downloadResume(account, it) },
                remove = if (candidate) ({ auth.deleteResume(account, it.id) }) else null,
                onboarding = true,
            )
        }
    }
    if (candidate) {
        composable(LIST) {
            OnboardingListScreen(
                load = { page, query -> auth.candidateOnboardings(account, page, query) },
                onBack = back, onLocalPermission = onLocalPermission,
            ) { item ->
                val open = if (canOpenCandidateApplication) ({ navigation.openApplication(item.applicationId) }) else null
                OnboardingCard(item, R.string.offer_open_application, open, showContacts = true,
                    onDocuments = { openDocuments(item.id, item.status.canEditChecklist) })
            }
        }
    }
    if (account.context.canReadStaffOnboarding) {
        composable(LIST) {
            OnboardingListScreen(
                load = { page, query -> auth.staffOnboardings(account, page, query) },
                onBack = back, onLocalPermission = onLocalPermission,
            ) { item ->
                OnboardingCard(item.summary, R.string.onboarding_detail, onOpen = { navigation.openStaffOnboarding(item.summary.id) })
            }
        }
        composable("$STAFF_DETAIL/{id}") { entry ->
            val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
            if (id != null) StaffOnboardingDetailScreen(
                load = { auth.staffOnboarding(account, id) },
                onBack = back, onLocalPermission = onLocalPermission,
                onApplication = if (canOpenStaffApplication) navigation::openStaffApplication else null,
                onDocuments = if (account.context.role == UserRole.Hr) ({ item -> openDocuments(item.summary.id, false) }) else null,
                onChecklist = { navigation.navigate("$CHECKLIST/$id") { launchSingleTop = true } },
                update = if (account.context.role == UserRole.Hr) ({ source, changes ->
                    auth.updateOnboarding(account, source, changes)
                }) else null,
                confirmStart = if (account.context.role == UserRole.Hr) ({ source ->
                    auth.confirmOnboardingStart(account, source)
                }) else null,
                recordNoShow = if (account.context.role == UserRole.Hr) ({ source, reason ->
                    auth.recordOnboardingNoShow(account, source, reason)
                }) else null,
            )
        }
        composable("$CHECKLIST/{id}") { entry ->
            val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
            if (id != null) OnboardingChecklistScreen(
                context = account.context,
                loadOnboarding = { auth.staffOnboarding(account, id) },
                loadTasks = { page, query -> auth.onboardingTasks(account, id, page, query) },
                loadParticipants = loadParticipants,
                createTask = { auth.createOnboardingTask(account, id, it) },
                setCompletion = { task, completed -> auth.setOnboardingTaskCompletion(account, id, task, completed) },
                onBack = back, onLocalPermission = onLocalPermission,
                onChooseTemplate = if (account.context.role == UserRole.Hr) ({ version ->
                    navigation.openOnboardingTemplatePicker(id, version)
                }) else null,
            )
        }
    }
}

private fun String.asOnboardingUuid(): UUID? = runCatching { parseUuid(this) }.getOrNull()
