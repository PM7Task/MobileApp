package com.example.mobileapp.feature.auth

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthField

internal enum class AccountFlow(val title: Int, val action: Int) {
    Invitation(R.string.auth_invite, R.string.auth_accept_invite),
    RequestReset(R.string.auth_reset, R.string.auth_request_reset),
    Reset(R.string.auth_enter_reset_token, R.string.auth_reset_password),
}

@Composable
internal fun AccountRecoveryScreen(
    flow: AccountFlow,
    state: AuthUiState,
    onEdit: (AuthField, String) -> Unit,
    onSubmit: () -> Unit,
    onEnterCode: () -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    AuthPage(flow.title, state.busy) {
        AuthFailure(state.failure, onLocalPermission)
        if (state.completed) {
            Text(stringResource(if (flow == AccountFlow.RequestReset) R.string.auth_reset_sent else R.string.auth_reset_done))
        } else {
            when (flow) {
                AccountFlow.Invitation -> {
                    AuthInput(AuthField.Token, state, R.string.auth_token, onEdit)
                    AuthInput(AuthField.DisplayName, state, R.string.auth_name, onEdit)
                    AuthInput(AuthField.Password, state, R.string.auth_password, onEdit, KeyboardType.Password)
                    Text(stringResource(R.string.auth_invite_password_help))
                }
                AccountFlow.RequestReset -> AuthInput(AuthField.Email, state, R.string.auth_email, onEdit, KeyboardType.Email)
                AccountFlow.Reset -> {
                    AuthInput(AuthField.Token, state, R.string.auth_token, onEdit)
                    AuthInput(AuthField.Password, state, R.string.auth_new_password, onEdit, KeyboardType.Password)
                }
            }
            AuthButton(flow.action, !state.busy, onSubmit)
        }
        if (flow == AccountFlow.RequestReset) {
            AuthTextAction(R.string.auth_enter_reset_token, !state.busy, onEnterCode)
        }
        AuthTextAction(R.string.auth_back_login, !state.busy, onBack)
    }
}
