package com.example.mobileapp.feature.messages

import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.MessageRef
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.VacancyParticipant
import com.example.mobileapp.domain.canReadApplicationComments
import com.example.mobileapp.domain.canReadCommunicationTimeline
import com.example.mobileapp.domain.canReadCandidateMessages
import com.example.mobileapp.domain.canReadRecruiterMessages
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.applications.openApplication
import com.example.mobileapp.feature.auth.AuthViewModel
import java.util.UUID

internal const val CANDIDATE_MESSAGES = "my-messages"
private const val APPLICATION_COMMENTS = "application-comments"
private const val RECRUITER_MESSAGES = "recruiter-messages"
private const val COMMUNICATION_TIMELINE = "communication-timeline"
private const val FOLLOW_UP = "message-follow-up"
private const val PICK = "message-template-picker"
private const val TEMPLATE = "message-template-selected"

internal fun NavController.openRecruiterMessages(application: UUID) = messageRoute("$RECRUITER_MESSAGES/$application")

internal fun NavController.openMessageFollowUp(message: MessageRef) =
    messageRoute("$FOLLOW_UP/${message.applicationId}/${message.messageId}")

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
            onFollowUp = { message -> navigation.openMessageFollowUp(MessageRef(message.applicationId, message.id)) },
            chooseTemplate = { navigation.messageRoute("$PICK/$application") },
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    composable("$FOLLOW_UP/{application}/{message}") { entry ->
        val application = entry.arguments?.getString("application")?.asMessageUuid()
        val message = entry.arguments?.getString("message")?.asMessageUuid()
        if (application != null && message != null) {
            val ref = MessageRef(application, message)
            MessageFollowUpScreen(
                load = { auth.messageFollowUp(account, ref) },
                save = { auth.saveMessageFollowUp(account, ref, it) },
                onBack = back, onLocalPermission = onLocalPermission,
            )
        }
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

internal fun NavController.openApplicationComments(application: UUID) = messageRoute("$APPLICATION_COMMENTS/$application")

internal fun NavGraphBuilder.applicationCommentRoutes(
    navigation: NavController,
    account: Account,
    auth: AuthViewModel,
    loadParticipants: (suspend (UUID) -> AuthResult<List<VacancyParticipant>>)?,
    onLocalPermission: () -> Unit,
) {
    if (!account.context.canReadApplicationComments) return
    composable("$APPLICATION_COMMENTS/{application}") { entry ->
        val id = entry.arguments?.getString("application")?.asMessageUuid()
        if (id != null) ApplicationCommentsScreen(
            load = { page, query -> auth.applicationComments(account, id, page, query) },
            loadParticipants = if (loadParticipants == null) null else ({ loadParticipants(id) }),
            create = { draft -> auth.createApplicationComment(account, id, draft) },
            onBack = { navigation.popBackStack() },
            onLocalPermission = onLocalPermission,
        )
    }
}

internal fun NavController.openCommunicationTimeline(application: UUID) =
    messageRoute("$COMMUNICATION_TIMELINE/$application")

internal fun NavGraphBuilder.communicationTimelineRoutes(
    navigation: NavController, account: Account, auth: AuthViewModel, onLocalPermission: () -> Unit,
) {
    if (!account.context.canReadCommunicationTimeline) return
    composable("$COMMUNICATION_TIMELINE/{application}") { entry ->
        val application = entry.arguments?.getString("application")?.asMessageUuid()
        if (application != null) CommunicationTimelineScreen(
            load = { page, order -> auth.communicationTimeline(account, application, page, order) },
            onBack = { navigation.popBackStack() },
            onLocalPermission = onLocalPermission,
            onFollowUp = if (account.context.canReadRecruiterMessages) {
                { message -> navigation.openMessageFollowUp(MessageRef(application, message)) }
            } else null,
        )
    }
}

private fun String.asMessageUuid(): UUID? = runCatching { parseUuid(this) }.getOrNull()

private fun NavController.messageRoute(route: String) = navigate(route) { launchSingleTop = true }
