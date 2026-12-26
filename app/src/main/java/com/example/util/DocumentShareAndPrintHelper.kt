package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Zero-permission direct Share (Telegram, Email, WhatsApp, Drive, etc.) and
 * direct Android PrintManager printing for generated Word (.docx) & Locked PDF files.
 */
object DocumentShareAndPrintHelper {
    private const val TAG = "ShareAndPrintHelper"
    private const val SHARED_DIR = "shared_exports"

    suspend fun shareCourtDocx(
        context: Context,
        data: CourtDecisionData,
        chooserTitle: String,
    ): Boolean {
        val fileName = CourtDecisionDocxExporter.suggestedFileName(data.caseNumber)
        val file = withContext(Dispatchers.IO) {
            runCatching {
                val dir = ensureSharedDir(context)
                val outFile = File(dir, fileName)
                outFile.writeBytes(CourtDecisionDocxExporter.buildDocxBytes(data))
                outFile
            }.onFailure { Log.e(TAG, "Failed writing share docx", it) }.getOrNull()
        } ?: return false

        return launchShareIntent(
            context = context,
            file = file,
            mimeType = CourtDecisionDocxExporter.DOCX_MIME_TYPE,
            subject = fileName,
            chooserTitle = chooserTitle,
        )
    }

    suspend fun shareLockedPdf(
        context: Context,
        payload: LockedPdfPayload,
        chooserTitle: String,
    ): Boolean {
        val safeName = payload.title
            .trim()
            .replace(Regex("[/\\\\:*?\"<>|\\s]+"), "_")
            .take(40)
            .ifBlank { "zemeni_decision" } + ".pdf"

        val file = withContext(Dispatchers.IO) {
            runCatching {
                val dir = ensureSharedDir(context)
                val outFile = File(dir, safeName)
                val uri = Uri.fromFile(outFile)
                val ok = LockedPdfExporter.writeLockedPdf(context, uri, payload)
                if (ok && outFile.exists()) outFile else null
            }.onFailure { Log.e(TAG, "Failed writing share PDF", it) }.getOrNull()
        } ?: return false

        return launchShareIntent(
            context = context,
            file = file,
            mimeType = "application/pdf",
            subject = payload.title,
            chooserTitle = chooserTitle,
        )
    }

    suspend fun printLockedPdf(
        context: Context,
        payload: LockedPdfPayload,
    ): Boolean {
        val safeName = payload.title
            .trim()
            .replace(Regex("[/\\\\:*?\"<>|\\s]+"), "_")
            .take(40)
            .ifBlank { "zemeni_print" } + ".pdf"

        val pdfFile = withContext(Dispatchers.IO) {
            runCatching {
                val dir = ensureSharedDir(context)
                val outFile = File(dir, "print_$safeName")
                val ok = LockedPdfExporter.writeLockedPdf(context, Uri.fromFile(outFile), payload)
                if (ok && outFile.exists()) outFile else null
            }.onFailure { Log.e(TAG, "Failed preparing print PDF", it) }.getOrNull()
        } ?: return false

        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val jobName = "Zemeni - ${payload.title.ifBlank { "Decision" }}"
        val adapter = PdfFilePrintAdapter(pdfFile, safeName)
        return runCatching {
            printManager.print(jobName, adapter, PrintAttributes.Builder().build())
            true
        }.onFailure {
            Log.e(TAG, "PrintManager failed", it)
        }.getOrDefault(false)
    }

    private fun launchShareIntent(
        context: Context,
        file: File,
        mimeType: String,
        subject: String,
        chooserTitle: String,
    ): Boolean {
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.onFailure { err ->
            Log.e(TAG, "Share intent failed", err)
        }.getOrDefault(false)
    }

    private fun ensureSharedDir(context: Context): File =
        File(context.cacheDir, SHARED_DIR).apply {
            if (!exists()) mkdirs()
            // Light cleanup of files older than 24h
            val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
            listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
        }

    private class PdfFilePrintAdapter(
        private val file: File,
        private val documentName: String,
    ) : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback?,
            extras: Bundle?,
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback?.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(documentName)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback?.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback?,
        ) {
            if (destination == null) {
                callback?.onWriteFailed("Print destination unavailable.")
                return
            }
            try {
                FileInputStream(file).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback?.onWriteCancelled()
                                return
                            }
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                        }
                    }
                }
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback?.onWriteFailed(e.localizedMessage ?: "Print write error.")
            }
        }
    }
}
