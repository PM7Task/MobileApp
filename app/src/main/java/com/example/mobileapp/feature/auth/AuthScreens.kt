package com.example.mobileapp.feature.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthField
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult

@Composable
internal fun AuthForm(
    register: Boolean,
    state: AuthUiState,
    onEdit: (AuthField, String) -> Unit,
    onSubmit: () -> Unit,
    onChangeForm: () -> Unit,
    onLocalPermission: () -> Unit,
    reason: AuthIssue?,
    footer: @Composable ColumnScope.() -> Unit = {},
) {
    val focus = LocalFocusManager.current
    var showMembership by rememberSaveable { mutableStateOf(false) }
    val membershipVisible = !register && (showMembership || state.contextRequired)
    val submit = {
        focus.clearFocus()
        onSubmit()
    }

    AuthPage(if (register) R.string.auth_register else R.string.auth_login, state.busy) {
        if (state.logoutUnconfirmed) {
            ErrorText(stringResource(R.string.auth_logout_unconfirmed))
        }
        val failure = state.failure ?: reason?.takeIf { state.values.isEmpty() }?.let { AuthResult.Failure(it) }
        AuthFailure(failure, onLocalPermission, signIn = !register && state.failure != null)
        if (register) {
            Text(stringResource(R.string.auth_register_details), style = MaterialTheme.typography.bodyLarge)
            AuthInput(AuthField.DisplayName, state, R.string.auth_name, onEdit)
        }
        AuthInput(AuthField.Email, state, R.string.auth_email, onEdit, keyboard = KeyboardType.Email)
        AuthInput(
            AuthField.Password,
            state,
            if (register) R.string.auth_new_password else R.string.auth_password,
            onEdit,
            keyboard = KeyboardType.Password,
            submit = submit.takeUnless { membershipVisible },
        )
        if (membershipVisible) {
            Text(stringResource(R.string.auth_membership_help), style = MaterialTheme.typography.bodyMedium)
            AuthInput(AuthField.MembershipId, state, R.string.auth_membership, onEdit, submit = submit)
        } else if (!register) {
            AuthTextAction(R.string.auth_use_membership, !state.busy) { showMembership = true }
        }
        AuthButton(if (register) R.string.auth_create_account else R.string.auth_sign_in, !state.busy, submit)
        AuthTextAction(if (register) R.string.auth_back_login else R.string.auth_register, !state.busy, onChangeForm)
        if (!register && !state.busy) footer()
    }
}

@Composable
internal fun AuthInput(
    field: AuthField,
    state: AuthUiState,
    @StringRes label: Int,
    onEdit: (AuthField, String) -> Unit,
    keyboard: KeyboardType = KeyboardType.Text,
    submit: (() -> Unit)? = null,
) {
    AuthTextField(
        value = state.value(field),
        onEdit = { onEdit(field, it) },
        label = label,
        busy = state.busy,
        error = state.errors[field],
        keyboard = keyboard,
        onDone = submit,
        passwordHint = field == AuthField.Password && label == R.string.auth_new_password,
        mask = field == AuthField.Token || keyboard == KeyboardType.Password,
    )
}

@Composable
internal fun AuthTextField(
    value: String,
    onEdit: (String) -> Unit,
    @StringRes label: Int,
    busy: Boolean,
    error: FieldError?,
    keyboard: KeyboardType = KeyboardType.Text,
    onDone: (() -> Unit)? = null,
    passwordHint: Boolean = false,
    mask: Boolean = keyboard == KeyboardType.Password,
) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onEdit,
        modifier = Modifier.fillMaxWidth(),
        enabled = !busy,
        singleLine = true,
        isError = error != null,
        label = { Text(stringResource(label)) },
        supportingText = if (error != null || passwordHint) {
            {
                Text(stringResource(when (error) {
                    FieldError.Email -> R.string.auth_error_email
                    FieldError.PasswordRequired -> R.string.auth_error_empty_password
                    FieldError.PasswordLength -> if (passwordHint) R.string.auth_password_hint else R.string.auth_error_password_max
                    FieldError.DisplayName -> R.string.auth_error_name
                    FieldError.MembershipId -> R.string.auth_error_membership
                    FieldError.PasswordComplexity -> R.string.auth_password_hint
                    FieldError.Token -> R.string.auth_invalid_token
                    FieldError.TimeZone -> R.string.preferences_invalid_time_zone
                    FieldError.CandidatePhone -> R.string.candidate_phone_invalid
                    FieldError.ResumeTitle -> R.string.candidate_resume_invalid
                    FieldError.Server -> R.string.auth_error_field
                    null -> R.string.auth_password_hint
                }))
            }
        } else null,
        visualTransformation = if (mask) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboard,
            imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus(); onDone?.invoke() }),
    )
}

