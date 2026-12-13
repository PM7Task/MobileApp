package com.example.mobileapp.feature.messages

import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.canReadCandidateMessages
import com.example.mobileapp.domain.canReadRecruiterMessages
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.applications.openApplication
import com.example.mobileapp.feature.auth.AuthViewModel
import java.util.UUID

internal const val CANDIDATE_MESSAGES = "my-messages"
private const val RECRUITER_MESSAGES = "recruiter-messages"
private const val PICK = "message-template-picker"
private const val TEMPLATE = "message-template-selected"

internal fun NavController.openRecruiterMessages(application: UUID) = messageRoute("$RECRUITER_MESSAGES/$application")

internal fun NavGraphBuilder.applicationMessageRoutes(
    navigation: NavController, account: Account, auth: AuthViewModel, canOpenApplication: Boolean, onLocalPermission: () -> Unit,
) {
    val back: () -> Unit = { navigation.popBackStack() }
    if (account.context.canReadCandidateMessages) composable(CANDIDATE_MESSAGES) {
        ApplicationMessagesScreen(
            account.context, { page, query -> auth.applicationMessages(account, null, page, query) },
            reply = { message, body -> auth.replyToMessage(account, message, body) },
            delivery = { id -> auth.messageDelivery(account, id) },
            onApplication = if (canOpenApplication) navigation::openApplication else null,
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    if (!account.context.canReadRecruiterMessages) return
    composable("$RECRUITER_MESSAGES/{application}") { entry ->
        val application = entry.arguments?.getString("application")?.asMessageUuid()
        if (application != null) ApplicationMessagesScreen(
            account.context, { page, query -> auth.applicationMessages(account, application, page, query) },
            send = { draft -> auth.sendApplicationMessage(account, application, draft) },
            reply = { message, body -> auth.replyToMessage(account, message, body) },
            delivery = { id -> auth.messageDelivery(account, id) },
            chooseTemplate = { navigation.messageRoute("$PICK/$application") },
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    composable("$PICK/{application}") { entry ->
        val application = entry.arguments?.getString("application")?.asMessageUuid()
        if (application != null) MessageTemplateCatalog(
            load = { page, search, order -> auth.messageTemplates(account, page, search, order) },
            onOpen = { navigation.messageRoute("$TEMPLATE/$application/$it") },
            onCreate = null, onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    composable("$TEMPLATE/{application}/{id}") { entry ->
        val application = entry.arguments?.getString("application")?.asMessageUuid()
        val id = entry.arguments?.getString("id")?.asMessageUuid()
        if (application != null && id != null) MessageTemplateScreen(
            load = { version -> auth.messageTemplate(account, id, version) },
            save = null, archive = null, onCreated = {}, onBack = back, onLocalPermission = onLocalPermission,
            onUse = { template ->
                val parent = navigation.getBackStackEntry("$RECRUITER_MESSAGES/$application")
                ViewModelProvider(parent)[ApplicationMessagesViewModel::class.java].edit(MessageEditor(template = template))
                navigation.popBackStack("$RECRUITER_MESSAGES/$application", inclusive = false)
            },
        )
    }
}

private fun String.asMessageUuid(): UUID? = runCatching { parseUuid(this) }.getOrNull()

private fun NavController.messageRoute(route: String) = navigate(route) { launchSingleTop = true }
