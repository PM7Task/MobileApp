package com.example.mobileapp.feature.offers

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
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
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateOffer
import com.example.mobileapp.domain.canReadCandidateOffers
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.applications.openApplication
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
            onApplication = if (canOpenApplication) navigation::openApplication else null,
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
            StaffPicker(R.string.candidate_offer_status, status, listOf(null, OfferStatus.Sent, OfferStatus.Expired),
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
) {
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val result by produceState<AuthResult<CandidateOffer>?>(null, refresh) {
        value = null
        value = load()
    }
    AuthPage(R.string.offer_detail, result == null) {
        when (val response = result) {
            is AuthResult.Success -> {
                val offer = response.value
                Text(stringResource(offerStatusLabel(offer.status)), style = MaterialTheme.typography.titleMedium)
                OfferDates(offer.startDate.toString(), offer.expiresAt)
                OfferSentAt(offer.sentAt)
                OfferTermsDetails(offer.terms)
                onApplication?.let { open -> AuthTextAction(R.string.offer_open_application) { open(offer.applicationId) } }
                AuthTextAction(R.string.staff_reload) { refresh++ }
            }
            is AuthResult.Failure -> {
                AuthFailure(response, onLocalPermission)
                AuthTextAction(R.string.auth_retry) { refresh++ }
            }
            null -> Unit
        }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}
