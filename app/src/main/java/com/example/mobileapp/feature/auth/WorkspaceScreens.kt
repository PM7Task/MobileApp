package com.example.mobileapp.feature.auth

import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Membership
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.domain.SessionSummary
import com.example.mobileapp.domain.UserRole
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

@StringRes
internal fun workspaceTitle(role: UserRole) = when (role) {
    UserRole.Candidate -> R.string.workspace_candidate
    UserRole.Hr -> R.string.workspace_hr
    UserRole.HiringManager -> R.string.workspace_manager
    UserRole.Interviewer -> R.string.workspace_interviewer
    UserRole.Admin -> R.string.workspace_admin
}

@Composable
internal fun WorkspaceScreen(
    account: Account,
    state: AuthUiState,
    onContext: () -> Unit,
    onSessions: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
    onLocalPermission: () -> Unit,
    onProfile: (() -> Unit)? = null,
    onTasks: (() -> Unit)? = null,
    onNotifications: (() -> Unit)? = null,
    onInterviews: (() -> Unit)? = null,
    onVacancies: (() -> Unit)? = null,
    onStaffVacancies: (() -> Unit)? = null,
    onVacancyTemplates: (() -> Unit)? = null,
    onPipelineTemplates: (() -> Unit)? = null,
    onAssessmentTemplates: (() -> Unit)? = null,
    onMessageTemplates: (() -> Unit)? = null,
    onOfferTemplates: (() -> Unit)? = null,
    onAssessments: (() -> Unit)? = null,
    onCandidateMessages: (() -> Unit)? = null,
    onCandidateOffers: (() -> Unit)? = null,
    onApplications: (() -> Unit)? = null,
    onStaffApplications: (() -> Unit)? = null,
    onRecruitingDirectory: (() -> Unit)? = null,
    onOrganization: (() -> Unit)? = null,
    onOnboarding: (() -> Unit)? = null,
    onOnboardingTemplates: (() -> Unit)? = null,
    onAnalytics: (() -> Unit)? = null,
) {
    var confirmLogout by remember { mutableStateOf(false) }
    AuthPage(workspaceTitle(account.context.role), state.busy) {
        Text(account.user.displayName, style = MaterialTheme.typography.titleLarge)
        val organization = account.context.organizationId
        Text(
            if (organization == null) stringResource(R.string.auth_personal_context)
            else stringResource(R.string.auth_current_organization, organization.toString()),
        )
        AuthFailure(state.failure, onLocalPermission)
        onTasks?.let { AuthButton(R.string.tasks_title, !state.busy, it) }
        onNotifications?.let { AuthButton(R.string.notifications_title, !state.busy, it) }
        onInterviews?.let { AuthButton(R.string.interviews_title, !state.busy, it) }
        onStaffVacancies?.let { AuthButton(R.string.staff_vacancies, !state.busy, it) }
        onVacancyTemplates?.let { AuthButton(R.string.templates_title, !state.busy, it) }
        onPipelineTemplates?.let { AuthButton(R.string.pipeline_templates_title, !state.busy, it) }
        onCandidateMessages?.let { AuthButton(R.string.messages_title, !state.busy, it) }
        onCandidateOffers?.let { AuthButton(R.string.my_offers, !state.busy, it) }
        onOnboarding?.let { AuthButton(R.string.onboarding_title, !state.busy, it) }
        onAnalytics?.let { AuthButton(R.string.analytics_title, !state.busy, it) }
        onOnboardingTemplates?.let { AuthButton(R.string.onboarding_templates, !state.busy, it) }
        onAssessments?.let { AuthButton(R.string.assessments_title, !state.busy, it) }
        onAssessmentTemplates?.let { AuthButton(R.string.assessment_templates_title, !state.busy, it) }
        onMessageTemplates?.let { AuthButton(R.string.message_templates_title, !state.busy, it) }
        onOfferTemplates?.let { AuthButton(R.string.offer_templates_title, !state.busy, it) }
        onVacancies?.let { AuthButton(R.string.vacancies_title, !state.busy, it) }
        onApplications?.let { AuthButton(R.string.applications_title, !state.busy, it) }
        onStaffApplications?.let { AuthButton(R.string.staff_applications_title, !state.busy, it) }
        onRecruitingDirectory?.let { AuthButton(R.string.recruiting_candidates_title, !state.busy, it) }
        onProfile?.let { AuthButton(R.string.account_profile, !state.busy, it) }
        onOrganization?.let { AuthButton(R.string.account_organization, !state.busy, it) }
        AuthButton(R.string.auth_switch_context, !state.busy, onContext)
        AuthButton(R.string.auth_sessions, !state.busy, onSessions)
        AuthTextAction(R.string.appearance_open, !state.busy, onSettings)
        AuthTextAction(R.string.auth_logout, !state.busy) { confirmLogout = true }
    }
    if (confirmLogout) {
        ConfirmAuthAction(R.string.auth_logout, R.string.auth_confirm_logout, { confirmLogout = false }) {
            confirmLogout = false
            onLogout()
        }
    }
}

