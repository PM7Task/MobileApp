package com.example.mobileapp.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountNotification
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthTextAction

@Composable
internal fun NotificationInboxScreen(
    load: suspend (Int) -> AuthResult<AccountPage<AccountNotification>>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    action: (AccountNotification) -> (() -> Unit)?,
) {
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    DirectoryPage(
        R.string.notifications_title, R.string.notifications_empty, load, onBack, onLocalPermission,
        refreshKey = refresh, header = { AuthTextAction(R.string.staff_reload) { refresh++ } },
    ) { item ->
        val open = action(item)
        if (open != null) OutlinedCard(open, Modifier.fillMaxWidth()) { NotificationSummary(item) }
        else OutlinedCard(Modifier.fillMaxWidth()) { NotificationSummary(item) }
    }
}

@Composable
private fun NotificationSummary(item: AccountNotification) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(item.title, style = MaterialTheme.typography.titleMedium)
        if (item.readAt == null) Text(stringResource(R.string.notification_unread))
        if (item.body.isNotBlank()) Text(item.body)
        Text(applicationDate(item.createdAt), style = MaterialTheme.typography.bodySmall)
    }
}
