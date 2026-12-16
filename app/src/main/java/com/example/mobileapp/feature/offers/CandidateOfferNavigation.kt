package com.example.mobileapp.feature.offers

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.mobileapp.R
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.CandidateOfferOrder
import com.example.mobileapp.domain.CandidateOfferQuery
import com.example.mobileapp.domain.OfferStatus
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.OfferDecision
import com.example.mobileapp.domain.OfferResponseInput
import com.example.mobileapp.domain.OfferResponseReceipt
import com.example.mobileapp.domain.MAX_OFFER_RETURN_REASON
import com.example.mobileapp.domain.CandidateOffer
import com.example.mobileapp.domain.canReadCandidateOffers
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.applications.openApplication
import com.example.mobileapp.feature.onboarding.openOnboarding
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthViewModel
import com.example.mobileapp.feature.vacancies.ListingCard
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.UUID

private const val LIST = "candidate-offers"
private const val DETAIL = "candidate-offer"

internal fun NavController.openCandidateOffers(application: UUID? = null) =
    navigate(if (application == null) LIST else "$LIST?applicationId=$application") { launchSingleTop = true }

internal fun NavGraphBuilder.candidateOfferRoutes(
    navigation: NavController, account: Account, auth: AuthViewModel, canOpenApplication: Boolean,
    onLocalPermission: () -> Unit,
) {
    if (!account.context.canReadCandidateOffers) return
    val back: () -> Unit = { navigation.popBackStack() }
    composable("$LIST?applicationId={applicationId}", listOf(navArgument("applicationId") {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    })) { entry ->
        val raw = entry.arguments?.getString("applicationId")
        val application = raw?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (raw == null || application != null) CandidateOffersScreen(
            load = { page, query -> auth.candidateOffers(account, page, application, query) },
            onOffer = { navigation.navigate("$DETAIL/$it") { launchSingleTop = true } },
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    composable("$DETAIL/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) CandidateOfferDetailScreen(
            load = { auth.candidateOffer(account, id) },
            send = { source, input, key -> auth.respondToOffer(account, source, input, key) },
            onApplication = if (canOpenApplication) navigation::openApplication else null,
            onOnboarding = navigation::openOnboarding,
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
}

@Composable
internal fun CandidateOffersScreen(
    load: suspend (Int, CandidateOfferQuery) -> AuthResult<AccountPage<CandidateOffer>>,
    onOffer: (UUID) -> Unit, onBack: () -> Unit, onLocalPermission: () -> Unit,
) {
    var status by rememberSaveable { mutableStateOf<OfferStatus?>(null) }
    var order by rememberSaveable { mutableStateOf(CandidateOfferOrder.Recent) }
    val query = CandidateOfferQuery(status, order)
    OfferPageList(
        R.string.my_offers, { page -> load(page, query) }, onBack, onLocalPermission, criteria = query,
        controls = {
            StaffPicker(R.string.candidate_offer_status, status, listOf(null, OfferStatus.Sent, OfferStatus.Accepted, OfferStatus.Declined, OfferStatus.Expired, OfferStatus.Withdrawn),
                { it?.let(::offerStatusLabel) ?: R.string.candidate_offer_all_status }) { status = it }
            StaffPicker(R.string.vacancies_order, order, CandidateOfferOrder.entries,
                { if (it == CandidateOfferOrder.Recent) R.string.vacancies_recent else R.string.vacancies_oldest }) { order = it }
        },
    ) { offer ->
        ListingCard(
            stringResource(offerStatusLabel(offer.status)),
            stringResource(R.string.offer_template_compensation_value, offer.terms.compensationMinor, offer.terms.currency),
            { onOffer(offer.id) },
        ) {
            OfferDates(offer.startDate.toString(), offer.expiresAt)
            OfferSentAt(offer.sentAt)
        }
    }
}

@Composable
internal fun CandidateOfferDetailScreen(
    load: suspend () -> AuthResult<CandidateOffer>, onApplication: ((UUID) -> Unit)?,
    onBack: () -> Unit, onLocalPermission: () -> Unit,
    send: (suspend (CandidateOffer, OfferResponseInput, UUID) -> AuthResult<OfferResponseReceipt>)? = null,
    onOnboarding: (() -> Unit)? = null,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[CandidateOfferViewModel::class.java] }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh(load) }
    BackHandler(model.busy) {}
    val offer = model.offer
    AuthPage(R.string.offer_detail, model.busy) {
        when (model.failure?.issue) {
            AuthIssue.Conflict, AuthIssue.InvalidVacancyTransition ->
                Text(stringResource(R.string.offer_response_conflict))
            else -> AuthFailure(model.failure, onLocalPermission)
        }
        if (offer != null) {
            Text(stringResource(offerStatusLabel(offer.status)), style = MaterialTheme.typography.titleMedium)
            OfferDates(offer.startDate.toString(), offer.expiresAt)
            OfferSentAt(offer.sentAt)
            OfferTermsDetails(offer.terms)
            model.receipt?.takeIf { it.status == offer.status }?.let {
                if (it.onboardingId != null) Text(stringResource(R.string.offer_onboarding_planned))
                it.reason?.let { reason -> Text(reason) }
            }
            if (offer.status == OfferStatus.Accepted && onOnboarding != null) {
                AuthTextAction(R.string.onboarding_title, !model.busy, onOnboarding)
            }
            onApplication?.let { open -> AuthTextAction(R.string.offer_open_application, !model.busy) { open(offer.applicationId) } }
            AuthTextAction(R.string.staff_reload, !model.busy) { model.refresh(load) }
        } else if (model.failure != null) AuthTextAction(R.string.auth_retry, !model.busy) { model.refresh(load) }
        if (send != null && model.canRetry) {
            Text(stringResource(R.string.offer_response_retry))
            AuthButton(R.string.offer_response_retry_action, !model.busy) { model.respond(send, load) }
        } else if (send != null && offer?.canRespond == true) {
            AuthButton(R.string.offer_accept, !model.busy) { model.select(OfferDecision.Accept) }
            AuthTextAction(R.string.offer_decline, !model.busy) { model.select(OfferDecision.Decline) }
        }
        AuthTextAction(R.string.appearance_back, !model.busy, onBack)
    }
    val choice = model.choice
    if (choice != null && offer != null && send != null) AlertDialog(
        onDismissRequest = { model.select(null) },
        title = { Text(stringResource(if (choice == OfferDecision.Accept) R.string.offer_accept else R.string.offer_decline)) },
        text = {
            if (choice == OfferDecision.Decline) AuthTextField(model.reason, { model.reason = it.take(MAX_OFFER_RETURN_REASON) },
                R.string.offer_decline_reason, model.busy, null)
            else Text(stringResource(R.string.offer_approval_confirm_revision, offer.revision))
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel) { model.select(null) } },
        confirmButton = {
            AuthTextAction(R.string.staff_confirm, !model.busy && OfferResponseInput(choice, model.reason).valid) {
                model.respond(send, load)
            }
        },
    )
}
