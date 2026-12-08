package com.example.mobileapp.feature.assessments

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AssessmentCriterion
import com.example.mobileapp.domain.AssessmentOption
import com.example.mobileapp.domain.AssessmentQuestion
import com.example.mobileapp.domain.AssessmentQuestionType
import com.example.mobileapp.domain.AssessmentTemplate
import com.example.mobileapp.domain.AssessmentTemplateDraft
import com.example.mobileapp.domain.AssessmentTemplateOrder
import com.example.mobileapp.domain.AssessmentTemplateQuery
import com.example.mobileapp.domain.AssessmentTemplateRef
import com.example.mobileapp.domain.AssessmentTemplateSummary
import com.example.mobileapp.domain.AssessmentType
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.UUID

@Composable
internal fun AssessmentTemplateCatalog(
    load: suspend (Int, AssessmentTemplateQuery) -> AuthResult<AccountPage<AssessmentTemplateSummary>>,
    onOpen: (UUID) -> Unit,
    onCreate: (() -> Unit)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var appliedSearch by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf<AssessmentType?>(null) }
    var order by rememberSaveable { mutableStateOf(AssessmentTemplateOrder.Recent) }
    var page by rememberSaveable { mutableIntStateOf(1) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val result by produceState<AuthResult<AccountPage<AssessmentTemplateSummary>>?>(null, page, appliedSearch, type, order, refresh) {
        value = null
        value = load(page, AssessmentTemplateQuery(appliedSearch, order, type))
    }

    AuthPage(R.string.assessment_templates_title, result == null) {
        onCreate?.let { AuthButton(R.string.templates_create, onClick = it) }
        AuthTextField(search, { search = it.take(128) }, R.string.templates_search, false, null)
        StaffPicker(R.string.assessment_template_type, type, listOf(null) + AssessmentType.entries, ::assessmentTypeLabel) {
            type = it
            page = 1
        }
        StaffPicker(R.string.vacancies_order, order, AssessmentTemplateOrder.entries, ::assessmentOrderLabel) {
            order = it
            page = 1
        }
        AuthButton(R.string.vacancies_find, '\u0000' !in search) {
            appliedSearch = search.trim()
            page = 1
            refresh++
        }
        when (val loaded = result) {
            is AuthResult.Success -> {
                if (loaded.value.items.isEmpty()) Text(stringResource(R.string.templates_empty))
                for (item in loaded.value.items) {
                    HorizontalDivider()
                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(assessmentTypeLabel(item.type)))
                    Text(stringResource(R.string.templates_version, item.ref.version))
                    AuthTextAction(R.string.templates_open) { onOpen(item.ref.id) }
                }
                DirectoryPagination(loaded.value) { page = it }
            }
            is AuthResult.Failure -> {
                AuthFailure(loaded, onLocalPermission)
                AuthTextAction(R.string.auth_retry) { refresh++ }
            }
            null -> Unit
        }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

@Composable
internal fun AssessmentTemplateScreen(
    load: (suspend (Int?) -> AuthResult<AssessmentTemplate>)?,
    save: (suspend (AssessmentTemplateRef?, AssessmentTemplateDraft) -> AuthResult<AssessmentTemplate>)?,
    archive: (suspend (AssessmentTemplateRef) -> AuthResult<Unit>)?,
    onCreated: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[AssessmentTemplateViewModel::class.java] }
    LaunchedEffect(model) { model.initialize(load) }
    LaunchedEffect(model.createdId, model.archived) {
        model.createdId?.let(onCreated)
        if (model.archived) onBack()
    }
    var confirmArchive by remember { mutableStateOf(false) }
    val template = model.details
    val draft = model.draft
    val enabled = !model.busy && !model.createUnconfirmed
    BackHandler(model.busy) {}

    AuthPage(if (load == null) R.string.templates_create else R.string.assessment_template_detail, model.busy) {
        if (model.failure?.issue == AuthIssue.Conflict) Text(stringResource(R.string.assessment_template_conflict))
        else AuthFailure(model.failure, onLocalPermission)
        if (model.createUnconfirmed) Text(stringResource(R.string.assessment_template_check_catalog))
        if (draft != null && save != null) {
            AssessmentTemplateEditor(draft, enabled, model::update)
            AuthButton(R.string.assessment_template_save, enabled && draft.valid) { model.save(save, load) }
            if (load != null) AuthTextAction(R.string.auth_cancel, enabled, model::cancelEdit)
        } else if (template != null && load != null) {
            AssessmentTemplateDetails(template)
            if (model.selectedVersion == null) {
                if (save != null) AuthTextAction(R.string.templates_edit, enabled, model::edit)
                if (archive != null) AuthTextAction(R.string.templates_archive, enabled) { confirmArchive = true }
            }
            if (template.ref.version > 1) AuthTextAction(R.string.templates_previous, enabled) { model.load(template.ref.version - 1, load) }
        }
        if (load != null && (model.selectedVersion != null || model.failure != null)) {
            AuthTextAction(R.string.templates_latest, enabled) { model.load(null, load) }
        }
        AuthTextAction(R.string.appearance_back, !model.busy, onBack)
    }

    if (confirmArchive && template != null && archive != null && load != null) AlertDialog(
        onDismissRequest = { confirmArchive = false },
        title = { Text(stringResource(R.string.templates_archive)) },
        text = { Text(stringResource(R.string.templates_archive_confirm, template.draft.name)) },
        dismissButton = { AuthTextAction(R.string.auth_cancel) { confirmArchive = false } },
        confirmButton = { AuthTextAction(R.string.staff_confirm, !model.busy) {
            confirmArchive = false
            model.archive(archive, load)
        } },
    )
}

