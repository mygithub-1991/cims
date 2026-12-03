package com.p4mindset.tutorials.utils

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File

/** CSV (opens in Excel) and PDF export of a simple table, plus the share sheet. */
object ReportExporter {

    private fun dir(context: Context) = File(context.cacheDir, "exports").apply { mkdirs() }

    fun csv(context: Context, name: String, header: List<String>, rows: List<List<String>>): File {
        fun cell(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
        val f = File(dir(context), "$name.csv")
        f.writeText("\uFEFF" + (listOf(header) + rows).joinToString("\n") { r -> r.joinToString(",") { cell(it) } })
        return f
    }

    /** One table per page set; columns share the page width equally (good enough for short reports). */
    fun pdf(context: Context, name: String, title: String, header: List<String>, rows: List<List<String>>): File {
        val doc = PdfDocument()
        val pageW = 595; val pageH = 842; val margin = 32f; val lineH = 18f
        val colW = (pageW - 2 * margin) / header.size
        val text = Paint().apply { textSize = 9f }
        val bold = Paint().apply { textSize = 9f; isFakeBoldText = true }
        val titleP = Paint().apply { textSize = 14f; isFakeBoldText = true }
        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
        var y = margin
        fun heading() {
            page.canvas.drawText(title, margin, y + 12f, titleP); y += 30f
            header.forEachIndexed { i, h -> page.canvas.drawText(h.take(22), margin + i * colW, y, bold) }
            y += lineH
        }
        heading()
        for (r in rows) {
            if (y > pageH - margin) {
                doc.finishPage(page); pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create()); y = margin; heading()
            }
            r.forEachIndexed { i, c -> page.canvas.drawText(c.take(22), margin + i * colW, y, text) }
            y += lineH
        }
        doc.finishPage(page)
        val f = File(dir(context), "$name.pdf")
        f.outputStream().use { doc.writeTo(it) }
        doc.close()
        return f
    }

    fun share(context: Context, file: File, mime: String, subject: String, text: String? = null) {
        val uri = FileProvider.getUriForFile(context, "${context.applicationContext.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            if (text != null) putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share via"))
    }
}
