package com.example.mobileapp.feature.candidates

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateTag
import com.example.mobileapp.feature.applications.invalidContactCharacter
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun CandidateClassificationControls(
    tags: List<CandidateTag>,
    inReserve: Boolean,
    addTag: suspend (String) -> AuthResult<CandidateTag>,
    removeTag: suspend (UUID) -> AuthResult<Unit>,
    setReserve: suspend (Boolean) -> AuthResult<Unit>,
    saving: Boolean,
    onSaving: (Boolean) -> Unit,
    onReload: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var pending by remember { mutableStateOf<ClassificationChange?>(null) }
    val coroutine = rememberCoroutineScope()
    val cleanName = name.trim()
    val canAdd = cleanName.length in 1..64 && name.none(::invalidContactCharacter)

    fun save(action: suspend () -> AuthResult<*>) {
        if (saving) return
        onSaving(true)
        failure = null
        coroutine.launch {
            try {
                when (val response = action()) {
                    is AuthResult.Success -> onReload()
                    is AuthResult.Failure -> {
                        if (response.issue == AuthIssue.NotFound || response.issue == AuthIssue.Forbidden) onReload()
                        else failure = response
                    }
                }
            } finally {
                pending = null
                onSaving(false)
            }
        }
    }

    BackHandler(saving) {}
    AuthFailure(failure, onLocalPermission)
    Text(stringResource(R.string.recruiting_tags_title), style = MaterialTheme.typography.titleMedium)
    for (tag in tags) {
        TextButton(enabled = !saving, onClick = { pending = ClassificationChange.Remove(tag) }) {
            Text(stringResource(R.string.recruiting_tag_remove_named, tag.name))
        }
    }
    AuthTextField(name, { name = it.take(64); failure = null }, R.string.recruiting_tag_name, saving, null)
    AuthButton(R.string.recruiting_tag_add, canAdd && !saving) { save { addTag(cleanName) } }

    Text(stringResource(R.string.recruiting_reserve_title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(reserveLabel(inReserve)))
    val reserveButton = if (inReserve) R.string.recruiting_reserve_exit else R.string.recruiting_reserve_enter
    AuthTextAction(reserveButton, !saving) { pending = ClassificationChange.Reserve }

    val action = pending
    if (action != null) {
        val removing = action as? ClassificationChange.Remove
        AlertDialog(
            onDismissRequest = { if (!saving) pending = null },
            title = { Text(stringResource(if (removing != null) R.string.recruiting_tag_remove else reserveButton)) },
            text = {
                Text(if (removing != null) stringResource(R.string.recruiting_tag_remove_confirm, removing.tag.name)
                    else stringResource(if (inReserve) R.string.recruiting_reserve_exit_confirm else R.string.recruiting_reserve_enter_confirm))
            },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !saving) { pending = null } },
            confirmButton = {
                AuthTextAction(R.string.staff_confirm, !saving) {
                    save { if (removing == null) setReserve(!inReserve) else removeTag(removing.tag.id) }
                }
            },
        )
    }
}

internal fun reserveLabel(value: Boolean?) = when (value) {
    true -> R.string.recruiting_reserve_active
    false -> R.string.recruiting_reserve_inactive
    null -> R.string.recruiting_reserve_all
}

private sealed interface ClassificationChange {
    data object Reserve : ClassificationChange
    data class Remove(val tag: CandidateTag) : ClassificationChange
}
