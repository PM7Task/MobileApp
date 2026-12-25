package com.example.mobileapp.feature.documents

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.text.BidiFormatter
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.mobileapp.R
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.DocumentScanStatus
import com.example.mobileapp.domain.ResumeDocument
import com.example.mobileapp.domain.ResumeFormat
import com.example.mobileapp.domain.ResumeUpload
import com.example.mobileapp.domain.canManageResumes
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import java.util.UUID

internal const val RESUMES = "candidate-resumes"
private const val RESUME = "candidate-resume"

internal fun NavGraphBuilder.resumeRoutes(
    navigation: NavController, account: Account, onLocalPermission: () -> Unit,
    load: suspend (Int) -> AuthResult<AccountPage<ResumeDocument>>,
    detail: suspend (UUID) -> AuthResult<ResumeDocument>,
    download: suspend (ResumeDocument) -> AuthResult<ByteArray>,
    delete: suspend (UUID) -> AuthResult<Unit>,
    upload: suspend (ResumeUpload, (Int) -> Unit) -> AuthResult<ResumeDocument>,
) {
    if (!account.context.canManageResumes) return
    val back: () -> Unit = { navigation.popBackStack() }
    composable(RESUMES) {
        ResumeDocumentsScreen(load, upload, { navigation.navigate("$RESUME/$it") { launchSingleTop = true } }, back, onLocalPermission)
    }
    composable("$RESUME/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
        if (id != null) ResumeDocumentScreen({ detail(id) }, back, onLocalPermission, download,
            remove = { delete(it.id) })
    }
}

@Composable
internal fun ResumeDocumentsScreen(
    load: suspend (Int) -> AuthResult<AccountPage<ResumeDocument>>,
    upload: (suspend (ResumeUpload, (Int) -> Unit) -> AuthResult<ResumeDocument>)?,
    onDocument: (UUID) -> Unit, onBack: () -> Unit, onLocalPermission: () -> Unit,
    onboarding: Boolean = false,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[ResumeUploadViewModel::class.java] }
    val resolver = LocalContext.current.contentResolver
    var page by rememberSaveable(model.revision) { mutableIntStateOf(1) }
    var refresh by remember { mutableIntStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && upload != null) model.start({ readSelectedResume(resolver, uri) }, upload)
    }
    val progress by model.progress.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (!model.busy) refresh++ }
    BackHandler(model.busy) {}
    val documents = key(page, refresh, model.revision) {
        val result by produceState<AuthResult<AccountPage<ResumeDocument>>?>(null) { value = load(page) }
        result
    }

    AuthPage(if (onboarding) R.string.onboarding_documents else R.string.resumes_title, documents == null && !model.busy) {
        if (upload != null) {
            Text(stringResource(R.string.resume_formats))
            AuthButton(if (onboarding) R.string.onboarding_document_upload else R.string.resume_choose_upload, !model.busy) {
                picker.launch(ResumeFormat.entries.map { it.mediaType }.toTypedArray())
            }
        }
        if (model.busy) {
            if (progress == null) {
                Text(stringResource(R.string.resume_reading))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(progress = { (progress ?: 0) / 100f }, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.resume_progress, progress ?: 0))
            }
            AuthTextAction(R.string.resume_cancel_upload) { model.cancel() }
        }
        if (model.saved) Text(stringResource(if (onboarding) R.string.onboarding_document_uploaded else R.string.resume_uploaded))
        if (model.uncertain) Text(stringResource(R.string.resume_upload_unconfirmed))
        AuthFailure(model.failure, onLocalPermission)
        when (val response = documents) {
            is AuthResult.Success -> {
                if (response.value.items.isEmpty()) Text(stringResource(if (onboarding) R.string.onboarding_documents_empty else R.string.resume_empty))
                response.value.items.forEach { document ->
                    HorizontalDivider()
                    Text(BidiFormatter.getInstance().unicodeWrap(document.fileName), style = MaterialTheme.typography.titleMedium)
                    ResumeScanStatus(document.scanStatus)
                    AuthTextAction(R.string.resume_open, !model.busy) { onDocument(document.id) }
                }
                DirectoryPagination(response.value, !model.busy) { page = it }
                AuthTextAction(R.string.staff_reload, !model.busy) { refresh++ }
            }
            is AuthResult.Failure -> {
                AuthFailure(response, onLocalPermission)
                AuthTextAction(R.string.auth_retry, !model.busy) { refresh++ }
            }
            null -> Unit
        }
        AuthTextAction(R.string.appearance_back, !model.busy, onBack)
    }
}

