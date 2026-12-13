package com.example.mobileapp.feature.messages

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.canReadMessageTemplates
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.auth.AuthViewModel

internal const val MESSAGE_TEMPLATES = "message-templates"
private const val MESSAGE_TEMPLATE = "message-template"
private const val MESSAGE_TEMPLATE_CREATE = "message-template-create"

internal fun NavGraphBuilder.messageTemplateRoutes(
    navigation: NavController, account: Account, auth: AuthViewModel, onLocalPermission: () -> Unit,
) {
    val context = account.context
    if (!context.canReadMessageTemplates) return
    val canWrite = context.role == UserRole.Admin
    composable(MESSAGE_TEMPLATES) {
        MessageTemplateCatalog(
            load = { page, search, order -> auth.messageTemplates(account, page, search, order) },
            onOpen = { navigation.navigate("$MESSAGE_TEMPLATE/$it") { launchSingleTop = true } },
            onCreate = if (canWrite) ({ navigation.navigate(MESSAGE_TEMPLATE_CREATE) { launchSingleTop = true } }) else null,
            onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
        )
    }
    composable("$MESSAGE_TEMPLATE/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) MessageTemplateScreen(
            load = { version -> auth.messageTemplate(account, id, version) },
            save = if (canWrite) ({ ref, draft -> auth.saveMessageTemplate(account, ref, draft) }) else null,
            archive = if (canWrite) ({ ref -> auth.archiveMessageTemplate(account, ref) }) else null,
            onCreated = {}, onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
        )
    }
    if (canWrite) composable(MESSAGE_TEMPLATE_CREATE) {
        MessageTemplateScreen(
            load = null, save = { ref, draft -> auth.saveMessageTemplate(account, ref, draft) }, archive = null,
            onCreated = {
                navigation.popBackStack()
                navigation.navigate("$MESSAGE_TEMPLATE/$it") { launchSingleTop = true }
            },
            onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
        )
    }
}
