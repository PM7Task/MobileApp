package com.example.mobileapp.feature.account

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.VersionedTemplate
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import java.util.UUID

@Composable
internal fun <T : VersionedTemplate<D>, D : Any> VersionedTemplateScreen(
    model: VersionedTemplateViewModel<T, D>,
    load: (suspend (Int?) -> AuthResult<T>)?,
    save: (suspend (VersionedTemplateRef?, D) -> AuthResult<T>)?,
    archive: (suspend (VersionedTemplateRef) -> AuthResult<Unit>)?,
    onCreated: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    @StringRes detailTitle: Int,
    @StringRes saveLabel: Int,
    @StringRes conflictMessage: Int,
    @StringRes checkCatalogMessage: Int,
    name: (D) -> String,
    valid: (D) -> Boolean,
    renderDetails: @Composable (T) -> Unit,
    renderEditor: @Composable (D, Boolean, (D) -> Unit) -> Unit,
) {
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

    AuthPage(if (load == null) R.string.templates_create else detailTitle, model.busy) {
        if (model.failure?.issue == AuthIssue.Conflict) Text(stringResource(conflictMessage))
        else AuthFailure(model.failure, onLocalPermission)
        if (model.createUnconfirmed) Text(stringResource(checkCatalogMessage))
        if (draft != null && save != null) {
            renderEditor(draft, enabled, model::update)
            AuthButton(saveLabel, enabled && valid(draft)) { model.save(save, load) }
            if (load != null) AuthTextAction(R.string.auth_cancel, enabled, model::cancelEdit)
        } else if (template != null && load != null) {
            renderDetails(template)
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
        text = { Text(stringResource(R.string.templates_archive_confirm, name(template.draft))) },
        dismissButton = { AuthTextAction(R.string.auth_cancel) { confirmArchive = false } },
        confirmButton = { AuthTextAction(R.string.staff_confirm, !model.busy) {
            confirmArchive = false
            model.archive(archive, load)
        } },
    )
}
