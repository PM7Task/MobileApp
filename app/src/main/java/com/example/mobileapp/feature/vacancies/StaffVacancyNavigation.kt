package com.example.mobileapp.feature.vacancies

import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.VacancyTemplate
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.domain.StaffVacancyDetails
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.auth.AuthViewModel
import com.example.mobileapp.feature.applications.openStaffApplications
import com.example.mobileapp.feature.applications.CandidateImportScreen
import com.example.mobileapp.feature.applications.openStaffApplication
import com.example.mobileapp.feature.applications.RecruitingCandidateScreen
import com.example.mobileapp.feature.applications.StaffApplicationsViewModel
import com.example.mobileapp.feature.candidates.openRecruitingDirectory
import com.example.mobileapp.feature.pipeline.VacancyPipelineScreen
import com.example.mobileapp.domain.VacancyStatus
import java.util.UUID

internal const val STAFF_VACANCIES = "staff-vacancies"
internal const val VACANCY_TEMPLATES = "vacancy-templates"
private const val TEMPLATE = "vacancy-template"
private const val TEMPLATE_CREATE = "vacancy-template-create"
private const val TEMPLATE_EDIT = "vacancy-template-edit"
private const val TEMPLATE_USE = "vacancy-template-use"
private const val DETAILS = "staff-vacancy"
private const val CREATE = "staff-vacancy-create"
private const val EDIT = "staff-vacancy-edit"
private const val PUBLICATIONS = "staff-vacancy-publications"
private const val PIPELINE = "staff-vacancy-pipeline"
private const val TRANSFER = "staff-vacancy-transfer"
private const val INTAKE = "staff-candidate-intake"
private const val IMPORT = "staff-candidate-import"
internal const val ADMIN_RECRUITER_TRANSFER = "admin-vacancy-transfer"

internal fun NavController.openStaffVacancy(id: UUID) {
    navigate("$DETAILS/$id") { launchSingleTop = true }
}

