package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipInputStream

data class AttachedCaseDocument(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val extensionBadge: String,
)

sealed interface ExtractedDocumentInput {
    val fileName: String

    data class PlainText(
        override val fileName: String,
        val text: String,
    ) : ExtractedDocumentInput

    data class PdfPages(
        override val fileName: String,
        val pageBitmaps: List<Bitmap>,
    ) : ExtractedDocumentInput
}

object DocumentImportHelper {
    private const val TAG = "DocImportHelper"

    fun isImageAttachment(context: Context, uri: Uri): Boolean {
        val mime = context.contentResolver.getType(uri)?.lowercase(Locale.US).orEmpty()
        if (mime.startsWith("image/")) return true
        val name = resolveDisplayName(context, uri).lowercase(Locale.US)
        return name.endsWith(".jpg") ||
            name.endsWith(".jpeg") ||
            name.endsWith(".png") ||
            name.endsWith(".webp")
    }

    fun inspectPickedAttachment(context: Context, uri: Uri): AttachedCaseDocument {
        val displayName = resolveDisplayName(context, uri)
        val mime = context.contentResolver.getType(uri)?.lowercase(Locale.US).orEmpty()
        val lowerName = displayName.lowercase(Locale.US)
        val badge = when {
            lowerName.endsWith(".pdf") || mime == "application/pdf" -> "PDF"
            lowerName.endsWith(".docx") || mime.contains("wordprocessingml") -> "DOCX"
            lowerName.endsWith(".txt") || mime.startsWith("text/") -> "TXT"
            else -> "DOC"
        }
        return AttachedCaseDocument(
            uri = uri,
            displayName = displayName,
            mimeType = mime,
            extensionBadge = badge,
        )
    }

    suspend fun extractDocuments(
        context: Context,
        uris: List<Uri>,
        maxPdfPagesPerDoc: Int = 8,
    ): List<ExtractedDocumentInput> = withContext(Dispatchers.IO) {
        uris.mapNotNull { uri ->
            extractSingleDocument(context, uri, maxPdfPagesPerDoc)
        }
    }

    private fun extractSingleDocument(
        context: Context,
        uri: Uri,
        maxPdfPagesPerDoc: Int,
    ): ExtractedDocumentInput? {
        val displayName = resolveDisplayName(context, uri)
        val mime = context.contentResolver.getType(uri)?.lowercase(Locale.US).orEmpty()
        val lowerName = displayName.lowercase(Locale.US)

        return try {
            when {
                lowerName.endsWith(".docx") ||
                    mime.contains("wordprocessingml") -> {
                    val extracted = extractDocxText(context, uri)
                    if (extracted.isNotBlank()) {
                        ExtractedDocumentInput.PlainText(displayName, extracted.take(30000))
                    } else null
                }

                lowerName.endsWith(".pdf") || mime == "application/pdf" -> {
                    val bitmaps = renderPdfPages(context, uri, maxPages = maxPdfPagesPerDoc)
                    if (bitmaps.isNotEmpty()) {
                        ExtractedDocumentInput.PdfPages(displayName, bitmaps)
                    } else null
                }

                else -> {
                    val text = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?.trim()
                        .orEmpty()
                    if (text.isNotBlank()) {
                        ExtractedDocumentInput.PlainText(displayName, text.take(30000))
                    } else null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract document $displayName", e)
            null
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        var name = "document.txt"
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && idx >= 0) {
                    name = cursor.getString(idx) ?: name
                }
            }
        } catch (_: Exception) {
            // Fall back to default name
        }
        return name
    }

