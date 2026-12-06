package com.example.mobileapp.feature.pipeline

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.PipelineTemplate
import com.example.mobileapp.domain.PipelineTemplateSummary
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.applications.stageLabel
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.vacancies.ListingCard
import com.example.mobileapp.feature.vacancies.StaffVacanciesViewModel
import java.util.UUID
import kotlinx.coroutines.launch

private const val CATALOG = "pipeline-templates"
private const val DETAIL = "pipeline-template"
private const val CREATE = "pipeline-template-create"
private const val EDIT = "pipeline-template-edit"

internal fun NavController.openPipelineTemplates() {
    navigate(CATALOG) { launchSingleTop = true }
}

internal fun NavGraphBuilder.pipelineTemplateRoutes(
    navigation: NavController,
    scope: StaffVacancyScope,
    model: StaffVacanciesViewModel,
    onLocalPermission: () -> Unit,
) {
    if (!scope.canReadTemplates) return
    val back = { navigation.popBackStack(); Unit }
    val admin = scope.role == UserRole.Admin
    fun openDetails(id: UUID) {
        navigation.navigate("$DETAIL/$id") { launchSingleTop = true }
    }
    fun reloadDetails(id: UUID) {
        navigation.popBackStack("$DETAIL/$id", inclusive = true)
        openDetails(id)
    }
    composable(CATALOG) {
        PipelineTemplateCatalog(
            { page -> model.pipelineTemplates(scope, page) },
            ::openDetails,
            if (admin) ({ navigation.navigate(CREATE) { launchSingleTop = true } }) else null,
            back, onLocalPermission,
        )
    }
    composable("$DETAIL/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) PipelineTemplateDetails(
            { version -> model.pipelineTemplate(scope, id, version) },
            if (admin) ({ version -> model.archivePipelineTemplate(scope, id, version) }) else null,
            onEdit = if (admin) ({ navigation.navigate("$EDIT/$id") { launchSingleTop = true } }) else null,
            onBack = back,
            onArchived = back,
            onLocalPermission = onLocalPermission,
        )
    }
    if (admin) {
        composable(CREATE) {
            PipelineTemplateEditor(null, { model.savePipelineTemplate(scope, null, it) }, { id ->
                back()
                openDetails(id)
            }, null, back, onLocalPermission)
        }
        composable("$EDIT/{id}") { entry ->
            val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
            if (id != null) {
                var revision by remember { mutableIntStateOf(0) }
                val result by produceState<AuthResult<PipelineTemplate>?>(null, id, revision) {
                    value = null
                    value = model.pipelineTemplate(scope, id, null)
                }
                when (val loaded = result) {
                    is AuthResult.Success -> PipelineTemplateEditor(
                        loaded.value, { model.savePipelineTemplate(scope, loaded.value, it) },
                        ::reloadDetails, { reloadDetails(id) }, back, onLocalPermission,
                    )
                    else -> AuthPage(R.string.pipeline_edit_title, loaded == null) {
                        AuthFailure(loaded as? AuthResult.Failure, onLocalPermission)
                        AuthTextAction(R.string.staff_reload, loaded != null) { revision++ }
                        AuthTextAction(R.string.appearance_back, onClick = back)
                    }
                }
            }
        }
    }
}

@Composable
private fun PipelineTemplateCatalog(
    load: suspend (Int) -> AuthResult<AccountPage<PipelineTemplateSummary>>,
    open: (UUID) -> Unit,
    onCreate: (() -> Unit)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(1) }
    var revision by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { revision++ }
    val records by produceState<AuthResult<AccountPage<PipelineTemplateSummary>>?>(null, page, revision) {
        value = null
        value = load(page)
    }
    AuthPage(R.string.pipeline_templates_title, records == null) {
        onCreate?.let { AuthTextAction(R.string.pipeline_edit_create, onClick = it) }
        when (val result = records) {
            is AuthResult.Success -> {
                if (result.value.items.isEmpty()) Text(stringResource(R.string.templates_empty))
                result.value.items.forEach { item ->
                    ListingCard(item.name, stringResource(R.string.templates_version, item.version), { open(item.id) }) {
                        Text(applicationDate(item.updatedAt))
                    }
                }
                DirectoryPagination(result.value) { page = it }
            }
            is AuthResult.Failure -> AuthFailure(result, onLocalPermission)
            null -> Unit
        }
        AuthTextAction(R.string.staff_reload, records != null) { revision++ }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

@Composable
internal fun PipelineTemplateDetails(
    load: suspend (Int?) -> AuthResult<PipelineTemplate>,
    archive: (suspend (Int) -> AuthResult<Unit>)?,
    onBack: () -> Unit,
    onArchived: () -> Unit,
    onLocalPermission: () -> Unit,
    onEdit: (() -> Unit)? = null,
) {
    var version by rememberSaveable { mutableStateOf<Int?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var archiveFailure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val coroutine = rememberCoroutineScope()
    val result by produceState<AuthResult<PipelineTemplate>?>(null, version, revision) {
        value = null
        value = load(version)
    }
    val item = (result as? AuthResult.Success)?.value

    BackHandler(saving) {}
    AuthPage(R.string.pipeline_template_detail, saving || result == null) {
        AuthFailure(archiveFailure ?: result as? AuthResult.Failure, onLocalPermission)
        if (item != null) {
            Text(item.name, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.templates_version, item.version))
            Text(applicationDate(item.createdAt))
            if (item.version > 1) AuthTextAction(R.string.templates_previous, !saving) { version = item.version - 1 }
            if (version == null) {
                onEdit?.let { AuthTextAction(R.string.pipeline_edit_title, !saving && archiveFailure == null, it) }
                if (archive != null) AuthTextAction(R.string.templates_archive, !saving && archiveFailure == null) { confirm = true }
            }
        }
        AuthTextAction(R.string.templates_latest, !saving && result != null) {
            archiveFailure = null
            version = null
            revision++
        }
        if (item != null) PipelineStages(item)
        AuthTextAction(R.string.appearance_back, !saving, onBack)
    }

    if (confirm && archive != null && item != null) {
        AlertDialog(
            onDismissRequest = { if (!saving) confirm = false },
            title = { Text(stringResource(R.string.templates_archive)) },
            text = { Text(stringResource(R.string.pipeline_archive_confirm, item.name)) },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !saving) { confirm = false } },
            confirmButton = {
                AuthTextAction(R.string.staff_confirm, !saving) {
                    if (saving) return@AuthTextAction
                    saving = true
                    coroutine.launch {
                        try {
                            when (val outcome = archive(item.version)) {
                                is AuthResult.Success -> onArchived()
                                is AuthResult.Failure -> archiveFailure = outcome
                            }
                        } finally {
                            confirm = false
                            saving = false
                        }
                    }
                }
            },
        )
    }
}

@Composable
internal fun PipelineStages(template: PipelineTemplate) {
    val stages = template.stages.associateBy { it.id }
    val outgoing = template.transitions.groupBy({ it.fromStageId }, { stages.getValue(it.toStageId).name })
    for (stage in template.stages) {
        HorizontalDivider()
        Text(stage.name, style = MaterialTheme.typography.titleMedium)
        Text(stringResource(stageLabel(stage.canonicalStage)))
        stage.slaHours?.let { Text(stringResource(R.string.pipeline_sla_hours, it)) }
        stage.assigneeRole?.let { Text(stringResource(R.string.pipeline_assignee, stringResource(pipelineRoleLabel(it)))) }
        outgoing[stage.id]?.let { Text(stringResource(R.string.pipeline_transitions_to, it.joinToString(", "))) }
    }
}