@Composable
internal fun AuthFailure(failure: AuthResult.Failure?, onLocalPermission: () -> Unit, signIn: Boolean = false) {
    if (failure == null) return
    val label = when (failure.issue) {
        AuthIssue.InvalidInput -> R.string.auth_invalid_input
        AuthIssue.OnboardingTemplateAlreadyApplied -> R.string.onboarding_template_already_applied
        AuthIssue.FollowUpChanged -> R.string.follow_up_changed
        AuthIssue.InvalidCommentMention -> R.string.comment_invalid_mention
        AuthIssue.MessageCandidateAccountRequired -> R.string.message_candidate_account_required
        AuthIssue.MessageCandidateEmailUnavailable -> R.string.message_candidate_email_unavailable
        AuthIssue.MessageEmailUnavailable -> R.string.message_email_unavailable
        AuthIssue.MessageDirectionUnavailable -> R.string.message_direction_unavailable
        AuthIssue.ResumeTooLarge -> R.string.resume_file_too_large
        AuthIssue.ResumeUnsupported -> R.string.resume_file_unsupported
        AuthIssue.ResumeUnreadable -> R.string.resume_file_unreadable
        AuthIssue.ResumeNotClean -> R.string.resume_file_not_clean
        AuthIssue.ResumeSaveFailed -> R.string.resume_file_save_failed
        AuthIssue.OfferExists -> R.string.offer_exists
        AuthIssue.RegistrationFailed -> R.string.auth_registration_failed
        AuthIssue.Unauthorized -> if (signIn) R.string.auth_invalid_credentials else R.string.auth_session_expired
        AuthIssue.ContextRequired -> R.string.auth_context_required
        AuthIssue.Forbidden -> R.string.auth_forbidden
        AuthIssue.NotFound -> R.string.auth_not_found
        AuthIssue.RateLimited -> R.string.auth_rate_limited
        AuthIssue.Unavailable -> R.string.status_service_error
        AuthIssue.Network -> R.string.auth_network
        AuthIssue.Unexpected -> R.string.status_unexpected
        AuthIssue.NotConfigured -> R.string.status_not_configured
        AuthIssue.LocalPermission -> R.string.status_local_permission
        AuthIssue.Storage -> R.string.auth_storage
        AuthIssue.Conflict -> R.string.organization_version_conflict
        AuthIssue.DepartmentHierarchy -> R.string.department_invalid_parent
        AuthIssue.MergeIdentityConflict -> R.string.candidate_merge_identity_conflict
        AuthIssue.InvalidAssessmentAnswers -> R.string.assessment_answers_invalid
        AuthIssue.InvalidAssessmentScores -> R.string.assessment_scores_invalid
        AuthIssue.AssessmentExists -> R.string.assessment_exists
        AuthIssue.AssessmentVersionConflict -> R.string.assessment_version_conflict
        AuthIssue.AssessmentActionUnavailable -> R.string.assessment_action_unavailable
        AuthIssue.InvalidAssessmentTemplate -> R.string.assessment_template_invalid
        AuthIssue.InvalidEvaluation -> R.string.evaluation_invalid
        AuthIssue.EvaluationsMissing -> R.string.evaluation_missing
        AuthIssue.EvaluationExists -> R.string.evaluation_exists
        AuthIssue.EvaluationIncomplete -> R.string.evaluation_incomplete
        AuthIssue.InvalidInterviewPlan -> R.string.interview_plan_invalid
        AuthIssue.InterviewVersionConflict -> R.string.interview_version_conflict
        AuthIssue.InterviewActionUnavailable -> R.string.interview_action_unavailable
        AuthIssue.InterviewSlotExists -> R.string.interview_slot_exists
        AuthIssue.InterviewSlotTaken -> R.string.interview_slot_taken
        AuthIssue.InterviewScheduleConflict -> R.string.interviews_schedule_conflict
        AuthIssue.InvalidInterviewParticipant -> R.string.interviews_invalid_participant
        AuthIssue.InvalidStageAssignee -> R.string.stage_assignment_invalid
        AuthIssue.AlreadyShortlisted -> R.string.application_already_shortlisted
        AuthIssue.RejectionReasonRequired -> R.string.application_transition_reason_required
        AuthIssue.InvalidPipeline -> R.string.pipeline_edit_invalid
        AuthIssue.VacancyNotOpen -> R.string.application_transfer_vacancy_closed
        AuthIssue.MergeApplicationConflict -> R.string.candidate_merge_application_conflict
        AuthIssue.RecruitingCandidateExists -> R.string.intake_candidate_exists
        AuthIssue.InvalidPublication -> R.string.intake_invalid_publication
        AuthIssue.ApplicationExists -> R.string.applications_exists
        AuthIssue.IdempotencyConflict -> R.string.applications_key_conflict
        AuthIssue.InvalidRecruiter -> R.string.staff_invalid_recruiter
        AuthIssue.InvalidPublicationUrl -> R.string.publication_invalid_url
        AuthIssue.PublicationExists -> R.string.publication_exists
        AuthIssue.InvalidVacancyTransition -> R.string.staff_invalid_transition
        AuthIssue.InvalidHiringManager -> R.string.staff_invalid_manager
    }
    val retryAfter = failure.retryAfterSeconds
    val message = if (failure.issue == AuthIssue.RateLimited && retryAfter != null && retryAfter > 0) {
        pluralStringResource(R.plurals.auth_retry_after, retryAfter.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), retryAfter)
    } else {
        stringResource(label)
    }
    ErrorText(message)
    if (failure.issue == AuthIssue.LocalPermission) {
        AuthTextAction(R.string.allow_local_network, onClick = onLocalPermission)
    }
}

@Composable
private fun ErrorText(message: String) {
    Text(
        text = message,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
internal fun AuthPage(@StringRes title: Int, busy: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Scaffold { insets ->
        Box(Modifier.fillMaxSize().padding(insets).imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = 536.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                content()
            }
        }
    }
}

@Composable
internal fun AuthButton(@StringRes label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = enabled) {
        Text(stringResource(label))
    }
}

@Composable
internal fun AuthTextAction(@StringRes label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick, Modifier.heightIn(min = 48.dp), enabled = enabled) { Text(stringResource(label)) }
}
