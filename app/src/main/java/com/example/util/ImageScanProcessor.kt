package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Background image pre-processor & smart document scan enhancer.
 * Resizes uploaded claim/defense/witness photos once upon selection, caches them in
 * cacheDir for instant AI submission, and optionally applies clean contrast enhancement
 * tuned for Amharic printed/handwritten court pages.
 */
object ImageScanProcessor {
    private const val TAG = "ImageScanProcessor"
    private const val CACHE_DIR_NAME = "prepared_evidence"
    private const val DEFAULT_MAX_DIMENSION = 1400
    private const val DEFAULT_JPEG_QUALITY = 84

    private val preparedPaths = ConcurrentHashMap<String, String>()

    fun cacheKey(uri: Uri, enhanceScan: Boolean): String {
        val raw = "${uri}|scan=$enhanceScan"
        val digest = MessageDigest.getInstance("SHA-1").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    suspend fun preProcessImages(
        context: Context,
        uris: List<Uri>,
        enhanceScan: Boolean,
        maxDimension: Int = DEFAULT_MAX_DIMENSION,
    ): Int = withContext(Dispatchers.IO) {
        var readyCount = 0
        val dir = ensureCacheDir(context)
        uris.forEach { uri ->
            val key = cacheKey(uri, enhanceScan)
            val file = File(dir, "$key.jpg")
            if (file.exists() && file.length() > 512L) {
                preparedPaths[key] = file.absolutePath
                readyCount++
                return@forEach
            }
            val bmp = decodeScaledBitmap(context, uri, maxDimension) ?: return@forEach
            val processed = if (enhanceScan) {
                enhanceDocumentBitmap(bmp).also {
                    if (it !== bmp) bmp.recycle()
                }
            } else {
                bmp
            }
            try {
                FileOutputStream(file).use { out ->
                    processed.compress(Bitmap.CompressFormat.JPEG, DEFAULT_JPEG_QUALITY, out)
                }
                preparedPaths[key] = file.absolutePath
                readyCount++
            } catch (e: Exception) {
                Log.w(TAG, "Failed saving pre-processed image", e)
                file.delete()
            } finally {
                processed.recycle()
            }
        }
        pruneOldFiles(dir, maxFiles = 90)
        readyCount
    }

    suspend fun loadPreparedOrDecode(
        context: Context,
        uris: List<Uri>,
        enhanceScan: Boolean,
        maxDimension: Int = DEFAULT_MAX_DIMENSION,
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val dir = ensureCacheDir(context)
        uris.mapNotNull { uri ->
            val key = cacheKey(uri, enhanceScan)
            val cachedPath = preparedPaths[key] ?: File(dir, "$key.jpg").takeIf { it.exists() }?.absolutePath
            if (cachedPath != null) {
                val cached = runCatching { BitmapFactory.decodeFile(cachedPath) }.getOrNull()
                if (cached != null) return@mapNotNull cached
            }
            val decoded = decodeScaledBitmap(context, uri, maxDimension) ?: return@mapNotNull null
            if (enhanceScan) {
                enhanceDocumentBitmap(decoded).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
        }
    }

    /**
     * Applies clean grayscale-free high-contrast adaptive curve optimized for dark
     * Amharic text on light/shadowed paper photos.
     */
    fun enhanceDocumentBitmap(source: Bitmap): Bitmap {
        val out = createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Mild desaturation + strong contrast boost + slight brightness lift to clear paper shadows
        val contrast = 1.38f
        val brightness = 18f
        val translate = (-0.5f * contrast + 0.5f) * 255f + brightness

        val saturationMatrix = ColorMatrix().apply { setSaturation(0.22f) }
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        saturationMatrix.postConcat(contrastMatrix)
        paint.colorFilter = ColorMatrixColorFilter(saturationMatrix)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val maxSide = maxOf(raw.width, raw.height)
            if (maxSide <= maxDimension) {
                raw
            } else {
                val scale = maxDimension.toFloat() / maxSide.toFloat()
                val matrix = Matrix().apply { postScale(scale, scale) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                    if (it !== raw) raw.recycle()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Decode failed for $uri", e)
            null
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        if (width > maxDimension || height > maxDimension) {
            var halfW = width / 2
            var halfH = height / 2
            while (halfW / inSampleSize >= maxDimension && halfH / inSampleSize >= maxDimension) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun ensureCacheDir(context: Context): File =
        File(context.cacheDir, CACHE_DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun pruneOldFiles(dir: File, maxFiles: Int) {
        val files = dir.listFiles() ?: return
        if (files.size <= maxFiles) return
        files.sortedBy { it.lastModified() }
            .take(files.size - maxFiles)
            .forEach { file ->
                val key = file.nameWithoutExtension
                preparedPaths.remove(key)
                file.delete()
            }
    }
}
