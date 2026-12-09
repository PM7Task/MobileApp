package com.example.mobileapp.feature.account

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AccountProfile
import com.example.mobileapp.domain.CandidateDetails
import com.example.mobileapp.domain.UPDATE_CANDIDATE_DETAILS
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.INVITE_STAFF
import com.example.mobileapp.domain.MANAGE_ORGANIZATION
import com.example.mobileapp.domain.Organization
import com.example.mobileapp.domain.READ_PREFERENCES
import com.example.mobileapp.domain.LIST_CONSENTS
import com.example.mobileapp.domain.UPDATE_PROFILE
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.auth.AuthViewModel
import com.example.mobileapp.feature.auth.FieldError
import com.example.mobileapp.feature.auth.validEmail
import com.example.mobileapp.feature.auth.workspaceTitle
import kotlinx.coroutines.launch

@Composable
internal fun AccountProfileScreen(
    profile: AuthResult<AccountProfile>?,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    onUpdate: (suspend (String) -> AuthResult<AccountProfile>)? = null,
    onPreferences: (() -> Unit)? = null,
    onConsentHistory: (() -> Unit)? = null,
    onUpdateCandidate: (suspend (CandidateDetails) -> AuthResult<AccountProfile>)? = null,
    onResumes: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    BackHandler(saving) {}
    AuthPage(R.string.account_profile, busy = profile == null || saving) {
        when (profile) {
            is AuthResult.Success -> {
                val account = profile.value.account
                Text(account.user.displayName, style = MaterialTheme.typography.titleLarge)
                Text(stringResource(workspaceTitle(account.context.role)))
                if (account.context.organizationId == null) Text(stringResource(R.string.auth_personal_context))
                AuthFailure(failure, onLocalPermission)
                if (saved) Text(stringResource(R.string.profile_saved))
                if (UPDATE_PROFILE in profile.value.allowedActions && onUpdate != null) {
                    if (editing) {
                        val name = draft.trim()
                        AuthTextField(draft, { draft = it }, R.string.auth_name, saving, null)
                        AuthButton(R.string.profile_save, !saving && name != account.user.displayName && name.length in 1..160) {
                            if (saving) return@AuthButton
                            saving = true
                            failure = null
                            scope.launch {
                                try {
                                    when (val response = onUpdate(name)) {
                                        is AuthResult.Success -> {
                                            editing = false
                                            saved = true
                                            onRetry()
                                        }
                                        is AuthResult.Failure -> failure = response
                                    }
                                } finally {
                                    saving = false
                                }
                            }
                        }
                        AuthTextAction(R.string.auth_cancel, !saving) {
                            editing = false
                            failure = null
                        }
                    } else {
                        AuthTextAction(R.string.profile_edit_name) {
                            draft = account.user.displayName
                            editing = true
                            saved = false
                        }
                    }
                }
                val candidateDetails = profile.value.candidateDetails
                if (candidateDetails != null && onUpdateCandidate != null && UPDATE_CANDIDATE_DETAILS in profile.value.allowedActions) {
                    CandidateDetailsSection(candidateDetails, !saving && !editing, onUpdateCandidate, onRetry, onLocalPermission)
                }
                onResumes?.let { AuthButton(R.string.resumes_title, !saving, it) }
                if (READ_PREFERENCES in profile.value.allowedActions && onPreferences != null) {
                    AuthButton(R.string.profile_preferences, !saving, onPreferences)
                }
                if (LIST_CONSENTS in profile.value.allowedActions && onConsentHistory != null) {
                    AuthButton(R.string.consent_history, !saving, onConsentHistory)
                }
            }
            is AuthResult.Failure -> {
                AuthFailure(profile, onLocalPermission)
                AuthButton(R.string.auth_retry, onClick = onRetry)
            }
            null -> Unit
        }
        AuthTextAction(R.string.auth_back_workspace, !saving, onBack)
    }
}

@Composable
internal fun <T> DirectoryPage(
    @StringRes title: Int,
    @StringRes empty: Int,
    load: suspend (Int) -> AuthResult<AccountPage<T>>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    refreshKey: Int = 0,
    header: @Composable () -> Unit = {},
    @StringRes backLabel: Int = R.string.auth_back_workspace,
    row: @Composable (T) -> Unit,
) {
    var requestedPage by remember { mutableIntStateOf(1) }
    var reload by remember { mutableIntStateOf(0) }
    val result by produceState<AuthResult<AccountPage<T>>?>(null, requestedPage, reload, refreshKey) {
        value = null
        value = load(requestedPage)
    }
    AuthPage(title, result == null) {
        header()
        when (val state = result) {
            is AuthResult.Success -> {
                val page = state.value
                if (page.items.isEmpty()) Text(stringResource(empty))
                page.items.forEach { row(it) }
                DirectoryPagination(page, onPage = { requestedPage = it })
            }
            is AuthResult.Failure -> {
                AuthFailure(state, onLocalPermission)
                AuthButton(R.string.auth_retry) { reload++ }
            }
            null -> Unit
        }
        AuthTextAction(backLabel, onClick = onBack)
    }
}

