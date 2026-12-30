package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Copies user-selected item photos (from the zero-permission Android Photo Picker)
 * into app-private storage as compact JPEGs so thumbnails stay readable across restarts.
 */
object ProductPhotoStorage {
    private const val FOLDER_NAME = "product_photos"
    private const val MAX_DIMENSION_PX = 800
    private const val JPEG_QUALITY = 84

    suspend fun copyPickerPhoto(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

                var sampleSize = 1
                while (
                    bounds.outWidth / sampleSize > MAX_DIMENSION_PX * 2 ||
                    bounds.outHeight / sampleSize > MAX_DIMENSION_PX * 2
                ) {
                    sampleSize *= 2
                }
                val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(
                        stream,
                        null,
                        BitmapFactory.Options().apply { inSampleSize = sampleSize },
                    )
                } ?: return@runCatching null

                val scaled = scaleDownIfNeeded(decoded)
                val dir = File(context.filesDir, FOLDER_NAME).apply { mkdirs() }
                val dest = File(dir, "item_${UUID.randomUUID()}.jpg")
                FileOutputStream(dest).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                }
                if (scaled !== decoded) {
                    scaled.recycle()
                }
                decoded.recycle()
                Uri.fromFile(dest).toString()
            }.getOrNull()
        }

    private fun scaleDownIfNeeded(bitmap: Bitmap): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= MAX_DIMENSION_PX) return bitmap
        val ratio = MAX_DIMENSION_PX.toFloat() / largest.toFloat()
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
