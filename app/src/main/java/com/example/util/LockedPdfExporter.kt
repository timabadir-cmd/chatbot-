package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LockedPdfPayload(
    val courtName: String,
    val title: String,
    val caseType: String,
    val documentLabel: String,
    val gradeBadge: String,
    val bodyText: String,
)

object LockedPdfExporter {
    private const val PAGE_WIDTH = 595   // A4 width in PostScript points
    private const val PAGE_HEIGHT = 842  // A4 height in PostScript points
    private const val MARGIN_X = 48
    private const val MARGIN_TOP = 52
    private const val MARGIN_BOTTOM = 54

    suspend fun writeLockedPdf(
        context: Context,
        outputUri: Uri,
        payload: LockedPdfPayload,
    ): Boolean = withContext(Dispatchers.IO) {
        val ethiopicTypeface = try {
            ResourcesCompat.getFont(context, R.font.noto_sans_ethiopic) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }

        val pdfDocument = PdfDocument()
        try {
            val contentWidth = PAGE_WIDTH - (MARGIN_X * 2)

            val headerBandPaint = Paint().apply {
                color = Color.rgb(12, 20, 38)
                style = Paint.Style.FILL
            }
            val goldAccentPaint = Paint().apply {
                color = Color.rgb(217, 119, 6)
                strokeWidth = 2f
                style = Paint.Style.STROKE
            }
            val dividerPaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 1f
            }
            val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ethiopicTypeface, Typeface.BOLD)
                color = Color.argb(18, 15, 23, 42)
                textSize = 36f
                textAlign = Paint.Align.CENTER
            }

            val courtPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ethiopicTypeface, Typeface.BOLD)
                color = Color.rgb(253, 230, 138)
                textSize = 13f
            }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ethiopicTypeface, Typeface.BOLD)
                color = Color.WHITE
                textSize = 14.5f
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ethiopicTypeface
                color = Color.rgb(103, 232, 249)
                textSize = 10f
            }
            val lockStampPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ethiopicTypeface, Typeface.BOLD)
                color = Color.rgb(245, 158, 11)
                textSize = 9f
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ethiopicTypeface
                color = Color.rgb(15, 23, 42)
                textSize = 11.2f
            }
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ethiopicTypeface
                color = Color.rgb(100, 116, 139)
                textSize = 8.8f
            }

            val fullText = payload.bodyText.ifBlank { "(Empty document)" }
            val fullLayout = StaticLayout.Builder
                .obtain(fullText, 0, fullText.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.18f)
                .setIncludePad(true)
                .build()

            val firstPageHeaderHeight = 112
            val continuationHeaderHeight = 32
            val footerReserve = 34

            val pageRanges = paginateLines(
                layout = fullLayout,
                firstPageAvailableHeight = PAGE_HEIGHT - MARGIN_TOP - firstPageHeaderHeight - MARGIN_BOTTOM - footerReserve,
                nextPageAvailableHeight = PAGE_HEIGHT - MARGIN_TOP - continuationHeaderHeight - MARGIN_BOTTOM - footerReserve,
            )

            val exportStamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
            val totalPages = pageRanges.size.coerceAtLeast(1)

            pageRanges.forEachIndexed { pageIndex, (startLine, endLine) ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                canvas.drawColor(Color.WHITE)

                // Subtle diagonal locked watermark
                canvas.withRotation(-32f, PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f) {
                    drawText("የሐረሪ ክልል ከፍተኛ ፍርድ ቤት - ኦፊሴላዊ ቅጂ", PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f, watermarkPaint)
                }

                var cursorY = MARGIN_TOP.toFloat()

                if (pageIndex == 0) {
                    // Formal dark judicial header card matching Zemeni aesthetic
                    val bandTop = 28f
                    val bandBottom = bandTop + 102f
                    canvas.drawRoundRect(
                        MARGIN_X.toFloat() - 6f,
                        bandTop,
                        (PAGE_WIDTH - MARGIN_X + 6).toFloat(),
                        bandBottom,
                        8f,
                        8f,
                        headerBandPaint,
                    )
                    canvas.drawRoundRect(
                        MARGIN_X.toFloat() - 6f,
                        bandTop,
                        (PAGE_WIDTH - MARGIN_X + 6).toFloat(),
                        bandBottom,
                        8f,
                        8f,
                        goldAccentPaint,
                    )

                    val courtLabel = payload.courtName.ifBlank { "የሐረሪ ክልል ከፍተኛ ፍርድ ቤት" }
                    canvas.drawText(courtLabel.take(72), MARGIN_X.toFloat() + 6f, bandTop + 22f, courtPaint)
                    canvas.drawText(payload.title.ifBlank { "Legal Record" }.take(64), MARGIN_X.toFloat() + 6f, bandTop + 44f, titlePaint)

                    val metaLine = buildString {
                        append(payload.documentLabel)
                        if (payload.caseType.isNotBlank()) append("  •  ${payload.caseType}")
                        if (payload.gradeBadge.isNotBlank()) append("  •  ${payload.gradeBadge}")
                    }
                    canvas.drawText(metaLine.take(86), MARGIN_X.toFloat() + 6f, bandTop + 66f, metaPaint)
                    canvas.drawText(
                        "LOCKED JUDICIAL PDF  •  READ-ONLY RECORD  •  $exportStamp",
                        MARGIN_X.toFloat() + 6f,
                        bandTop + 86f,
                        lockStampPaint,
                    )

                    cursorY = bandBottom + 18f
                } else {
                    canvas.drawText(
                        "${payload.title.take(54)}  •  ${payload.documentLabel}",
                        MARGIN_X.toFloat(),
                        MARGIN_TOP.toFloat(),
                        footerPaint,
                    )
                    canvas.drawLine(
                        MARGIN_X.toFloat(),
                        MARGIN_TOP + 8f,
                        (PAGE_WIDTH - MARGIN_X).toFloat(),
                        MARGIN_TOP + 8f,
                        dividerPaint,
                    )
                    cursorY = MARGIN_TOP + 24f
                }

                // Draw exact slice of lines for this page
                if (startLine <= endLine && startLine < fullLayout.lineCount) {
                    val startOffset = fullLayout.getLineStart(startLine)
                    val endOffset = fullLayout.getLineEnd(endLine.coerceAtMost(fullLayout.lineCount - 1))
                    val sliceText = fullText.substring(startOffset, endOffset)
                    val pageLayout = StaticLayout.Builder
                        .obtain(sliceText, 0, sliceText.length, bodyPaint, contentWidth)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(4f, 1.18f)
                        .setIncludePad(true)
                        .build()

                    canvas.withTranslation(MARGIN_X.toFloat(), cursorY) {
                        pageLayout.draw(this)
                    }
                }

                // Footer
                drawFooter(
                    canvas = canvas,
                    pageNumber = pageIndex + 1,
                    totalPages = totalPages,
                    exportStamp = exportStamp,
                    dividerPaint = dividerPaint,
                    footerPaint = footerPaint,
                )

                pdfDocument.finishPage(page)
            }

            context.contentResolver.openOutputStream(outputUri)?.use { out ->
                pdfDocument.writeTo(out)
            } ?: return@withContext false

            true
        } catch (_: Exception) {
            false
        } finally {
            pdfDocument.close()
        }
    }

    private fun paginateLines(
        layout: StaticLayout,
        firstPageAvailableHeight: Int,
        nextPageAvailableHeight: Int,
    ): List<Pair<Int, Int>> {
        if (layout.lineCount == 0) return listOf(0 to 0)
        val pages = mutableListOf<Pair<Int, Int>>()
        var line = 0
        var pageIndex = 0
        while (line < layout.lineCount) {
            val maxHeight = if (pageIndex == 0) firstPageAvailableHeight else nextPageAvailableHeight
            val pageTopY = layout.getLineTop(line)
            var endLine = line
            while (endLine + 1 < layout.lineCount) {
                val nextBottom = layout.getLineBottom(endLine + 1) - pageTopY
                if (nextBottom > maxHeight) break
                endLine++
            }
            pages.add(line to endLine)
            line = endLine + 1
            pageIndex++
        }
        return pages
    }

    private fun drawFooter(
        canvas: Canvas,
        pageNumber: Int,
        totalPages: Int,
        exportStamp: String,
        dividerPaint: Paint,
        footerPaint: TextPaint,
    ) {
        val lineY = (PAGE_HEIGHT - MARGIN_BOTTOM + 10).toFloat()
        canvas.drawLine(MARGIN_X.toFloat(), lineY, (PAGE_WIDTH - MARGIN_X).toFloat(), lineY, dividerPaint)
        canvas.drawText(
            "የሐረሪ ክልል ከፍተኛ ፍርድ ቤት - ኦፊሴላዊ ቅጂ • $exportStamp",
            MARGIN_X.toFloat(),
            lineY + 16f,
            footerPaint,
        )
        val pageStr = "$pageNumber / $totalPages"
        val width = footerPaint.measureText(pageStr)
        canvas.drawText(
            pageStr,
            (PAGE_WIDTH - MARGIN_X).toFloat() - width,
            lineY + 16f,
            footerPaint,
        )
    }
}