@Composable
internal fun ContextScreen(
    account: Account,
    state: AuthUiState,
    onSwitch: (UUID?) -> Unit,
    loadMemberships: suspend (Int) -> AuthResult<AccountPage<Membership>>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var page by remember { mutableIntStateOf(1) }
    var reload by remember { mutableIntStateOf(0) }
    val memberships by produceState<AuthResult<AccountPage<Membership>>?>(null, page, reload) {
        value = null
        value = loadMemberships(page)
    }
    AuthPage(R.string.auth_switch_context, state.busy || memberships == null) {
        AuthFailure(state.failure, onLocalPermission)
        when (val result = memberships) {
            is AuthResult.Success -> {
                if (result.value.items.isEmpty()) Text(stringResource(R.string.account_no_memberships))
                for (membership in result.value.items) {
                    HorizontalDivider()
                    Text(membership.organizationName, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(workspaceTitle(membership.role)))
                    if (membership.id == account.context.membershipId) {
                        Text(stringResource(R.string.account_active_membership))
                    } else {
                        AuthTextAction(R.string.auth_apply_context, !state.busy) { onSwitch(membership.id) }
                    }
                }
                DirectoryPagination(result.value, !state.busy) { page = it }
            }
            is AuthResult.Failure -> {
                AuthFailure(result, onLocalPermission)
                AuthButton(R.string.auth_retry, !state.busy) { reload++ }
                if (result.issue == AuthIssue.NotFound) {
                    ManualContextInput(account, state, onSwitch)
                }
            }
            null -> Unit
        }
        if (account.context.membershipId != null) {
            AuthTextAction(R.string.auth_use_personal_context, !state.busy) { onSwitch(null) }
        }
        AuthTextAction(R.string.auth_back_workspace, !state.busy, onBack)
    }
}

@Composable
private fun ManualContextInput(account: Account, state: AuthUiState, onSwitch: (UUID?) -> Unit) {
    var membership by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    Text(stringResource(R.string.auth_membership_help))
    account.context.membershipId?.let {
        Text(stringResource(R.string.auth_current_membership, it.toString()))
    }
    val submit = {
        val id = membershipUuid(membership)
        invalid = id == null
        if (id != null && id != account.context.membershipId) onSwitch(id)
    }
    AuthTextField(
        membership,
        {
            membership = it
            invalid = false
        },
        R.string.auth_membership,
        state.busy,
        if (invalid) FieldError.MembershipId else null,
        onDone = submit,
    )
    AuthButton(R.string.auth_apply_context, !state.busy && membership.isNotBlank(), submit)
}

@Composable
internal fun SessionsScreen(
    state: AuthUiState,
    onLoad: (Int) -> Unit,
    onRevoke: (SessionSummary) -> Unit,
    onLogoutAll: () -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var target by remember { mutableStateOf<SessionSummary?>(null) }
    var confirmAll by remember { mutableStateOf(false) }
    val page = state.sessions
    AuthPage(R.string.auth_sessions, state.busy) {
        AuthFailure(state.failure, onLocalPermission)
        if (page != null) {
            if (page.items.isEmpty()) Text(stringResource(R.string.auth_no_sessions))
            for (session in page.items) {
                HorizontalDivider()
                val label = if (session.current) R.string.auth_current_session else R.string.auth_other_session
                Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
                val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
                    .withLocale(androidx.compose.ui.platform.LocalConfiguration.current.locales[0])
                    .withZone(ZoneId.systemDefault())
                Text(stringResource(R.string.auth_session_created, formatter.format(session.createdAt)))
                Text(stringResource(R.string.auth_session_expires, formatter.format(session.expiresAt)))
                AuthTextAction(if (session.current) R.string.auth_logout else R.string.auth_revoke, !state.busy) {
                    target = session
                }
            }
            if (page.page > 1) AuthTextAction(R.string.auth_previous_page, !state.busy) { onLoad(page.page - 1) }
            if (page.page.toLong() * page.pageSize < page.total) {
                AuthTextAction(R.string.auth_next_page, !state.busy) { onLoad(page.page + 1) }
            }
        }
        AuthTextAction(R.string.auth_reload_sessions, !state.busy) { onLoad(page?.page ?: 1) }
        AuthTextAction(R.string.auth_logout_all, !state.busy) { confirmAll = true }
        AuthTextAction(R.string.auth_back_workspace, !state.busy, onBack)
    }
    target?.let { session ->
        val action = if (session.current) R.string.auth_logout else R.string.auth_revoke
        val detail = if (session.current) R.string.auth_confirm_logout else R.string.auth_confirm_revoke
        ConfirmAuthAction(action, detail, { target = null }) {
            target = null
            onRevoke(session)
        }
    }
    if (confirmAll) {
        ConfirmAuthAction(R.string.auth_logout_all, R.string.auth_confirm_logout_all, { confirmAll = false }) {
            confirmAll = false
            onLogoutAll()
        }
    }
}

@Composable
private fun ConfirmAuthAction(@StringRes action: Int, @StringRes detail: Int, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(action)) },
        text = { Text(stringResource(detail)) },
        confirmButton = { TextButton(onConfirm) { Text(stringResource(action)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.auth_cancel)) } },
    )
}
