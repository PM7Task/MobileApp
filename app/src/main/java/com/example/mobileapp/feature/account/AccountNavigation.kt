package com.example.mobileapp.feature.account

import androidx.compose.material3.Text
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountProfile
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.MANAGE_ORGANIZATION
import com.example.mobileapp.domain.LIST_CONSENTS
import com.example.mobileapp.domain.REVOKE_CONSENT
import com.example.mobileapp.domain.READ_ORGANIZATION
import com.example.mobileapp.domain.READ_PREFERENCES
import com.example.mobileapp.domain.UPDATE_PREFERENCES
import com.example.mobileapp.feature.auth.AuthViewModel

internal const val PROFILE = "profile"
internal const val ORGANIZATION = "organization"
private const val DEPARTMENTS = "departments"
private const val MEMBERS = "members"
private const val PREFERENCES = "account-preferences"
private const val CONSENTS = "account-consents"

internal fun activeOrganization(result: AuthResult<AccountProfile>?): AccountProfile? =
    (result as? AuthResult.Success)?.value?.takeIf {
        it.account.context.organizationId != null && READ_ORGANIZATION in it.allowedActions
    }

internal fun NavGraphBuilder.accountRoutes(
    navigation: NavController,
    profileResult: () -> AuthResult<AccountProfile>?,
    onReload: () -> Unit,
    auth: AuthViewModel,
    onLocalPermission: () -> Unit,
) {
    val goBack = { navigation.popBackStack(); Unit }
    composable(PROFILE) {
        AccountProfileScreen(
            profileResult(), onReload, goBack, onLocalPermission,
            onUpdate = auth::updateProfile,
            onUpdateCandidate = auth::updateCandidateDetails,
            onPreferences = { navigation.navigate(PREFERENCES) { launchSingleTop = true } },
            onConsentHistory = { navigation.navigate(CONSENTS) { launchSingleTop = true } },
        )
    }
    composable(PREFERENCES) {
        val actions = (profileResult() as? AuthResult.Success)?.value?.allowedActions.orEmpty()
        if (READ_PREFERENCES in actions) {
            AccountPreferencesScreen(auth, UPDATE_PREFERENCES in actions, goBack, onLocalPermission)
        } else {
            AccountProfileScreen(profileResult(), onReload, goBack, onLocalPermission)
        }
    }
    composable(CONSENTS) {
        val actions = (profileResult() as? AuthResult.Success)?.value?.allowedActions.orEmpty()
        if (LIST_CONSENTS in actions) {
            ConsentHistoryScreen(auth, REVOKE_CONSENT in actions, goBack, onLocalPermission)
        } else {
            AccountProfileScreen(profileResult(), onReload, goBack, onLocalPermission)
        }
    }
    composable(ORGANIZATION) {
        val profile = activeOrganization(profileResult())
        if (profile != null) {
            OrganizationScreen(
                profile, auth,
                { navigation.navigate(DEPARTMENTS) { launchSingleTop = true } },
                { navigation.navigate(MEMBERS) { launchSingleTop = true } },
                goBack, onLocalPermission,
            )
        } else {
            AccountProfileScreen(profileResult(), onReload, goBack, onLocalPermission)
        }
    }
    composable(DEPARTMENTS) {
        val id = activeOrganization(profileResult())?.account?.context?.organizationId
        if (id != null) {
            DirectoryPage(
                R.string.organization_departments, R.string.organization_no_departments,
                { auth.departments(id, it) }, goBack, onLocalPermission,
            ) { Text(it.name) }
        } else {
            AccountProfileScreen(profileResult(), onReload, goBack, onLocalPermission)
        }
    }
    composable(MEMBERS) {
        val profile = activeOrganization(profileResult())?.takeIf { MANAGE_ORGANIZATION in it.allowedActions }
        val id = profile?.account?.context?.organizationId
        if (id != null) {
            OrganizationMembersScreen(id, auth, goBack, onLocalPermission)
        } else {
            AccountProfileScreen(profileResult(), onReload, goBack, onLocalPermission)
        }
    }
}
