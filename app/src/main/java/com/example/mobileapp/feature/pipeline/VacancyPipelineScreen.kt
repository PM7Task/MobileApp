package com.example.mobileapp.feature.pipeline

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.PipelineTemplate
import com.example.mobileapp.domain.PipelineTemplateSummary
import com.example.mobileapp.domain.VacancyPipeline
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.vacancies.ListingCard
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun VacancyPipelineScreen(
    load: suspend () -> AuthResult<VacancyPipeline>,
    listTemplates: (suspend (Int) -> AuthResult<AccountPage<PipelineTemplateSummary>>)?,
    loadTemplate: suspend (UUID, Int) -> AuthResult<PipelineTemplate>,
    assign: suspend (VacancyPipeline, PipelineTemplate) -> AuthResult<VacancyPipeline>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var reload by remember { mutableIntStateOf(0) }
    val loaded by produceState<AuthResult<VacancyPipeline>?>(null, reload) {
        value = null
        value = load()
    }
    var saved by remember(reload) { mutableStateOf<VacancyPipeline?>(null) }
    var choosing by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf<PipelineTemplate?>(null) }
    var working by remember { mutableStateOf(false) }
    var failure by remember(reload) { mutableStateOf<AuthResult.Failure?>(null) }
    val current = saved ?: (loaded as? AuthResult.Success)?.value
    val requiresReload = failure?.issue in setOf(
        AuthIssue.Conflict, AuthIssue.NotFound, AuthIssue.Forbidden,
        AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected,
    )
    val coroutine = rememberCoroutineScope()

    BackHandler(working || choosing) {
        if (!working) choosing = false
    }
    val binding = current
    if (choosing && listTemplates != null && binding != null) {
        VacancyPipelinePicker(binding.template, listTemplates, loadTemplate, { target = it }, { choosing = false }, onLocalPermission)
    } else {
        AuthPage(R.string.vacancy_pipeline_title, loaded == null) {
            AuthFailure(failure ?: loaded as? AuthResult.Failure, onLocalPermission)
            if (saved != null) Text(stringResource(R.string.vacancy_pipeline_saved))
            if (binding != null) {
                val template = binding.template
                if (template == null) {
                    Text(stringResource(R.string.vacancy_pipeline_default))
                } else {
                    Text(template.name, style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.templates_version, template.version))
                    binding.updatedAt?.let { Text(applicationDate(it)) }
                }
                if (listTemplates != null) {
                    AuthButton(R.string.vacancy_pipeline_choose, !requiresReload) {
                        failure = null
                        choosing = true
                    }
                }
                if (template != null) PipelineStages(template)
            }
            AuthTextAction(R.string.staff_reload, loaded != null) { reload++ }
            AuthTextAction(R.string.appearance_back, onClick = onBack)
        }
    }

    val selection = target
    if (selection != null && binding != null) {
        AlertDialog(
            onDismissRequest = { if (!working) target = null },
            title = { Text(stringResource(R.string.vacancy_pipeline_assign)) },
            text = { Text(stringResource(R.string.vacancy_pipeline_confirm, selection.name, selection.version)) },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !working) { target = null } },
            confirmButton = {
                AuthTextAction(R.string.staff_confirm, !working) {
                    if (working) return@AuthTextAction
                    working = true
                    coroutine.launch {
                        try {
                            when (val result = assign(binding, selection)) {
                                is AuthResult.Success -> saved = result.value
                                is AuthResult.Failure -> failure = result
                            }
                        } finally {
                            target = null
                            choosing = false
                            working = false
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun VacancyPipelinePicker(
    current: PipelineTemplate?,
    list: suspend (Int) -> AuthResult<AccountPage<PipelineTemplateSummary>>,
    load: suspend (UUID, Int) -> AuthResult<PipelineTemplate>,
    onSelect: (PipelineTemplate) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var selected by remember { mutableStateOf<PipelineTemplateSummary?>(null) }
    var version by remember { mutableIntStateOf(1) }
    var page by remember { mutableIntStateOf(1) }
    var reload by remember { mutableIntStateOf(0) }
    val summary = selected
    if (summary == null) {
        val records by produceState<AuthResult<AccountPage<PipelineTemplateSummary>>?>(null, page, reload) {
            value = null
            value = list(page)
        }
        AuthPage(R.string.vacancy_pipeline_choose, records == null) {
            when (val result = records) {
                is AuthResult.Success -> {
                    if (result.value.items.isEmpty()) Text(stringResource(R.string.templates_empty))
                    result.value.items.forEach { item ->
                        ListingCard(item.name, stringResource(R.string.templates_version, item.version), {
                            selected = item
                            version = item.version
                        }) {}
                    }
                    DirectoryPagination(result.value) { page = it }
                }
                is AuthResult.Failure -> AuthFailure(result, onLocalPermission)
                null -> Unit
            }
            AuthTextAction(R.string.staff_reload, records != null) { reload++ }
            AuthTextAction(R.string.appearance_back, onClick = onBack)
        }
        return
    }

    BackHandler { selected = null }
    val template by produceState<AuthResult<PipelineTemplate>?>(null, summary.id, version) {
        value = null
        value = load(summary.id, version)
    }
    val details = (template as? AuthResult.Success)?.value
    AuthPage(R.string.pipeline_template_detail, template == null) {
        AuthFailure(template as? AuthResult.Failure, onLocalPermission)
        if (details != null && details.version == version) {
            Text(details.name, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.templates_version, details.version))
            if (version > 1) AuthTextAction(R.string.templates_previous) { version-- }
            if (version < summary.version) AuthTextAction(R.string.templates_latest) { version = summary.version }
            val alreadyAssigned = current?.id == details.id && current.version == details.version
            AuthButton(R.string.vacancy_pipeline_assign, !alreadyAssigned) { onSelect(details) }
            PipelineStages(details)
        }
        AuthTextAction(R.string.appearance_back) { selected = null }
    }
}
