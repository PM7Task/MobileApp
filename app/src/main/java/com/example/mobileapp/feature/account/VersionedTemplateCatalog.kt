package com.example.mobileapp.feature.account

import androidx.annotation.StringRes
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.UUID

@Composable
internal fun <T, O : Enum<O>> VersionedTemplateCatalog(
    @StringRes title: Int, orders: List<O>, orderLabel: (O) -> Int,
    name: (T) -> String, reference: (T) -> VersionedTemplateRef,
    load: suspend (Int, String, O) -> AuthResult<AccountPage<T>>,
    onOpen: (UUID) -> Unit,
    onCreate: (() -> Unit)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var appliedSearch by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf(orders.first()) }
    var page by rememberSaveable { mutableIntStateOf(1) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val result by produceState<AuthResult<AccountPage<T>>?>(null, page, appliedSearch, order, refresh) {
        value = null
        value = load(page, appliedSearch, order)
    }

    AuthPage(title, result == null) {
        onCreate?.let { AuthButton(R.string.templates_create, onClick = it) }
        AuthTextField(search, { search = it.take(128) }, R.string.templates_search, false, null)
        StaffPicker(R.string.vacancies_order, order, orders, orderLabel) {
            order = it
            page = 1
        }
        AuthButton(R.string.vacancies_find, '\u0000' !in search) {
            appliedSearch = search.trim()
            page = 1
            refresh++
        }
        when (val loaded = result) {
            is AuthResult.Success -> {
                if (loaded.value.items.isEmpty()) Text(stringResource(R.string.templates_empty))
                for (item in loaded.value.items) {
                    HorizontalDivider()
                    val ref = reference(item)
                    Text(name(item), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.templates_version, ref.version))
                    AuthTextAction(R.string.templates_open) { onOpen(ref.id) }
                }
                DirectoryPagination(loaded.value) { page = it }
            }
            is AuthResult.Failure -> {
                AuthFailure(loaded, onLocalPermission)
                AuthTextAction(R.string.auth_retry) { refresh++ }
            }
            null -> Unit
        }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}
