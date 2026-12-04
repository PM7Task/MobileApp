package com.example.mobileapp.feature.vacancies

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.StaffVacancySummary
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import java.util.UUID
import kotlinx.coroutines.launch

internal fun vacancyTransferId(value: String): UUID? =
    runCatching { parseUuid(value.trim()) }.getOrNull()?.takeUnless { it == UUID(0, 0) }

@Composable
internal fun RecruiterTransferScreen(
    vacancy: StaffVacancySummary?,
    recruiter: UUID?,
    submit: suspend (UUID, Int, UUID) -> AuthResult<Unit>,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val coroutine = rememberCoroutineScope()
    var vacancyText by rememberSaveable { mutableStateOf("") }
    var versionText by rememberSaveable { mutableStateOf("") }
    var recruiterText by rememberSaveable { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var saved by rememberSaveable { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val vacancyId = vacancy?.vacancy?.id ?: vacancyTransferId(vacancyText)
    val version = vacancy?.version ?: versionText.toIntOrNull()?.takeIf { it > 0 }
    val target = recruiter ?: vacancyTransferId(recruiterText)
    val staleVersion = failure?.issue == AuthIssue.Conflict
    val unavailable = failure?.issue in setOf(AuthIssue.NotFound, AuthIssue.InvalidVacancyTransition)
    val canSend = vacancyId != null && version != null && target != null && !staleVersion && !unavailable

    BackHandler { if (!sending) if (saved) onDone() else onBack() }
    AuthPage(R.string.staff_transfer, sending) {
        if (saved) {
            Text(stringResource(R.string.staff_transfer_saved))
            AuthButton(R.string.appearance_back, onClick = onDone)
        } else {
            if (vacancy == null) {
                Text(stringResource(R.string.staff_transfer_admin_hint))
                AuthTextField(vacancyText, {
                    vacancyText = it.take(40)
                    failure = null
                }, R.string.staff_transfer_vacancy_id, sending, null)
                AuthTextField(versionText, {
                    versionText = it.take(10)
                    failure = null
                }, R.string.staff_transfer_version, sending, null, KeyboardType.Number)
            } else {
                Text(vacancy.vacancy.title)
            }
            if (recruiter == null) {
                Text(stringResource(R.string.staff_transfer_hr_hint))
                AuthTextField(recruiterText, { recruiterText = it.take(40) }, R.string.staff_transfer_recruiter_id, sending, null)
            } else Text(stringResource(R.string.staff_recruiter_reference, recruiter.toString()))
            StaffVacancyFailure(failure, onLocalPermission)
            if (staleVersion) Text(stringResource(R.string.staff_transfer_stale))
            AuthButton(R.string.staff_transfer, canSend && !sending) { confirm = true }
            AuthTextAction(R.string.appearance_back, !sending, onBack)
        }
    }
    if (confirm && vacancyId != null && version != null && target != null) {
        AlertDialog(
            onDismissRequest = { if (!sending) confirm = false },
            title = { Text(stringResource(R.string.staff_transfer)) },
            text = { Text(stringResource(R.string.staff_transfer_confirm, target.toString())) },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !sending) { confirm = false } },
            confirmButton = {
                AuthTextAction(R.string.staff_confirm, !sending) {
                    if (sending) return@AuthTextAction
                    sending = true
                    coroutine.launch {
                        try {
                            when (val result = submit(vacancyId, version, target)) {
                                is AuthResult.Success -> saved = true
                                is AuthResult.Failure -> failure = result
                            }
                        } finally {
                            sending = false
                            confirm = false
                        }
                    }
                }
            },
        )
    }
}
