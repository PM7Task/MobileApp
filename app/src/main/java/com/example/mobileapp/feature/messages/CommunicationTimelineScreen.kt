package com.example.mobileapp.feature.messages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CommunicationEvent
import com.example.mobileapp.domain.CommunicationEventKind
import com.example.mobileapp.domain.CommunicationOrder
import com.example.mobileapp.feature.account.DirectoryPage
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.UUID

@Composable
internal fun CommunicationTimelineScreen(
    load: suspend (Int, CommunicationOrder) -> AuthResult<AccountPage<CommunicationEvent>>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    onFollowUp: ((UUID) -> Unit)? = null,
) {
    var order by rememberSaveable { mutableStateOf(CommunicationOrder.Recent) }
    var revision by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { revision++ }
    val selectedOrder = order
    key(selectedOrder) {
        DirectoryPage(
            R.string.communication_timeline, R.string.communication_timeline_empty,
            { page -> load(page, selectedOrder) }, onBack, onLocalPermission,
            refreshKey = revision, backLabel = R.string.appearance_back,
            header = {
                StaffPicker(R.string.vacancies_order, selectedOrder, CommunicationOrder.entries,
                    { if (it == CommunicationOrder.Recent) R.string.vacancies_recent else R.string.vacancies_oldest },
                    onSelected = { order = it })
                AuthTextAction(R.string.staff_reload) { revision++ }
            },
        ) { event ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(event.kind.label))
                    Text(applicationDate(event.occurredAt))
                    event.version?.let { version ->
                        Text(stringResource(R.string.templates_version, version))
                        onFollowUp?.let { open -> AuthTextAction(R.string.tasks_follow_up_message) { open(event.resourceId) } }
                    }
                }
            }
        }
    }
}

private val CommunicationEventKind.label: Int
    get() = when (this) {
        CommunicationEventKind.MessageSent -> R.string.communication_message_sent
        CommunicationEventKind.MessageReplied -> R.string.communication_message_replied
        CommunicationEventKind.CommentAdded -> R.string.communication_comment_added
        CommunicationEventKind.FollowUpScheduled -> R.string.communication_follow_up_scheduled
        CommunicationEventKind.FollowUpRescheduled -> R.string.communication_follow_up_rescheduled
        CommunicationEventKind.FollowUpCompleted -> R.string.communication_follow_up_completed
    }
