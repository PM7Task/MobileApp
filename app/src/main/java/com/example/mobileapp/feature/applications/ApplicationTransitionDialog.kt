package com.example.mobileapp.feature.applications

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.PipelineStage
import com.example.mobileapp.feature.auth.AuthTextAction

@Composable
internal fun ApplicationTransitionDialog(
    target: PipelineStage,
    working: Boolean,
    onCancel: () -> Unit,
    onConfirm: (String?) -> Unit,
) {
    var reason by remember(target.id) { mutableStateOf("") }
    val required = target.canonicalStage == ApplicationStage.Rejected
    AlertDialog(
        onDismissRequest = { if (!working) onCancel() },
        title = { Text(stringResource(R.string.application_transition_title)) },
        text = {
            Column {
                Text(stringResource(R.string.application_transition_target, target.name))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(1000) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !working,
                    label = {
                        Text(stringResource(if (required) R.string.application_transition_reason_required
                            else R.string.application_transition_reason_optional))
                    },
                )
            }
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel, !working, onCancel) },
        confirmButton = {
            AuthTextAction(R.string.staff_confirm, !working && '\u0000' !in reason && (!required || reason.isNotBlank())) {
                onConfirm(reason.trim().ifEmpty { null })
            }
        },
    )
}
