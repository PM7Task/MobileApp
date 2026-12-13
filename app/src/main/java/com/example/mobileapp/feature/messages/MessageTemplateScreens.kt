package com.example.mobileapp.feature.messages

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.MessageTemplate
import com.example.mobileapp.domain.MessageTemplateDraft
import com.example.mobileapp.domain.MessageTemplateOrder
import com.example.mobileapp.domain.MessageTemplateSummary
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.domain.hasValidMessagePlaceholders
import com.example.mobileapp.feature.account.VersionedTemplateCatalog
import com.example.mobileapp.feature.account.VersionedTemplateScreen
import com.example.mobileapp.feature.account.VersionedTemplateViewModel
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthTextField
import java.util.UUID

@Composable
internal fun MessageTemplateCatalog(
    load: suspend (Int, String, MessageTemplateOrder) -> AuthResult<AccountPage<MessageTemplateSummary>>,
    onOpen: (UUID) -> Unit, onCreate: (() -> Unit)?, onBack: () -> Unit, onLocalPermission: () -> Unit,
) = VersionedTemplateCatalog(
    R.string.message_templates_title, MessageTemplateOrder.entries,
    { if (it == MessageTemplateOrder.Recent) R.string.vacancies_recent else R.string.vacancies_oldest },
    MessageTemplateSummary::name, MessageTemplateSummary::ref, load, onOpen, onCreate, onBack, onLocalPermission,
)

@Composable
internal fun MessageTemplateScreen(
    load: (suspend (Int?) -> AuthResult<MessageTemplate>)?,
    save: (suspend (VersionedTemplateRef?, MessageTemplateDraft) -> AuthResult<MessageTemplate>)?,
    archive: (suspend (VersionedTemplateRef) -> AuthResult<Unit>)?,
    onCreated: (UUID) -> Unit, onBack: () -> Unit, onLocalPermission: () -> Unit,
    onUse: ((MessageTemplate) -> Unit)? = null,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[MessageTemplateViewModel::class.java] }
    VersionedTemplateScreen(
        model, load, save, archive, onCreated, onBack, onLocalPermission,
        R.string.message_template_detail, R.string.message_template_save,
        R.string.offer_template_conflict, R.string.offer_template_check_catalog,
        MessageTemplateDraft::name, MessageTemplateDraft::valid,
        renderDetails = { template ->
            Text(template.draft.name, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.templates_version, template.ref.version))
            Text(template.draft.subject, style = MaterialTheme.typography.titleMedium)
            Text(template.draft.body)
            onUse?.let { select -> AuthButton(R.string.message_use_template, !model.busy) { select(template) } }
        },
        renderEditor = { draft, enabled, edit ->
            AuthTextField(draft.name, { edit(draft.copy(name = it.take(160))) }, R.string.message_template_name, !enabled, null)
            AuthTextField(draft.subject, { edit(draft.copy(subject = it.take(250))) }, R.string.message_template_subject, !enabled, null)
            OutlinedTextField(
                draft.body, { edit(draft.copy(body = it.take(8000))) }, Modifier.fillMaxWidth(), enabled = enabled,
                label = { Text(stringResource(R.string.message_template_body)) }, minLines = 4,
            )
            Text(stringResource(R.string.message_template_variables, "{{candidateName}}", "{{vacancyTitle}}", "{{organizationName}}"))
            if (!hasValidMessagePlaceholders(draft.subject) || !hasValidMessagePlaceholders(draft.body)) {
                Text(stringResource(R.string.message_template_invalid_variables), color = MaterialTheme.colorScheme.error)
            }
        },
    )
}

internal class MessageTemplateViewModel : VersionedTemplateViewModel<MessageTemplate, MessageTemplateDraft>(
    { MessageTemplateDraft() }, MessageTemplateDraft::valid,
)
