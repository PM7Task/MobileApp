package com.example.mobileapp.feature.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPreferences
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.PreferencesUpdate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.auth.AuthViewModel
import com.example.mobileapp.feature.auth.FieldError
import java.time.ZoneId
import kotlinx.coroutines.launch

@Composable
internal fun AccountPreferencesScreen(auth: AuthViewModel, editable: Boolean, onBack: () -> Unit, onLocalPermission: () -> Unit) {
    val scope = rememberCoroutineScope()
    var revision by remember { mutableIntStateOf(0) }
    val result by produceState<AuthResult<AccountPreferences>?>(null, revision) {
        value = null
        value = auth.preferences()
    }
    var updated by remember { mutableStateOf<AccountPreferences?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val current = updated ?: (result as? AuthResult.Success)?.value
    BackHandler(busy) {}
    AuthPage(R.string.profile_preferences, busy || result == null) {
        AuthFailure(failure ?: (result as? AuthResult.Failure), onLocalPermission)
        if (updated != null && !busy && failure == null) Text(stringResource(R.string.profile_saved))
        if (current != null) {
            PreferencesFields(current, editable, busy) { patch ->
                if (busy) return@PreferencesFields
                busy = true
                failure = null
                scope.launch {
                    try {
                        when (val response = auth.updatePreferences(patch)) {
                            is AuthResult.Success -> updated = response.value
                            is AuthResult.Failure -> failure = response
                        }
                    } finally {
                        busy = false
                    }
                }
            }
        } else if (result is AuthResult.Failure) {
            AuthButton(R.string.auth_retry) { revision++ }
        }
        AuthTextAction(R.string.appearance_back, !busy, onBack)
    }
}

@Composable
private fun PreferencesFields(current: AccountPreferences, editable: Boolean, busy: Boolean, onSave: (PreferencesUpdate) -> Unit) {
    var locale by remember(current) { mutableStateOf(current.locale) }
    var timeZone by remember(current) { mutableStateOf(current.timeZone) }
    var push by remember(current) { mutableStateOf(current.pushEnabled) }
    var email by remember(current) { mutableStateOf(current.emailEnabled) }
    val zones = remember { ZoneId.getAvailableZoneIds() }
    val checkedZone = timeZone.trim()
    val validZone = checkedZone.length in 1..64 && (checkedZone in zones || checkedZone == current.timeZone)
    val enabled = editable && !busy
    val change = PreferencesUpdate(
        locale.takeIf { it != current.locale },
        checkedZone.takeIf { it != current.timeZone },
        push.takeIf { it != current.pushEnabled },
        email.takeIf { it != current.emailEnabled },
    )
    Text(stringResource(R.string.preferences_locale), style = MaterialTheme.typography.titleMedium)
    for ((code, label) in languages) {
        FilterChip(
            selected = locale == code,
            enabled = enabled,
            onClick = { locale = code },
            label = { Text(stringResource(label)) },
        )
    }
    AuthTextField(
        timeZone, { timeZone = it }, R.string.preferences_time_zone,
        busy = !enabled, error = if (validZone) null else FieldError.TimeZone,
    )
    PreferenceToggle(R.string.preferences_push, push, enabled) { push = it }
    PreferenceToggle(R.string.preferences_email, email, enabled) { email = it }
    if (editable) AuthButton(R.string.profile_save, enabled && validZone && !change.isEmpty) { onSave(change) }
}

@Composable
private fun PreferenceToggle(label: Int, checked: Boolean, enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onToggle),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(label), Modifier.weight(1f))
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}

private val languages = listOf("ru" to R.string.language_russian, "kk" to R.string.language_kazakh, "en" to R.string.language_english)