internal fun NavGraphBuilder.staffVacancyRoutes(
    navigation: NavController,
    model: StaffVacanciesViewModel?,
    scope: StaffVacancyScope?,
    auth: AuthViewModel,
    onLocalPermission: () -> Unit,
    applications: StaffApplicationsViewModel? = null,
    showCandidates: Boolean = false,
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
    fun openSaved(id: UUID) {
        navigation.navigate("$DETAILS/$id") {
            popUpTo(STAFF_VACANCIES)
            launchSingleTop = true
        }
    }
    if (scope.canReadTemplates) {
        vacancyTemplateRoutes(navigation, model, scope, auth, ::openSaved, goBack, onLocalPermission)
    }
    if (!scope.canBrowse) return
    val canCreate = scope.role == UserRole.Hr
    composable(STAFF_VACANCIES) {
        StaffVacancyList(
            load = { query, page -> model.list(scope, query, page) },
            onOpen = navigation::openStaffVacancy,
            onCreate = if (canCreate) ({ navigation.navigate(CREATE) { launchSingleTop = true } }) else null,
            onTemplates = if (canCreate) ({ navigation.navigate(VACANCY_TEMPLATES) { launchSingleTop = true } }) else null,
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
            onPipeline = { navigation.navigate("$PIPELINE/$id") { launchSingleTop = true } },
            onApplications = if (applications != null) ({ navigation.openStaffApplications(id) }) else null,
            onCandidates = if (showCandidates && canCreate) ({ navigation.openRecruitingDirectory(id) }) else null,
            onIntake = if (canCreate && applications != null) ({ navigation.navigate("$INTAKE/$id") { launchSingleTop = true } }) else null,
            onImport = if (canCreate && applications != null) ({ navigation.navigate("$IMPORT/$id") { launchSingleTop = true } }) else null,
            onBack = goBack, onLocalPermission = onLocalPermission,
        )
    }
    composable("$PIPELINE/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::vacancyFormId)
        if (id != null) VacancyPipelineScreen(
            load = { model.vacancyPipeline(scope, id) },
            listTemplates = if (canCreate) ({ page -> model.pipelineTemplates(scope, page) }) else null,
            loadTemplate = { template, version -> model.pipelineTemplate(scope, template, version) },
            assign = { binding, template -> model.assignVacancyPipeline(scope, binding, template) },
            onBack = goBack,
            onLocalPermission = onLocalPermission,
        )
    }
    composable("$PUBLICATIONS/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) VacancyPublicationScreen(id, scope, model, goBack, onLocalPermission)
    }
    if (canCreate) {
        if (applications != null) composable("$IMPORT/{id}") { entry ->
            val id = entry.arguments?.getString("id")?.let(::vacancyFormId)
            if (id != null) PublishedVacancyForIntake(id, scope, model, R.string.candidate_import_title, goBack, onLocalPermission) { vacancy ->
                CandidateImportScreen(
                    vacancy.summary.vacancy.title,
                    { entries -> applications.importCandidates(scope, id, entries) },
                    onApplications = {
                        navigation.popBackStack()
                        navigation.openStaffApplications(id)
                    },
                    onBack = goBack, onLocalPermission = onLocalPermission,
                )
            }
        }
        if (applications != null) composable("$INTAKE/{id}") { entry ->
            val id = entry.arguments?.getString("id")?.let(::vacancyFormId)
            if (id != null) PublishedVacancyForIntake(id, scope, model, R.string.intake_title, goBack, onLocalPermission) { vacancy ->
                RecruitingCandidateScreen(
                    vacancy.summary.vacancy.title,
                    { page -> model.publications(scope, id, page) },
                    { name, email -> applications.registerCandidate(scope, id, name, email) },
                    { candidate, placement -> applications.createApplication(scope, candidate, placement) },
                    onApplied = { application ->
                        navigation.popBackStack()
                        navigation.openStaffApplication(application)
                    },
                    onApplications = {
                        navigation.popBackStack()
                        navigation.openStaffApplications(id)
                    },
                    onBack = goBack, onLocalPermission = onLocalPermission,
                )
            }
        }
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


@androidx.compose.runtime.Composable
private fun PublishedVacancyForIntake(
    id: UUID,
    scope: StaffVacancyScope,
    model: StaffVacanciesViewModel,
    @androidx.annotation.StringRes title: Int,
    goBack: () -> Unit,
    onLocalPermission: () -> Unit,
    content: @androidx.compose.runtime.Composable (StaffVacancyDetails) -> Unit,
) {
    val result by produceState<AuthResult<StaffVacancyDetails>?>(null, id, scope) { value = model.detail(scope, id) }
    val vacancy = (result as? AuthResult.Success)?.value
    if (vacancy?.summary?.status == VacancyStatus.Published) content(vacancy)
    else AuthPage(title, result == null) {
        StaffVacancyFailure(result as? AuthResult.Failure, onLocalPermission)
        if (vacancy != null) Text(stringResource(R.string.intake_vacancy_unavailable))
        AuthTextAction(R.string.appearance_back, onClick = goBack)
    }
}

private fun NavGraphBuilder.vacancyTemplateRoutes(
    navigation: NavController,
    model: StaffVacanciesViewModel,
    scope: StaffVacancyScope,
    auth: AuthViewModel,
    openVacancy: (UUID) -> Unit,
    goBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val admin = scope.role == UserRole.Admin
    fun openDetail(id: UUID) {
        navigation.navigate("$TEMPLATE/$id") {
            popUpTo(VACANCY_TEMPLATES)
            launchSingleTop = true
        }
    }
    composable(VACANCY_TEMPLATES) {
        VacancyTemplateCatalog(
            { page, search, sort -> model.templates(scope, page, search, sort) }, ::openDetail,
            if (admin) ({ navigation.navigate(TEMPLATE_CREATE) { launchSingleTop = true } }) else null,
            goBack, onLocalPermission,
        )
    }
    composable("$TEMPLATE/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::vacancyFormId)
        if (id != null) VacancyTemplateDetail(
            load = { model.template(scope, id, it) },
            archive = if (admin) ({ model.archiveTemplate(scope, it) }) else null,
            onEdit = if (admin) ({ navigation.navigate("$TEMPLATE_EDIT/$id") { launchSingleTop = true } }) else null,
            onUse = if (!admin) ({ ref -> navigation.navigate("$TEMPLATE_USE/$id/${ref.version}") { launchSingleTop = true } }) else null,
            onArchived = {
                navigation.navigate(VACANCY_TEMPLATES) {
                    popUpTo(VACANCY_TEMPLATES) { inclusive = true }
                    launchSingleTop = true
                }
            },
            onBack = goBack, onLocalPermission = onLocalPermission,
        )
    }
    if (admin) {
        composable(TEMPLATE_CREATE) {
            VacancyTemplateEditor(null, { model.saveTemplate(scope, null, it) }, ::openDetail, goBack, onLocalPermission)
        }
        composable("$TEMPLATE_EDIT/{id}") { entry ->
            val id = entry.arguments?.getString("id")?.let(::vacancyFormId)
            if (id != null) {
                val result by produceState<AuthResult<VacancyTemplate>?>(null, scope, id) { value = model.template(scope, id, null) }
                val template = (result as? AuthResult.Success)?.value
                if (template != null) VacancyTemplateEditor(
                    template, { model.saveTemplate(scope, template.ref, it) }, ::openDetail, goBack, onLocalPermission,
                ) else TemplateRouteStatus(result, goBack, onLocalPermission)
            }
        }
    } else {
        composable("$TEMPLATE_USE/{id}/{version}") { entry ->
            val id = entry.arguments?.getString("id")?.let(::vacancyFormId)
            val version = entry.arguments?.getString("version")?.toIntOrNull()?.takeIf { it > 0 }
            if (id != null && version != null) {
                val result by produceState<AuthResult<VacancyTemplate>?>(null, scope, id, version) {
                    value = model.template(scope, id, version)
                }
                val template = (result as? AuthResult.Success)?.value
                if (template != null) VacancyFromTemplateForm(
                    template, scope.departmentId, { auth.departments(scope.organizationId, it) },
                    { manager, department -> model.createFromTemplate(scope, template.ref, manager, department) },
                    openVacancy, goBack, onLocalPermission,
                ) else TemplateRouteStatus(result, goBack, onLocalPermission)
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun TemplateRouteStatus(result: AuthResult<VacancyTemplate>?, goBack: () -> Unit, onLocalPermission: () -> Unit) {
    AuthPage(R.string.templates_detail, result == null) {
        AuthFailure(result as? AuthResult.Failure, onLocalPermission)
        AuthTextAction(R.string.appearance_back, onClick = goBack)
    }
}