    private fun extractDocxText(context: Context, uri: Uri): String {
        val sb = StringBuilder()
        context.contentResolver.openInputStream(uri)?.use { rawStream ->
            ZipInputStream(rawStream).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val factory = XmlPullParserFactory.newInstance().apply {
                            isNamespaceAware = false
                        }
                        val parser = factory.newPullParser()
                        parser.setInput(zip, "UTF-8")

                        var tableDepth = 0
                        var inRow = false
                        var inCell = false
                        val currentRowCells = mutableListOf<String>()
                        val currentCellBuffer = StringBuilder()

                        var eventType = parser.eventType
                        while (eventType != XmlPullParser.END_DOCUMENT) {
                            when (eventType) {
                                XmlPullParser.START_TAG -> {
                                    when (parser.name) {
                                        "w:tbl", "tbl" -> tableDepth++
                                        "w:tr", "tr" -> if (tableDepth == 1) {
                                            inRow = true
                                            currentRowCells.clear()
                                        }
                                        "w:tc", "tc" -> if (inRow && tableDepth == 1) {
                                            inCell = true
                                            currentCellBuffer.setLength(0)
                                        }
                                        "w:t", "t" -> {
                                            val text = parser.nextText()
                                            if (inCell && tableDepth == 1) {
                                                currentCellBuffer.append(text)
                                            } else {
                                                sb.append(text)
                                            }
                                        }
                                        "w:tab", "tab" -> {
                                            if (inCell && tableDepth == 1) {
                                                currentCellBuffer.append(' ')
                                            } else {
                                                sb.append(' ')
                                            }
                                        }
                                        "w:br", "br", "w:cr", "cr" -> {
                                            if (inCell && tableDepth == 1) {
                                                currentCellBuffer.append(' ')
                                            } else {
                                                sb.append('\n')
                                            }
                                        }
                                    }
                                }
                                XmlPullParser.END_TAG -> {
                                    when (parser.name) {
                                        "w:p", "p" -> {
                                            if (inCell && tableDepth == 1) {
                                                if (currentCellBuffer.isNotEmpty() && currentCellBuffer.last() != ' ') {
                                                    currentCellBuffer.append(' ')
                                                }
                                            } else if (sb.isNotEmpty() && sb.last() != '\n') {
                                                sb.append('\n')
                                            }
                                        }
                                        "w:tc", "tc" -> if (inCell && tableDepth == 1) {
                                            inCell = false
                                            currentRowCells.add(
                                                currentCellBuffer.toString().replace(Regex("\\s+"), " ").trim()
                                            )
                                        }
                                        "w:tr", "tr" -> if (inRow && tableDepth == 1) {
                                            inRow = false
                                            if (currentRowCells.any { it.isNotEmpty() }) {
                                                if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                                                sb.append("| ")
                                                sb.append(currentRowCells.joinToString(" | "))
                                                sb.append(" |\n")
                                            }
                                            currentRowCells.clear()
                                        }
                                        "w:tbl", "tbl" -> {
                                            if (tableDepth > 0) tableDepth--
                                            if (tableDepth == 0 && sb.isNotEmpty() && sb.last() != '\n') {
                                                sb.append('\n')
                                            }
                                        }
                                    }
                                }
                            }
                            eventType = parser.next()
                        }
                        break
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        return sb.toString().replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private fun renderPdfPages(
        context: Context,
        uri: Uri,
        maxPages: Int = 8,
    ): List<Bitmap> {
        val tempFile = File.createTempFile("zemeni_import_", ".pdf", context.cacheDir)
        val result = mutableListOf<Bitmap>()
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return emptyList()

            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val pageCount = renderer.pageCount.coerceAtMost(maxPages)
                    for (i in 0 until pageCount) {
                        renderer.openPage(i).use { page ->
                            val targetWidth = 1100
                            val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                            val targetHeight = (page.height * scale).toInt().coerceIn(200, 1800)
                            val bmp = createBitmap(targetWidth, targetHeight)
                            val canvas = Canvas(bmp)
                            canvas.drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            result.add(bmp)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error rendering PDF pages", e)
            result.forEach { it.recycle() }
            return emptyList()
        } finally {
            tempFile.delete()
        }
        return result
    }
}