@Composable
private fun AssessmentTemplateDetails(template: AssessmentTemplate) {
    val draft = template.draft
    Text(draft.name, style = MaterialTheme.typography.titleLarge)
    Text(stringResource(R.string.templates_version, template.ref.version))
    Text(stringResource(assessmentTypeLabel(draft.type)))
    Text(draft.instructions)
    Text(stringResource(R.string.assessment_questions), style = MaterialTheme.typography.titleMedium)
    for (question in draft.questions) {
        Text(question.prompt)
        Text(stringResource(questionTypeLabel(question.type)))
        if (question.required) Text(stringResource(R.string.assessment_question_required))
        question.options.forEach { Text(it.text) }
    }
    Text(stringResource(R.string.assessment_criteria), style = MaterialTheme.typography.titleMedium)
    draft.criteria.forEach { Text(stringResource(R.string.assessment_criterion_score, it.name, it.maxScore)) }
}

@Composable
private fun AssessmentTemplateEditor(draft: AssessmentTemplateDraft, enabled: Boolean, onEdit: (AssessmentTemplateDraft) -> Unit) {
    AuthTextField(draft.name, { onEdit(draft.copy(name = it.take(160))) }, R.string.assessment_template_name, !enabled, null)
    StaffPicker(R.string.assessment_template_type, draft.type, AssessmentType.entries, ::assessmentTypeLabel, enabled) {
        onEdit(draft.copy(type = it))
    }
    OutlinedTextField(draft.instructions, { onEdit(draft.copy(instructions = it.take(4000))) },
        Modifier.fillMaxWidth(), enabled = enabled, label = { Text(stringResource(R.string.assessment_instructions)) }, minLines = 3)
    Text(stringResource(R.string.assessment_questions), style = MaterialTheme.typography.titleMedium)
    for (question in draft.questions) key(question.id) {
        AssessmentQuestionEditor(question, enabled, onChange = { changed ->
            onEdit(draft.copy(questions = draft.questions.map { if (it.id == changed.id) changed else it }))
        }, onRemove = { onEdit(draft.copy(questions = draft.questions.filterNot { it.id == question.id })) })
    }
    AuthTextAction(R.string.assessment_add_question, enabled && draft.questions.size < 30) {
        onEdit(draft.copy(questions = draft.questions + AssessmentQuestion(UUID.randomUUID())))
    }
    Text(stringResource(R.string.assessment_criteria), style = MaterialTheme.typography.titleMedium)
    for (criterion in draft.criteria) key(criterion.id) {
        val update: (AssessmentCriterion) -> Unit = { changed ->
            onEdit(draft.copy(criteria = draft.criteria.map { if (it.id == changed.id) changed else it }))
        }
        AuthTextField(criterion.name, { update(criterion.copy(name = it.take(160))) }, R.string.assessment_criterion, !enabled, null)
        AuthTextField(criterion.maxScore.takeIf { it > 0 }?.toString().orEmpty(), { value ->
            if (value.length <= 3 && value.all { it in '0'..'9' }) update(criterion.copy(maxScore = value.toIntOrNull() ?: 0))
        }, R.string.assessment_max_score, !enabled, null, keyboard = KeyboardType.Number)
        AuthTextAction(R.string.assessment_remove_criterion, enabled) {
            onEdit(draft.copy(criteria = draft.criteria.filterNot { it.id == criterion.id }))
        }
    }
    AuthTextAction(R.string.assessment_add_criterion, enabled && draft.criteria.size < 30) {
        onEdit(draft.copy(criteria = draft.criteria + AssessmentCriterion(UUID.randomUUID())))
    }
    if (!draft.valid) Text(stringResource(R.string.assessment_template_invalid))
}

