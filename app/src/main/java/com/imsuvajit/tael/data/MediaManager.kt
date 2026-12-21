package com.imsuvajit.tael.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MediaManager {

    suspend fun importCustomIcon(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val targetSize = 128
            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= targetSize &&
                bounds.outHeight / (sampleSize * 2) >= targetSize
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOptions)
            } ?: return@runCatching null

            var oriented: Bitmap? = null
            var cropped: Bitmap? = null
            var scaled: Bitmap? = null
            try {
                oriented = applyExifOrientation(decoded, readExifMatrix(context, uri))
                val side = min(oriented.width, oriented.height)
                if (side <= 0) return@runCatching null
                val cropX = (oriented.width - side) / 2
                val cropY = (oriented.height - side) / 2
                cropped = Bitmap.createBitmap(oriented, cropX, cropY, side, side)
                scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)

                val iconsDir = File(context.filesDir, "icons").apply { mkdirs() }
                val filename = "${UUID.randomUUID()}.webp"
                val outFile = File(iconsDir, filename)

                if (!compressWebPAtomic(scaled, outFile, quality = 85)) return@runCatching null
                filename
            } finally {
                if (scaled != null && scaled !== cropped && scaled !== oriented && scaled !== decoded) scaled.recycle()
                if (cropped != null && cropped !== oriented && cropped !== decoded) cropped.recycle()
                if (oriented != null && oriented !== decoded) oriented.recycle()
                decoded.recycle()
            }
        }.getOrNull()
    }

    suspend fun importReceiptImage(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val maxDim = 1600

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= maxDim) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOptions)
            } ?: return@runCatching null

            var oriented: Bitmap? = null
            var finalBitmap: Bitmap? = null
            try {
                oriented = applyExifOrientation(decoded, readExifMatrix(context, uri))
                val longest = max(oriented.width, oriented.height)
                if (longest <= 0) return@runCatching null
                finalBitmap = if (longest > maxDim) {
                    val scale = maxDim.toFloat() / longest.toFloat()
                    val newW = (oriented.width * scale).toInt().coerceAtLeast(1)
                    val newH = (oriented.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(oriented, newW, newH, true)
                } else {
                    oriented
                }

                val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
                val filename = "${UUID.randomUUID()}.webp"
                val outFile = File(receiptsDir, filename)

                if (!compressWebPAtomic(finalBitmap, outFile, quality = 80)) return@runCatching null
                filename
            } finally {
                if (finalBitmap != null && finalBitmap !== oriented && finalBitmap !== decoded) finalBitmap.recycle()
                if (oriented != null && oriented !== decoded) oriented.recycle()
                decoded.recycle()
            }
        }.getOrNull()
    }

    fun deleteLocalReceiptFile(context: Context, filename: String) {
        val safeName = sanitizeFilename(filename) ?: return
        runCatching {
            val receiptsDir = File(context.filesDir, "receipts")
            val target = File(receiptsDir, safeName)
            if (target.canonicalPath.startsWith(receiptsDir.canonicalPath + File.separator)) {
                target.delete()
            }
        }
    }

    fun sanitizeFilename(raw: String?): String? {
        val clean = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (clean.contains('/') || clean.contains('\\') || clean.contains("..")) return null
        return clean
    }

    private fun readExifMatrix(context: Context, uri: Uri): Matrix? = runCatching {
        val resolver = context.contentResolver
        val orientation = resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> Matrix().apply { postRotate(90f) }
            ExifInterface.ORIENTATION_ROTATE_180 -> Matrix().apply { postRotate(180f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> Matrix().apply { postRotate(270f) }
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Matrix().apply { postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> Matrix().apply { postScale(1f, -1f) }
            ExifInterface.ORIENTATION_TRANSPOSE -> Matrix().apply { postRotate(90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> Matrix().apply { postRotate(270f); postScale(-1f, 1f) }
            else -> null
        }
    }.getOrNull()

    private fun applyExifOrientation(source: Bitmap, matrix: Matrix?): Bitmap {
        if (matrix == null) return source
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun compressWebPAtomic(bitmap: Bitmap, outFile: File, quality: Int): Boolean {
        val tmpFile = File(outFile.parentFile, "${outFile.name}.tmp")
        return try {
            val ok = FileOutputStream(tmpFile).use { out ->
                val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, quality, out)
                } else {
                    @Suppress("DEPRECATION")
                    bitmap.compress(Bitmap.CompressFormat.WEBP, quality, out)
                }
                out.flush()
                result
            }
            if (!ok || !tmpFile.exists() || tmpFile.length() == 0L) {
                tmpFile.delete()
                false
            } else if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
                true
            } else {
                true
            }
        } catch (e: Exception) {
            tmpFile.delete()
            false
        }
    }
}
