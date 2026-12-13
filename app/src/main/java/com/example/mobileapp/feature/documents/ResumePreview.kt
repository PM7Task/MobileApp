package com.example.mobileapp.feature.documents

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.graphics.createBitmap
import com.example.mobileapp.R
import com.example.mobileapp.domain.ResumeFormat
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val ResumeFormat.canPreview: Boolean
    get() = this == ResumeFormat.Pdf || this == ResumeFormat.Jpeg || this == ResumeFormat.Png

@Composable
internal fun ResumePreview(bytes: ByteArray, format: ResumeFormat, close: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val cache = LocalContext.current.cacheDir
    val result = key(page) {
        val rendered by produceState<Result<ResumePreviewPage>?>(null, bytes, format) {
            value = withContext(Dispatchers.IO) {
                try {
                    Result.success(renderResumePage(cache, bytes, format, page))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Result.failure(error)
                }
            }
        }
        rendered
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(
        usePlatformDefaultWidth = false, securePolicy = SecureFlagPolicy.SecureOn,
    )) {
        AuthPage(R.string.resume_preview, result == null) {
            val rendered = result?.getOrNull()
            if (rendered != null) {
                Image(rendered.bitmap.asImageBitmap(), stringResource(R.string.resume_preview_page, page + 1, rendered.count),
                    Modifier.fillMaxWidth().heightIn(max = 640.dp))
                if (page > 0) AuthTextAction(R.string.auth_previous_page) { page-- }
                if (page + 1 < rendered.count) AuthTextAction(R.string.auth_next_page) { page++ }
            } else if (result != null) Text(stringResource(R.string.resume_preview_failed))
            AuthTextAction(R.string.appearance_back, onClick = close)
        }
    }
}

internal data class ResumePreviewPage(val bitmap: Bitmap, val count: Int)

internal fun renderResumePage(cache: File, bytes: ByteArray, format: ResumeFormat, page: Int): ResumePreviewPage {
    if (format == ResumeFormat.Pdf) {
        val descriptor = openAnonymousPreview(cache, bytes)
        val renderer = try {
            PdfRenderer(descriptor)
        } catch (error: Exception) {
            descriptor.close()
            throw error
        }
        return renderer.use {
            it.openPage(page).use { sheet ->
                val largest = maxOf(sheet.width, sheet.height)
                require(largest > 0)
                val scale = minOf(2f, 1600f / largest)
                val bitmap = createBitmap((sheet.width * scale).roundToInt().coerceAtLeast(1),
                    (sheet.height * scale).roundToInt().coerceAtLeast(1))
                bitmap.eraseColor(Color.WHITE)
                sheet.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                ResumePreviewPage(bitmap, it.pageCount)
            }
        }
    }
    require(format == ResumeFormat.Jpeg || format == ResumeFormat.Png)
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    require(options.outWidth > 0 && options.outHeight > 0)
    var sample = 1
    while (maxOf(options.outWidth, options.outHeight) / sample > 1600) sample *= 2
    options.inJustDecodeBounds = false
    options.inSampleSize = sample
    return ResumePreviewPage(requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)), 1)
}

// Remove the path before writing private bytes. The two duplicated descriptors refer to the same inode.
private fun openAnonymousPreview(cache: File, bytes: ByteArray): ParcelFileDescriptor {
    val temp = File.createTempFile("resume-preview-", ".pdf", cache)
    val descriptor = try {
        ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_WRITE)
    } finally {
        temp.delete()
    }
    try {
        check(!temp.exists()) { "Unable to unlink preview file" }
        ParcelFileDescriptor.AutoCloseOutputStream(ParcelFileDescriptor.dup(descriptor.fileDescriptor)).use { it.write(bytes) }
        android.system.Os.lseek(descriptor.fileDescriptor, 0, android.system.OsConstants.SEEK_SET)
        return descriptor
    } catch (error: Exception) {
        descriptor.close()
        throw error
    }
}