@Composable
private fun AssessmentQuestionEditor(question: AssessmentQuestion, enabled: Boolean, onChange: (AssessmentQuestion) -> Unit, onRemove: () -> Unit) {
    HorizontalDivider()
    AuthTextField(question.prompt, { onChange(question.copy(prompt = it.take(1000))) }, R.string.assessment_prompt, !enabled, null)
    StaffPicker(R.string.assessment_question_type, question.type, AssessmentQuestionType.entries, ::questionTypeLabel, enabled) { type ->
        onChange(question.copy(type = type, options = if (type == AssessmentQuestionType.FreeText) emptyList() else question.options))
    }
    AuthTextAction(if (question.required) R.string.assessment_question_required else R.string.assessment_question_optional, enabled) {
        onChange(question.copy(required = !question.required))
    }
    if (question.type != AssessmentQuestionType.FreeText) {
        for (option in question.options) key(option.id) {
            AuthTextField(option.text, { value ->
                onChange(question.copy(options = question.options.map { if (it.id == option.id) it.copy(text = value.take(300)) else it }))
            }, R.string.assessment_option, !enabled, null)
            AuthTextAction(R.string.assessment_remove_option, enabled) {
                onChange(question.copy(options = question.options.filterNot { it.id == option.id }))
            }
        }
        AuthTextAction(R.string.assessment_add_option, enabled && question.options.size < 12) {
            onChange(question.copy(options = question.options + AssessmentOption(UUID.randomUUID(), "")))
        }
    }
    AuthTextAction(R.string.assessment_remove_question, enabled, onRemove)
}

@StringRes
private fun assessmentTypeLabel(type: AssessmentType?) = when (type) {
    AssessmentType.Questionnaire -> R.string.assessment_type_questionnaire
    AssessmentType.Test -> R.string.assessment_type_test
    AssessmentType.Case -> R.string.assessment_type_case
    AssessmentType.PracticalTask -> R.string.assessment_type_practical
    null -> R.string.assessment_type_all
}

@StringRes
private fun questionTypeLabel(type: AssessmentQuestionType) = when (type) {
    AssessmentQuestionType.FreeText -> R.string.assessment_question_text
    AssessmentQuestionType.SingleChoice -> R.string.assessment_question_single
    AssessmentQuestionType.MultipleChoice -> R.string.assessment_question_multiple
}

@StringRes
private fun assessmentOrderLabel(order: AssessmentTemplateOrder) = when (order) {
    AssessmentTemplateOrder.Recent -> R.string.vacancies_recent
    AssessmentTemplateOrder.Oldest -> R.string.vacancies_oldest
    AssessmentTemplateOrder.Name -> R.string.vacancies_title_order
    AssessmentTemplateOrder.NameDescending -> R.string.vacancies_reverse_title
}
