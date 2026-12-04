package com.example.mobileapp.feature.account

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateDetails
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.auth.FieldError
import kotlinx.coroutines.launch

@Composable
internal fun CandidateDetailsSection(
    details: CandidateDetails,
    enabled: Boolean,
    onUpdate: suspend (CandidateDetails) -> AuthResult<*>,
    onRefresh: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var phone by remember(details, editing) { mutableStateOf(details.phone.orEmpty()) }
    var title by remember(details, editing) { mutableStateOf(details.resumeTitle.orEmpty()) }
    BackHandler(busy) {}

    Text(stringResource(R.string.candidate_details), style = MaterialTheme.typography.titleMedium)
    AuthFailure(failure, onLocalPermission)
    if (saved) Text(stringResource(R.string.profile_saved))
    if (editing) {
        val newPhone = phone.trim().ifEmpty { null }
        val newTitle = title.trim().ifEmpty { null }
        val invalidPhone = newPhone != null && !candidatePhone.matches(newPhone)
        val invalidTitle = newTitle != null && newTitle.length > 160
        AuthTextField(
            phone, { phone = it }, R.string.candidate_phone, busy,
            FieldError.CandidatePhone.takeIf { invalidPhone }, KeyboardType.Phone,
        )
        AuthTextField(title, { title = it }, R.string.candidate_resume, busy, FieldError.ResumeTitle.takeIf { invalidTitle })
        val changed = newPhone != details.phone || newTitle != details.resumeTitle
        AuthButton(R.string.profile_save, enabled && !busy && changed && !invalidPhone && !invalidTitle) {
            if (busy) return@AuthButton
            busy = true
            failure = null
            scope.launch {
                try {
                    when (val result = onUpdate(CandidateDetails(newPhone, newTitle))) {
                        is AuthResult.Success -> {
                            editing = false
                            saved = true
                            onRefresh()
                        }
                        is AuthResult.Failure -> failure = result
                    }
                } finally {
                    busy = false
                }
            }
        }
        AuthTextAction(R.string.auth_cancel, !busy) {
            editing = false
            failure = null
        }
    } else {
        Text(stringResource(R.string.candidate_phone), style = MaterialTheme.typography.labelMedium)
        Text(details.phone ?: stringResource(R.string.candidate_missing))
        Text(stringResource(R.string.candidate_resume), style = MaterialTheme.typography.labelMedium)
        Text(details.resumeTitle ?: stringResource(R.string.candidate_missing))
        AuthTextAction(R.string.candidate_edit_details, enabled) {
            saved = false
            editing = true
        }
    }
}

private val candidatePhone = Regex("\\+[1-9][0-9]{7,14}")
