package com.example.mobileapp.feature.account

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Department
import com.example.mobileapp.domain.OrganizationMember
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.delegatableRoles
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthViewModel
import com.example.mobileapp.feature.auth.workspaceTitle
import java.util.UUID
import kotlinx.coroutines.launch

private enum class MembershipAction(val label: Int) {
    Assign(R.string.membership_add), Edit(R.string.membership_edit), Revoke(R.string.membership_revoke),
}

@Composable
internal fun OrganizationMembersScreen(
    organizationId: UUID,
    auth: AuthViewModel,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    onTransferToRecruiter: ((UUID) -> Unit)? = null,
) {
    var memberAction by remember { mutableStateOf<Pair<OrganizationMember, MembershipAction>?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var saved by remember { mutableStateOf(false) }
    DirectoryPage(
        R.string.organization_members, R.string.organization_no_members,
        { auth.organizationMembers(organizationId, it) }, onBack, onLocalPermission, refreshKey = revision,
        header = {
            if (saved) Text(stringResource(R.string.membership_saved))
        },
    ) { member ->
        HorizontalDivider()
        Text(stringResource(R.string.organization_member_label, member.displayName, stringResource(workspaceTitle(member.role))))
        // Servers predating versioned memberships still return a usable read-only directory.
        if (member.version != null) {
            if (member.role == UserRole.Hr && onTransferToRecruiter != null) {
                SelectionContainer { Text(stringResource(R.string.staff_recruiter_reference, member.id.toString())) }
                AuthTextAction(R.string.staff_transfer) { onTransferToRecruiter(member.id) }
            }
            AuthTextAction(R.string.membership_add) { memberAction = member to MembershipAction.Assign }
            if (member.role in delegatableRoles) {
                AuthTextAction(R.string.membership_edit) { memberAction = member to MembershipAction.Edit }
                AuthTextAction(R.string.membership_revoke) { memberAction = member to MembershipAction.Revoke }
            }
        }
    }
    memberAction?.let { (member, action) ->
        MembershipDialog(
            member, action,
            loadDepartments = { auth.departments(organizationId, it) },
            onSubmit = { role, departmentId ->
                when (action) {
                    MembershipAction.Assign -> auth.createMembership(organizationId, member.userId, role, departmentId)
                    MembershipAction.Edit -> auth.updateMembership(organizationId, member.id, role, departmentId, checkNotNull(member.version))
                    MembershipAction.Revoke -> auth.revokeMembership(organizationId, member.id)
                }
            },
            onClose = { memberAction = null },
            onReload = { wasSaved ->
                memberAction = null
                saved = wasSaved
                revision++
            },
            onLocalPermission = onLocalPermission,
        )
    }
}

@Composable
private fun MembershipDialog(
    member: OrganizationMember,
    action: MembershipAction,
    loadDepartments: suspend (Int) -> AuthResult<AccountPage<Department>>,
    onSubmit: suspend (UserRole, UUID?) -> AuthResult<Unit>,
    onClose: () -> Unit,
    onReload: (Boolean) -> Unit,
    onLocalPermission: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var role by remember { mutableStateOf(member.role) }
    var departmentId by remember { mutableStateOf(member.departmentId.takeIf { action == MembershipAction.Edit }) }
    var departmentName by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val stale = failure?.issue == AuthIssue.Conflict || failure?.issue == AuthIssue.NotFound
    val canSubmit = when (action) {
        MembershipAction.Assign -> role in delegatableRoles && role != member.role
        MembershipAction.Edit -> role != member.role || departmentId != member.departmentId
        MembershipAction.Revoke -> true
    }
    AlertDialog(
        onDismissRequest = { if (!working) onClose() },
        title = { Text(stringResource(action.label)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(member.displayName)
                if (action == MembershipAction.Revoke) {
                    Text(stringResource(R.string.membership_revoke_confirm))
                } else {
                    for (option in delegatableRoles) {
                        FilterChip(
                            selected = role == option,
                            enabled = !working && (action != MembershipAction.Assign || option != member.role),
                            onClick = { role = option },
                            label = { Text(stringResource(workspaceTitle(option))) },
                        )
                    }
                    val scopeName = departmentName ?: stringResource(
                        if (departmentId == null) R.string.membership_all_departments else R.string.membership_existing_department,
                    )
                    DepartmentSelector(scopeName, !working, loadDepartments, onLocalPermission) {
                        departmentId = it?.id
                        departmentName = it?.name
                    }
                }
                if (stale) {
                    Text(stringResource(R.string.membership_conflict))
                    AuthTextAction(R.string.membership_reload) { onReload(false) }
                } else {
                    AuthFailure(failure, onLocalPermission)
                }
            }
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel, !working, onClose) },
        confirmButton = {
            AuthTextAction(
                if (action == MembershipAction.Revoke) action.label else R.string.membership_save,
                enabled = !working && !stale && canSubmit,
            ) {
                if (working) return@AuthTextAction
                working = true
                failure = null
                scope.launch {
                    try {
                        when (val result = onSubmit(role, departmentId)) {
                            is AuthResult.Success -> onReload(true)
                            is AuthResult.Failure -> failure = result
                        }
                    } finally {
                        working = false
                    }
                }
            }
        },
    )
}

@Composable
internal fun DepartmentSelector(
    selected: String,
    enabled: Boolean,
    load: suspend (Int) -> AuthResult<AccountPage<Department>>,
    onLocalPermission: () -> Unit,
    @StringRes title: Int = R.string.membership_scope,
    @StringRes noDepartment: Int = R.string.membership_all_departments,
    excludedId: UUID? = null,
    onSelected: (Department?) -> Unit,
) {
    var choosing by remember { mutableStateOf(false) }
    Text(stringResource(title))
    Box {
        TextButton(onClick = { choosing = true }, enabled = enabled) { Text(selected) }
        if (choosing) {
            var page by remember { mutableIntStateOf(1) }
            var reload by remember { mutableIntStateOf(0) }
            val options by produceState<AuthResult<AccountPage<Department>>?>(null, page, reload) {
                value = null
                value = load(page)
            }
            DropdownMenu(expanded = true, onDismissRequest = { choosing = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(noDepartment)) },
                    onClick = { onSelected(null); choosing = false },
                )
                when (val result = options) {
                    is AuthResult.Success -> {
                        for (item in result.value.items.filterNot { it.id == excludedId }) {
                            DropdownMenuItem(text = { Text(item.name) }, onClick = { onSelected(item); choosing = false })
                        }
                        DirectoryPagination(result.value) { page = it }
                    }
                    is AuthResult.Failure -> {
                        AuthFailure(result, onLocalPermission)
                        AuthTextAction(R.string.auth_retry) { reload++ }
                    }
                    null -> Text(stringResource(R.string.auth_restoring))
                }
            }
        }
    }
}
