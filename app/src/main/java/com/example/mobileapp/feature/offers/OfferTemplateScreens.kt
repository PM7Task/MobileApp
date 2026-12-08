package com.example.mobileapp.feature.offers

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.OfferTerms
import com.example.mobileapp.domain.OfferTemplate
import com.example.mobileapp.domain.OfferTemplateDraft
import com.example.mobileapp.domain.OfferTemplateOrder
import com.example.mobileapp.domain.OfferTemplateSummary
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.account.VersionedTemplateScreen
import com.example.mobileapp.feature.account.VersionedTemplateViewModel
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.Locale
import java.util.UUID

@Composable
internal fun OfferTemplateCatalog(
    load: suspend (Int, String, OfferTemplateOrder) -> AuthResult<AccountPage<OfferTemplateSummary>>,
    onOpen: (UUID) -> Unit,
    onCreate: (() -> Unit)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var appliedSearch by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf(OfferTemplateOrder.Recent) }
    var page by rememberSaveable { mutableIntStateOf(1) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val result by produceState<AuthResult<AccountPage<OfferTemplateSummary>>?>(null, page, appliedSearch, order, refresh) {
        value = null
        value = load(page, appliedSearch, order)
    }

    AuthPage(R.string.offer_templates_title, result == null) {
        onCreate?.let { AuthButton(R.string.templates_create, onClick = it) }
        AuthTextField(search, { search = it.take(128) }, R.string.templates_search, false, null)
        StaffPicker(R.string.vacancies_order, order, OfferTemplateOrder.entries, ::offerOrderLabel) {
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
internal fun OfferTemplateScreen(
    load: (suspend (Int?) -> AuthResult<OfferTemplate>)?,
    save: (suspend (VersionedTemplateRef?, OfferTemplateDraft) -> AuthResult<OfferTemplate>)?,
    archive: (suspend (VersionedTemplateRef) -> AuthResult<Unit>)?,
    onCreated: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    onUse: ((OfferTemplate) -> Unit)? = null,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[OfferTemplateViewModel::class.java] }
    VersionedTemplateScreen(
        model, load, save, archive, onCreated, onBack, onLocalPermission,
        R.string.offer_template_detail, R.string.offer_template_save,
        R.string.offer_template_conflict, R.string.offer_template_check_catalog,
        OfferTemplateDraft::name, OfferTemplateDraft::valid,
        renderDetails = { template ->
            OfferTemplateDetails(template)
            onUse?.let { select -> AuthButton(R.string.offer_use_template, !model.busy) { select(template) } }
        },
        renderEditor = { draft, enabled, edit -> OfferTemplateEditor(draft, enabled, edit) },
    )
}

@Composable
private fun OfferTemplateDetails(template: OfferTemplate) {
    val draft = template.draft
    Text(draft.name, style = MaterialTheme.typography.titleLarge)
    Text(stringResource(R.string.templates_version, template.ref.version))
    OfferTermsDetails(draft.terms)
}

@Composable
internal fun OfferTermsDetails(terms: OfferTerms) {
    Text(stringResource(R.string.offer_template_compensation_value, terms.compensationMinor, terms.currency))
    Text(stringResource(R.string.offer_template_conditions), style = MaterialTheme.typography.titleMedium)
    Text(terms.conditions)
}

@Composable
private fun OfferTemplateEditor(draft: OfferTemplateDraft, enabled: Boolean, onEdit: (OfferTemplateDraft) -> Unit) {
    AuthTextField(draft.name, { onEdit(draft.copy(name = it.take(160))) }, R.string.offer_template_name, !enabled, null)
    OfferTermsFields(draft.terms, enabled) {
        onEdit(draft.copy(compensationMinor = it.compensationMinor, currency = it.currency, conditions = it.conditions))
    }
}

@Composable
internal fun OfferTermsFields(terms: OfferTerms, enabled: Boolean, onEdit: (OfferTerms) -> Unit) {
    var compensation by remember { mutableStateOf(terms.compensationMinor.takeIf { it > 0 }?.toString().orEmpty()) }
    val invalidCompensation = compensation.isNotEmpty() && terms.compensationMinor <= 0
    OutlinedTextField(
        compensation,
        { value ->
            compensation = value
            val amount = compensation.takeIf { it.all { digit -> digit in '0'..'9' } }?.toLongOrNull()
            onEdit(terms.copy(compensationMinor = amount ?: 0))
        },
        Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
        label = { Text(stringResource(R.string.offer_template_compensation)) },
        isError = invalidCompensation,
        supportingText = if (invalidCompensation) ({ Text(stringResource(R.string.offer_template_compensation_invalid)) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
    AuthTextField(terms.currency, { onEdit(terms.copy(currency = it.uppercase(Locale.ROOT).take(3))) },
        R.string.offer_template_currency, !enabled, null)
    OutlinedTextField(terms.conditions, { onEdit(terms.copy(conditions = it.take(8000))) },
        Modifier.fillMaxWidth(), enabled = enabled,
        label = { Text(stringResource(R.string.offer_template_conditions)) }, minLines = 3)
}

private fun offerOrderLabel(order: OfferTemplateOrder) = when (order) {
    OfferTemplateOrder.Recent -> R.string.vacancies_recent
    OfferTemplateOrder.Oldest -> R.string.vacancies_oldest
    OfferTemplateOrder.Name -> R.string.vacancies_title_order
    OfferTemplateOrder.NameDescending -> R.string.vacancies_reverse_title
}

internal class OfferTemplateViewModel : VersionedTemplateViewModel<OfferTemplate, OfferTemplateDraft>(
    { OfferTemplateDraft() }, OfferTemplateDraft::valid,
)
