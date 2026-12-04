package com.example.mobileapp.feature.account

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.auth.AuthViewModel
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun OrganizationDepartmentsScreen(
    id: UUID,
    auth: AuthViewModel,
    canManage: Boolean,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Department?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var saved by remember { mutableStateOf(false) }
    DirectoryPage(
        R.string.organization_departments, R.string.organization_no_departments,
        { auth.departments(id, it) }, onBack, onLocalPermission,
        refreshKey = revision,
        header = {
            if (saved) Text(stringResource(R.string.profile_saved))
            if (canManage) AuthTextAction(R.string.department_create) {
                selected = null
                editing = true
            }
        },
    ) { department ->
        HorizontalDivider()
        Text(department.name, style = MaterialTheme.typography.titleMedium)
        if (canManage) AuthTextAction(R.string.department_edit) {
            selected = department
            editing = true
        }
    }
    if (editing && canManage) {
        val target = selected
        DepartmentEditor(
            target,
            load = { auth.departments(id, it) },
            onSave = { name, parentId ->
                if (target == null) auth.createDepartment(id, name, parentId)
                else auth.updateDepartment(id, target.id, name, parentId, target.version)
            },
            onBack = { editing = false },
            onReload = { changed ->
                editing = false
                saved = changed
                revision++
            },
            onLocalPermission = onLocalPermission,
        )
    }
}

@Composable
private fun DepartmentEditor(
    target: Department?,
    load: suspend (Int) -> AuthResult<AccountPage<Department>>,
    onSave: suspend (String, UUID?) -> AuthResult<Unit>,
    onBack: () -> Unit,
    onReload: (Boolean) -> Unit,
    onLocalPermission: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(target?.name.orEmpty()) }
    var parentId by remember { mutableStateOf(target?.parentId) }
    var parentName by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val stale = failure?.issue == AuthIssue.Conflict
    val trimmed = name.trim()
    val changed = trimmed != target?.name || parentId != target?.parentId
    AlertDialog(
        onDismissRequest = { if (!busy) onBack() },
        title = { Text(stringResource(if (target == null) R.string.department_create else R.string.department_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                AuthTextField(name, { name = it }, R.string.department_name, busy, null)
                val label = parentName ?: stringResource(
                    if (parentId == null) R.string.department_no_parent else R.string.department_current_parent,
                )
                DepartmentSelector(
                    label, !busy, load, onLocalPermission,
                    title = R.string.department_parent,
                    noDepartment = R.string.department_no_parent,
                    excludedId = target?.id,
                ) {
                    parentId = it?.id
                    parentName = it?.name
                }
                if (stale) {
                    Text(stringResource(R.string.department_conflict))
                    AuthTextAction(R.string.department_reload) { onReload(false) }
                } else {
                    AuthFailure(failure, onLocalPermission)
                }
            }
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel, !busy, onBack) },
        confirmButton = {
            AuthTextAction(R.string.profile_save, !busy && !stale && changed && trimmed.length in 1..160) {
                if (busy) return@AuthTextAction
                busy = true
                failure = null
                scope.launch {
                    try {
                        when (val result = onSave(trimmed, parentId)) {
                            is AuthResult.Success -> onReload(true)
                            is AuthResult.Failure -> failure = result
                        }
                    } finally {
                        busy = false
                    }
                }
            }
        },
    )
}