@Composable
internal fun DirectoryPagination(page: AccountPage<*>, enabled: Boolean = true, onPage: (Int) -> Unit) {
    if (page.page > 1) AuthTextAction(R.string.auth_previous_page, enabled) { onPage(page.page - 1) }
    if (page.hasMore) AuthTextAction(R.string.auth_next_page, enabled) { onPage(page.page + 1) }
}

@Composable
internal fun OrganizationScreen(
    profile: AccountProfile,
    auth: AuthViewModel,
    onDepartments: () -> Unit,
    onMembers: () -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val id = checkNotNull(profile.account.context.organizationId)
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    val result by produceState<AuthResult<Organization>?>(null, reload) {
        value = null
        value = auth.organization(id)
    }
    var updated by remember(result) { mutableStateOf<Organization?>(null) }
    val organization = updated ?: (result as? AuthResult.Success)?.value
    var saving by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val managed = MANAGE_ORGANIZATION in profile.allowedActions
    val canInvite = INVITE_STAFF in profile.allowedActions
    BackHandler(saving) {}
    AuthPage(R.string.account_organization, result == null || saving) {
        AuthFailure(failure ?: result as? AuthResult.Failure, onLocalPermission)
        if (organization != null) {
            Text(organization.name, style = MaterialTheme.typography.titleLarge)
            AuthButton(R.string.organization_departments, !saving, onDepartments)
            if (managed) AuthButton(R.string.organization_members, !saving, onMembers)
            if (managed && !editing) {
                AuthTextAction(R.string.organization_rename, !saving) {
                    draft = organization.name
                    editing = true
                    failure = null
                }
            }
            if (editing) {
                AuthTextField(draft, { draft = it }, R.string.organization_name, saving, null)
                val name = draft.trim()
                AuthButton(R.string.organization_save, !saving && name != organization.name && name.length in 1..200) {
                    if (saving) return@AuthButton
                    saving = true
                    failure = null
                    scope.launch {
                        try {
                            when (val response = auth.renameOrganization(id, name, organization.version)) {
                                is AuthResult.Success -> {
                                    updated = response.value
                                    editing = false
                                }
                                is AuthResult.Failure -> failure = response
                            }
                        } finally {
                            saving = false
                        }
                    }
                }
                AuthTextAction(R.string.auth_cancel, !saving) { editing = false }
            }
            if (canInvite) {
                InviteStaffPanel(auth, id, saving, onLocalPermission)
            }
        }
        AuthTextAction(R.string.auth_retry, !saving) {
            editing = false
            failure = null
            reload++
        }
        AuthTextAction(R.string.auth_back_workspace, !saving, onBack)
    }
}

@Composable
private fun InviteStaffPanel(auth: AuthViewModel, id: java.util.UUID, blocked: Boolean, onLocalPermission: () -> Unit) {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf<UserRole?>(null) }
    var sending by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<AuthResult<Unit>?>(null) }
    val busy = blocked || sending
    Text(stringResource(R.string.organization_invite), style = MaterialTheme.typography.titleMedium)
    AuthTextField(email, { email = it; outcome = null }, R.string.auth_email, busy, null, KeyboardType.Email)
    for (option in listOf(UserRole.Hr, UserRole.HiringManager, UserRole.Interviewer)) {
        val label = stringResource(workspaceTitle(option))
        FilterChip(
            selected = role == option,
            enabled = !busy,
            onClick = { role = option; outcome = null },
            label = { Text(label) },
        )
    }
    AuthFailure(outcome as? AuthResult.Failure, onLocalPermission)
    if (outcome is AuthResult.Success) Text(stringResource(R.string.organization_invited))
    AuthButton(R.string.organization_send_invite, !busy && validEmail(email) && role != null) {
        val selected = role ?: return@AuthButton
        if (sending) return@AuthButton
        sending = true
        outcome = null
        scope.launch {
            try {
                outcome = auth.inviteStaff(id, email.trim(), selected)
                if (outcome is AuthResult.Success) {
                    email = ""
                    role = null
                }
            } finally {
                sending = false
            }
        }
    }
}
