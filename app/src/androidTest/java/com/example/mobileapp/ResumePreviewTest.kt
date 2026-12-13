package com.example.mobileapp

import android.graphics.Color
import android.graphics.pdf.PdfDocument
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobileapp.domain.ResumeFormat
import com.example.mobileapp.feature.documents.renderResumePage
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumePreviewTest {
    @Test
    fun rendersRequestedPdfPageWithoutLeavingAFileInCache() {
        val root = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val cache = File(root, "resume-preview-test-${UUID.randomUUID()}")
        assertTrue(cache.mkdir())
        try {
            val input = ByteArrayOutputStream()
            val pdf = PdfDocument()
            try {
                listOf(Color.RED, Color.BLUE).forEachIndexed { i, color ->
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(100, 60, i + 1).create())
                    page.canvas.drawColor(color)
                    pdf.finishPage(page)
                }
                pdf.writeTo(input)
            } finally {
                pdf.close()
            }
            val rendered = renderResumePage(cache, input.toByteArray(), ResumeFormat.Pdf, 1)
            try {
                assertEquals(2, rendered.count)
                val middle = rendered.bitmap.getPixel(rendered.bitmap.width / 2, rendered.bitmap.height / 2)
                assertTrue(Color.blue(middle) > Color.red(middle))
                assertEquals(emptyList<String>(), cache.list().orEmpty().toList())
            } finally {
                rendered.bitmap.recycle()
            }
        } finally {
            cache.delete()
        }
    }
}
