package com.mycomicstory.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Locale

internal data class EncodedCover(
    val bytes: ByteArray,
    val mimeType: String,
    val extension: String
)

/** Decodes selected cover art at a bounded resolution before export. */
internal object CoverImageUtils {
    const val MAX_DIMENSION = 2048

    internal fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        require(width > 0 && height > 0) { "Image dimensions must be positive." }
        require(maxDimension > 0) { "Maximum image dimension must be positive." }
        var sampleSize = 1L
        while (width.toLong() / sampleSize > maxDimension || height.toLong() / sampleSize > maxDimension) {
            sampleSize = (sampleSize * 2).coerceAtMost(Int.MAX_VALUE.toLong())
        }
        return sampleSize.toInt()
    }

    fun decode(context: Context, uri: Uri, maxDimension: Int = MAX_DIMENSION): Bitmap {
        val resolver = context.contentResolver
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                ?: throw IOException("Unable to open the selected cover image.")
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IOException("The selected cover image could not be decoded.")
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: throw IOException("Unable to decode the selected cover image.")
        } catch (error: IOException) {
            throw error
        } catch (error: Exception) {
            throw IOException("Unable to read the selected cover image.", error)
        }
    }

    fun encodeForEpub(context: Context, uri: Uri): EncodedCover {
        val sourceMime = try {
            context.contentResolver.getType(uri)?.substringBefore(';')?.lowercase(Locale.ROOT)
        } catch (error: Exception) {
            throw IOException("Unable to read the selected cover image type.", error)
        }
        val sourceExtension = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)
        val keepPng = sourceMime == "image/png" || sourceExtension == "png"
        val format = if (keepPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val mime = if (keepPng) "image/png" else "image/jpeg"
        val extension = if (keepPng) "png" else "jpg"
        val bitmap = decode(context, uri)
        try {
            val output = ByteArrayOutputStream()
            if (!bitmap.compress(format, 88, output)) {
                throw IOException("Unable to encode the selected cover image.")
            }
            return EncodedCover(output.toByteArray(), mime, extension)
        } finally {
            bitmap.recycle()
        }
    }
}
