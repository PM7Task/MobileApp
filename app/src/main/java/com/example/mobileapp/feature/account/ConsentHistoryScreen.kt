package com.example.mobileapp.feature.account

import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Consent
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthViewModel
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.launch

@Composable
internal fun ConsentHistoryScreen(auth: AuthViewModel, canRevoke: Boolean, onBack: () -> Unit, onLocalPermission: () -> Unit) {
    var revision by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Consent?>(null) }
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale).withZone(ZoneId.systemDefault())
    }
    DirectoryPage(
        R.string.consent_history, R.string.consent_empty, auth::consents, onBack, onLocalPermission,
        refreshKey = revision,
    ) { consent ->
        HorizontalDivider()
        Text(consentPurpose(consent), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.consent_version, consent.policyVersion))
        Text(stringResource(R.string.consent_granted, formatter.format(consent.grantedAt)))
        val revokedAt = consent.revokedAt
        if (revokedAt != null) {
            Text(stringResource(R.string.consent_revoked, formatter.format(revokedAt)))
        } else if (canRevoke) {
            AuthTextAction(R.string.consent_revoke) { selected = consent }
        }
    }
    selected?.let { consent ->
        RevokeConsentDialog(
            consent,
            onRevoke = { auth.revokeConsent(consent.id) },
            onClose = { selected = null },
            onSuccess = {
                revision++
                selected = null
            },
            onLocalPermission = onLocalPermission,
        )
    }
}

@Composable
private fun RevokeConsentDialog(
    consent: Consent,
    onRevoke: suspend () -> AuthResult<Unit>,
    onClose: () -> Unit,
    onSuccess: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text(stringResource(R.string.consent_revoke)) },
        text = {
            Column {
                Text(stringResource(R.string.consent_confirm_revoke, consentPurpose(consent)))
                AuthFailure(failure, onLocalPermission)
            }
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel, !busy, onClose) },
        confirmButton = {
            AuthTextAction(R.string.consent_revoke, !busy) {
                if (busy) return@AuthTextAction
                busy = true
                failure = null
                scope.launch {
                    try {
                        when (val result = onRevoke()) {
                            is AuthResult.Success -> onSuccess()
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

@Composable
private fun consentPurpose(consent: Consent): String =
    if (consent.purpose == "recruitment") stringResource(R.string.consent_recruitment) else consent.purpose
