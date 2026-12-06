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
import com.example.mobileapp.domain.StaffApplicationDecision
import com.example.mobileapp.feature.auth.AuthTextAction

@Composable
internal fun ApplicationActionDialog(
    target: PipelineStage?,
    decision: StaffApplicationDecision?,
    working: Boolean,
    onCancel: () -> Unit,
    onConfirm: (String?) -> Unit,
) {
    var reason by remember(target?.id, decision) { mutableStateOf("") }
    val title = when (decision) {
        StaffApplicationDecision.Shortlist -> R.string.application_shortlist_add
        StaffApplicationDecision.Reject -> R.string.application_manager_reject
        null -> R.string.application_transition_title
    }
    val reasonLabel = when {
        decision == StaffApplicationDecision.Shortlist -> R.string.application_shortlist_reason
        target?.canonicalStage == ApplicationStage.Rejected -> R.string.application_transition_reason_required
        else -> R.string.application_transition_reason_optional
    }
    val required = reasonLabel != R.string.application_transition_reason_optional
    AlertDialog(
        onDismissRequest = { if (!working) onCancel() },
        title = { Text(stringResource(title)) },
        text = {
            Column {
                if (target != null) Text(stringResource(R.string.application_transition_target, target.name))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(1000) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !working,
                    label = { Text(stringResource(reasonLabel)) },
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
