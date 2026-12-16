package com.example.mobileapp.feature.offers

import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.mobileapp.R
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.OfferApprovalAction
import com.example.mobileapp.domain.OfferTemplate
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.canReadStaffOffers
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthViewModel
import com.example.mobileapp.feature.onboarding.openOnboarding
import java.util.UUID

private const val LIST = "staff-offers"
private const val DETAIL = "staff-offer"
private const val HISTORY = "staff-offer-history"
private const val EDIT = "staff-offer-edit"
private const val CREATE = "staff-offer-create"
private const val PICK = "staff-offer-template-picker"
private const val TEMPLATE = "staff-offer-template"
private const val TEMPLATE_QUERY = "?templateId={templateId}&version={version}"

internal fun NavController.openStaffOffers(application: UUID) = openOfferRoute("$LIST/$application")

internal fun NavGraphBuilder.staffOfferRoutes(
    navigation: NavController, account: Account, auth: AuthViewModel,
    loadApplication: suspend (UUID) -> AuthResult<StaffApplication>, onLocalPermission: () -> Unit,
) {
    if (!account.context.canReadStaffOffers) return
    val back: () -> Unit = { navigation.popBackStack() }
    val isHr = account.context.role == UserRole.Hr
    composable("$LIST/{application}") { entry ->
        val application = entry.arguments?.getString("application")?.offerUuid()
        if (application != null) OfferRouteLoad(R.string.offers_title, { loadApplication(application) }, back, onLocalPermission) { source ->
            val canCreate = isHr && source.canTransfer
            StaffOfferListScreen(
                load = { page -> auth.staffOffers(account, application, page) },
                onOpen = { navigation.openOfferRoute("$DETAIL/$application/$it") },
                onCreate = if (canCreate) ({ navigation.openOfferRoute("$CREATE/$application") }) else null,
                onTemplate = if (canCreate) ({ navigation.openOfferRoute("$PICK/$application") }) else null,
                onBack = back, onLocalPermission = onLocalPermission,
            )
        }
    }
    composable("$DETAIL/{application}/{id}") { entry ->
        val application = entry.arguments?.getString("application")?.offerUuid()
        val id = entry.arguments?.getString("id")?.offerUuid()
        if (application != null && id != null) StaffOfferDetailScreen(
            load = { auth.staffOffer(account, application, id) },
            onEdit = if (isHr) ({ navigation.openOfferRoute("$EDIT/$application/$id") }) else null,
            onHistory = { navigation.openOfferRoute("$HISTORY/$id") },
            onBack = back, onLocalPermission = onLocalPermission,
            allowed = OfferApprovalAction.entries.filter { it.role == account.context.role }.toSet(),
            change = { offer, action, reason -> auth.changeOfferApproval(account, offer, action, reason) },
            send = if (isHr) ({ offer -> auth.sendOffer(account, offer) }) else null,
            onOnboarding = navigation::openOnboarding,
        )
    }
    composable("$HISTORY/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.offerUuid()
        if (id != null) OfferHistoryScreen(
            load = { page -> auth.offerRevisions(account, id, page) },
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    if (!isHr) return

    composable("$EDIT/{application}/{id}") { entry ->
        val application = entry.arguments?.getString("application")?.offerUuid()
        val id = entry.arguments?.getString("id")?.offerUuid()
        if (application != null && id != null) OfferRouteLoad(
            R.string.offer_edit, { auth.staffOffer(account, application, id) }, back, onLocalPermission,
        ) { source ->
            if (source.canEditDraft) OfferDraftScreen(
                application, template = null, existing = source, create = null,
                update = { existing, changes -> auth.updateStaffOffer(account, existing, changes) },
                onSaved = { back() }, onBack = back, onLocalPermission = onLocalPermission,
            ) else AuthPage(R.string.offer_edit) {
                Text(stringResource(R.string.offer_edit_unavailable))
                AuthTextAction(R.string.appearance_back, onClick = back)
            }
        }
    }
    composable("$PICK/{application}") { entry ->
        val application = entry.arguments?.getString("application")?.offerUuid()
        if (application != null) OfferTemplateCatalog(
            load = { page, search, order -> auth.offerTemplates(account, page, search, order) },
            onOpen = { navigation.openOfferRoute("$TEMPLATE/$application/$it") },
            onCreate = null, onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    composable("$TEMPLATE/{application}/{id}") { entry ->
        val application = entry.arguments?.getString("application")?.offerUuid()
        val id = entry.arguments?.getString("id")?.offerUuid()
        if (application != null && id != null) OfferTemplateScreen(
            load = { version -> auth.offerTemplate(account, id, version) },
            save = null, archive = null, onCreated = {}, onBack = back, onLocalPermission = onLocalPermission,
            onUse = { navigation.openOfferRoute("$CREATE/$application?templateId=${it.ref.id}&version=${it.ref.version}") },
        )
    }
    val arguments = listOf("templateId", "version").map { argument ->
        navArgument(argument) {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        }
    }
    composable("$CREATE/{application}$TEMPLATE_QUERY", arguments = arguments) { entry ->
        val application = entry.arguments?.getString("application")?.offerUuid()
        val rawTemplate = entry.arguments?.getString("templateId")
        val rawVersion = entry.arguments?.getString("version")
        val template = rawTemplate?.offerUuid()
        val version = rawVersion?.toIntOrNull()?.takeIf { it > 0 }
        val manual = rawTemplate == null && rawVersion == null
        if (application != null && (manual || template != null && version != null)) {
            val backToOffers: () -> Unit = { navigation.popBackStack("$LIST/$application", inclusive = false) }
            OfferRouteLoad(R.string.offer_new, load = {
                when (val source = loadApplication(application)) {
                    is AuthResult.Failure -> source
                    is AuthResult.Success -> when {
                        !source.value.canTransfer -> AuthResult.Failure(AuthIssue.Forbidden)
                        manual -> AuthResult.Success<OfferTemplate?>(null)
                        else -> auth.offerTemplate(account, requireNotNull(template), version)
                    }
                }
            }, onBack = back, onLocalPermission = onLocalPermission) { templateData ->
                OfferDraftScreen(
                    application, templateData, existing = null,
                    create = { command, key -> auth.createStaffOffer(account, command, key) },
                    update = null, onSaved = { id ->
                        backToOffers()
                        navigation.openOfferRoute("$DETAIL/$application/$id")
                    }, onBack = back, onLocalPermission = onLocalPermission, onReload = backToOffers,
                )
            }
        }
    }
}

@Composable
private fun <T> OfferRouteLoad(
    @StringRes title: Int, load: suspend () -> AuthResult<T>, onBack: () -> Unit, onLocalPermission: () -> Unit,
    content: @Composable (T) -> Unit,
) {
    var refresh by remember { mutableIntStateOf(0) }
    val result by produceState<AuthResult<T>?>(null, refresh) {
        value = null
        value = load()
    }
    when (val response = result) {
        is AuthResult.Success -> content(response.value)
        else -> AuthPage(title, response == null) {
            if (response is AuthResult.Failure) {
                AuthFailure(response, onLocalPermission)
                AuthTextAction(R.string.auth_retry) { refresh++ }
            }
            AuthTextAction(R.string.appearance_back, onClick = onBack)
        }
    }
}

private fun String.offerUuid(): UUID? = runCatching { parseUuid(this) }.getOrNull()

private fun NavController.openOfferRoute(route: String) = navigate(route) { launchSingleTop = true }
