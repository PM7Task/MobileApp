package com.example.mobileapp.feature.assessments

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.AssessmentTemplateRef
import com.example.mobileapp.feature.applications.openStaffApplication
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.canReadAssessments
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.auth.AuthViewModel
import java.util.UUID

private const val LIST = "assessments"
private const val DETAIL = "assessment-detail"
private const val PICK = "assessment-pick"
private const val ASSIGN = "assessment-assign"
private const val COMPARISON = "assessment-comparison"

internal fun NavController.openAssessments(applicationId: UUID? = null) {
    navigate(if (applicationId == null) LIST else "$LIST?applicationId=$applicationId") { launchSingleTop = true }
}

internal fun NavGraphBuilder.assessmentRoutes(
    navigation: NavController,
    account: Account,
    auth: AuthViewModel,
    loadSource: (suspend (UUID) -> AuthResult<StaffApplication>)?,
    onLocalPermission: () -> Unit,
) {
    if (!account.context.role.canReadAssessments) return
    val isHr = account.context.role == UserRole.Hr
    val canCompare = loadSource != null && (isHr || account.context.role == UserRole.HiringManager)
    val back: () -> Unit = { navigation.popBackStack() }
    val arguments = listOf(navArgument("applicationId") {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    })
    composable("$LIST?applicationId={applicationId}", arguments = arguments) { entry ->
        val raw = entry.arguments?.getString("applicationId")
        val id = raw?.asUuid()
        if (raw == null || id != null) AssessmentListScreen(
            load = { page, status -> auth.assessments(account, page, id, status) },
            onOpen = { navigation.navigate("$DETAIL/$it") { launchSingleTop = true } },
            onAssign = if (isHr && id != null && loadSource != null) ({
                navigation.navigate("$PICK/$id") { launchSingleTop = true }
            }) else null,
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    composable("$DETAIL/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.asUuid()
        if (id != null) AssessmentDetailScreen(
            load = { auth.assessment(account, id) },
            cancel = if (isHr) ({ summary, reason -> auth.cancelAssessment(account, summary, reason) }) else null,
            submit = if (account.context.role == UserRole.Candidate) ({ detail, answers -> auth.submitAssessment(account, detail, answers) }) else null,
            review = if (isHr || account.context.role == UserRole.HiringManager) ({ detail, draft -> auth.reviewAssessment(account, detail, draft) }) else null,
            onCompare = if (canCompare) ({ applicationId, template ->
                navigation.navigate("$COMPARISON/$applicationId/${template.id}/${template.version}") { launchSingleTop = true }
            }) else null,
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    if (canCompare) composable("$COMPARISON/{applicationId}/{templateId}/{version}") { entry ->
        val application = entry.arguments?.getString("applicationId")?.asUuid()
        val template = entry.arguments?.getString("templateId")?.asUuid()
        val version = entry.arguments?.getString("version")?.toIntOrNull()?.takeIf { it > 0 }
        if (application != null && template != null && version != null) CandidateComparisonScreen(
            load = { page, query ->
                when (val source = loadSource(application)) {
                    is AuthResult.Success -> auth.candidateComparison(account, source.value.vacancyId, AssessmentTemplateRef(template, version), page, query)
                    is AuthResult.Failure -> source
                }
            },
            onOpenApplication = navigation::openStaffApplication,
            onOpenAssessment = { navigation.navigate("$DETAIL/$it") { launchSingleTop = true } },
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    if (isHr && loadSource != null) {
        composable("$PICK/{applicationId}") { entry ->
            val application = entry.arguments?.getString("applicationId")?.asUuid()
            if (application != null) AssessmentTemplateCatalog(
                load = { page, query -> auth.assessmentTemplates(account, page, query) },
                onOpen = { navigation.navigate("$ASSIGN/$application/$it") { launchSingleTop = true } },
                onCreate = null, onBack = back, onLocalPermission = onLocalPermission,
            )
        }
        composable("$ASSIGN/{applicationId}/{templateId}") { entry ->
            val application = entry.arguments?.getString("applicationId")?.asUuid()
            val template = entry.arguments?.getString("templateId")?.asUuid()
            if (application != null && template != null) AssignAssessmentScreen(
                loadSource = { loadSource(application) },
                loadTemplate = { version -> auth.assessmentTemplate(account, template, version) },
                assign = { auth.assignAssessment(account, it) },
                onAssigned = {
                    navigation.popBackStack()
                    navigation.popBackStack()
                    navigation.navigate("$DETAIL/$it") { launchSingleTop = true }
                },
                onBack = back, onLocalPermission = onLocalPermission,
            )
        }
    }
}

private fun String.asUuid(): UUID? = runCatching { parseUuid(this) }.getOrNull()
