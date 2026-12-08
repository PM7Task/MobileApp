package com.example.mobileapp.feature.offers

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.canReadOfferTemplates
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.auth.AuthViewModel

internal const val OFFER_TEMPLATES = "offer-templates"
private const val OFFER_TEMPLATE = "offer-template"
private const val OFFER_TEMPLATE_CREATE = "offer-template-create"

internal fun NavGraphBuilder.offerTemplateRoutes(
    navigation: NavController, account: Account, auth: AuthViewModel, onLocalPermission: () -> Unit,
) {
    val context = account.context
    if (!context.canReadOfferTemplates) return
    val canWrite = context.role == UserRole.Admin
    composable(OFFER_TEMPLATES) {
        OfferTemplateCatalog(
            load = { page, search, order -> auth.offerTemplates(account, page, search, order) },
            onOpen = { navigation.navigate("$OFFER_TEMPLATE/$it") { launchSingleTop = true } },
            onCreate = if (canWrite) ({ navigation.navigate(OFFER_TEMPLATE_CREATE) { launchSingleTop = true } }) else null,
            onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
        )
    }
    composable("$OFFER_TEMPLATE/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) OfferTemplateScreen(
            load = { version -> auth.offerTemplate(account, id, version) },
            save = if (canWrite) ({ ref, draft -> auth.saveOfferTemplate(account, ref, draft) }) else null,
            archive = if (canWrite) ({ ref -> auth.archiveOfferTemplate(account, ref) }) else null,
            onCreated = {}, onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
        )
    }
    if (canWrite) composable(OFFER_TEMPLATE_CREATE) {
        OfferTemplateScreen(
            load = null, save = { ref, draft -> auth.saveOfferTemplate(account, ref, draft) }, archive = null,
            onCreated = {
                navigation.popBackStack()
                navigation.navigate("$OFFER_TEMPLATE/$it") { launchSingleTop = true }
            },
            onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
        )
    }
}
