package com.example.mobileapp.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AccountTask
import com.example.mobileapp.domain.AccountTaskKind
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthTextAction

@Composable
internal fun TaskFeedScreen(
    load: suspend (Int, Boolean) -> AuthResult<AccountPage<AccountTask>>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    action: (AccountTask) -> (() -> Unit)?,
) {
    var overdueOnly by rememberSaveable { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }

    key(overdueOnly) {
        DirectoryPage(
            R.string.tasks_title, if (overdueOnly) R.string.tasks_no_overdue else R.string.tasks_empty,
            { page -> load(page, overdueOnly) }, onBack, onLocalPermission,
            refreshKey = refresh, backLabel = R.string.appearance_back,
            header = {
                FilterChip(overdueOnly, { overdueOnly = !overdueOnly },
                    { Text(stringResource(R.string.tasks_overdue_filter)) })
                AuthTextAction(R.string.staff_reload) { refresh++ }
            },
        ) { task ->
            val open = action(task)
            if (open != null) OutlinedCard(open, Modifier.fillMaxWidth()) { TaskSummary(task) }
            else OutlinedCard(Modifier.fillMaxWidth()) { TaskSummary(task) }
        }
    }
}

@Composable
private fun TaskSummary(task: AccountTask) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(taskTitle(task.kind)), style = MaterialTheme.typography.titleMedium)
        val due = task.dueAt
        if (due != null) {
            Text(
                stringResource(if (task.overdue) R.string.tasks_overdue_since else R.string.tasks_due, applicationDate(due)),
                color = if (task.overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        } else Text(stringResource(R.string.tasks_updated, applicationDate(task.updatedAt)))
    }
}

private fun taskTitle(kind: AccountTaskKind?) = when (kind) {
    AccountTaskKind.CompleteResume -> R.string.tasks_complete_resume
    AccountTaskKind.SubmitVacancy -> R.string.tasks_submit_vacancy
    AccountTaskKind.PublishVacancy -> R.string.tasks_publish_vacancy
    AccountTaskKind.FollowUpMessage -> R.string.tasks_follow_up_message
    AccountTaskKind.ReviewApplication -> R.string.tasks_review_application
    AccountTaskKind.ApproveVacancy -> R.string.tasks_approve_vacancy
    AccountTaskKind.DecideApplication -> R.string.tasks_decide_application
    AccountTaskKind.PrepareInterview -> R.string.tasks_prepare_interview
    AccountTaskKind.CreateDepartment -> R.string.tasks_create_department
    null -> R.string.tasks_generic
}