@Composable
internal fun ResumeDocumentScreen(
    load: suspend () -> AuthResult<ResumeDocument>, onBack: () -> Unit, onLocalPermission: () -> Unit,
    download: (suspend (ResumeDocument) -> AuthResult<ByteArray>)? = null,
    remove: (suspend (ResumeDocument) -> AuthResult<Unit>)? = null,
    onboarding: Boolean = false,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[ResumeDownloadViewModel::class.java] }
    val resolver = LocalContext.current.contentResolver
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { selection ->
        val uri = selection.data?.data
        if (selection.resultCode == Activity.RESULT_OK && uri != null) model.save { saveSelectedResume(resolver, uri, it) }
        else model.discard()
    }
    val working = model.downloading || model.saving || model.deleting
    BackHandler(working) {}
    LaunchedEffect(model.deleted) { if (model.deleted) onBack() }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val result by produceState<AuthResult<ResumeDocument>?>(null, refresh) {
        value = null
        value = load()
    }
    LaunchedEffect(model.failure) {
        if (model.failure?.issue == AuthIssue.ResumeNotClean || model.failure?.issue == AuthIssue.Network && remove != null) refresh++
    }
    val current = (result as? AuthResult.Success)?.value
    val deleteLabel = if (onboarding) R.string.onboarding_document_delete else R.string.resume_delete
    val previewLabel = if (onboarding) R.string.onboarding_document_preview else R.string.resume_preview
    AuthPage(if (onboarding) R.string.onboarding_document_detail else R.string.resume_detail, result == null || working) {
        AuthFailure(model.failure, onLocalPermission)
        if (model.saved) Text(stringResource(R.string.resume_saved))
        if (model.downloading) AuthTextAction(R.string.resume_cancel_download) { model.cancelDownload() }
        val ready = model.ready
        if (ready != null && !model.choosingLocation) {
            if (ready.format.canPreview) AuthTextAction(previewLabel, !working) { model.showPreview(true) }
            AuthButton(R.string.resume_save_file, !working) {
                model.chooseLocation()
                try {
                    picker.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = ready.format.mediaType
                        putExtra(Intent.EXTRA_TITLE, ready.fileName)
                    })
                } catch (_: ActivityNotFoundException) {
                    model.discard()
                }
            }
            AuthTextAction(R.string.auth_cancel, !working) { model.discard() }
        }
        when (val response = result) {
            is AuthResult.Success -> {
                val document = response.value
                Text(BidiFormatter.getInstance().unicodeWrap(document.fileName), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.resume_size, document.size))
                Text(applicationDate(document.createdAt))
                ResumeScanStatus(document.scanStatus)
                if (download != null && document.scanStatus == DocumentScanStatus.Clean && ready == null) {
                    if (document.format.canPreview) AuthButton(previewLabel, !working) {
                        model.download(document, preview = true, load = download)
                    }
                    AuthTextAction(if (onboarding) R.string.onboarding_document_download else R.string.resume_download, !working) { model.download(document, load = download) }
                }
                if (remove != null) AuthTextAction(deleteLabel, !working) { model.confirmDelete(true) }
                AuthTextAction(R.string.staff_reload, !working) { refresh++ }
            }
            is AuthResult.Failure -> {
                AuthFailure(response, onLocalPermission)
                AuthTextAction(R.string.auth_retry) { refresh++ }
            }
            null -> Unit
        }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }
    if (current != null && remove != null && model.confirmingDelete) AlertDialog(
        onDismissRequest = { model.confirmDelete(false) },
        title = { Text(stringResource(deleteLabel)) },
        text = { Text(stringResource(if (onboarding) R.string.onboarding_document_delete_confirm else R.string.resume_delete_confirm)) },
        dismissButton = { AuthTextAction(R.string.auth_cancel) { model.confirmDelete(false) } },
        confirmButton = { AuthTextAction(R.string.staff_confirm, !working) { model.delete(current, remove) } },
    )
    val ready = model.ready
    val data = model.previewBytes()
    if (ready != null && data != null) ResumePreview(data, ready.format) { model.showPreview(false) }
}

@Composable
private fun ResumeScanStatus(status: DocumentScanStatus) {
    Text(stringResource(when (status) {
        DocumentScanStatus.Pending -> R.string.resume_scan_pending
        DocumentScanStatus.Clean -> R.string.resume_scan_clean
        DocumentScanStatus.Infected -> R.string.resume_scan_infected
    }))
}
