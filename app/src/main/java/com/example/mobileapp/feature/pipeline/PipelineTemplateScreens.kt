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
    composable(CATALOG) {
        PipelineTemplateCatalog(
            { page -> model.pipelineTemplates(scope, page) },
            { id -> navigation.navigate("$DETAIL/$id") { launchSingleTop = true } },
            back, onLocalPermission,
        )
    }
    composable("$DETAIL/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) PipelineTemplateDetails(
            { version -> model.pipelineTemplate(scope, id, version) },
            if (scope.role == UserRole.Admin) ({ version -> model.archivePipelineTemplate(scope, id, version) }) else null,
            onBack = back,
            onArchived = back,
            onLocalPermission = onLocalPermission,
        )
    }
}

@Composable
private fun PipelineTemplateCatalog(
    load: suspend (Int) -> AuthResult<AccountPage<PipelineTemplateSummary>>,
    open: (UUID) -> Unit,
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
            if (version == null && archive != null) {
                AuthTextAction(R.string.templates_archive, !saving && archiveFailure == null) { confirm = true }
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
private fun PipelineStages(template: PipelineTemplate) {
    val stages = template.stages.associateBy { it.id }
    val outgoing = template.transitions.groupBy({ it.fromStageId }, { stages.getValue(it.toStageId).name })
    for (stage in template.stages) {
        HorizontalDivider()
        Text(stage.name, style = MaterialTheme.typography.titleMedium)
        Text(stringResource(stageLabel(stage.canonicalStage)))
        stage.slaHours?.let { Text(stringResource(R.string.pipeline_sla_hours, it)) }
        val roleLabel = when (stage.assigneeRole) {
            UserRole.Hr -> R.string.pipeline_assignee_hr
            UserRole.HiringManager -> R.string.pipeline_assignee_manager
            UserRole.Interviewer -> R.string.pipeline_assignee_interviewer
            else -> null
        }
        if (roleLabel != null) Text(stringResource(R.string.pipeline_assignee, stringResource(roleLabel)))
        outgoing[stage.id]?.let { Text(stringResource(R.string.pipeline_transitions_to, it.joinToString(", "))) }
    }
}
