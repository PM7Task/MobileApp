package com.example.mobileapp.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.AuthContext
import com.example.mobileapp.domain.AuthUser
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.ui.theme.MobileAppTheme
import java.util.UUID

internal class WorkspaceRoles : PreviewParameterProvider<UserRole> {
    override val values = UserRole.entries.asSequence()
}

@Preview(name = "Phone · RU", widthDp = 360, heightDp = 640)
@Preview(name = "Wide · EN · Large text", widthDp = 720, heightDp = 520, locale = "en", fontScale = 1.5f)
@Composable
internal fun WorkspacePreview(@PreviewParameter(WorkspaceRoles::class) role: UserRole) {
    val context = if (role == UserRole.Candidate) {
        AuthContext(null, null, role, emptySet())
    } else {
        AuthContext(UUID(0, 1), UUID(0, 2), role, emptySet())
    }
    MobileAppTheme {
        WorkspaceScreen(Account(AuthUser(UUID(0, 3), "Preview User"), context), AuthUiState(), {}, {}, {}, {}, {})
    }
}
