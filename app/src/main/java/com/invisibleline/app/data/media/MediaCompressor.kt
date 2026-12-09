package com.invisibleline.app.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

/**
 * فشرده‌سازی فوری تصاویر به فرمت WebP (کیفیت ۷۵٪) در حافظه بدون ذخیره در گالری عمومی.
 */
object MediaCompressor {

    fun compressBitmapToWebPBytes(bitmap: Bitmap, maxDimension: Int = 720): ByteArray {
        val scaled = scaleDownIfNeeded(bitmap, maxDimension)
        val out = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        scaled.compress(format, 75, out)
        return out.toByteArray()
    }

    fun compressToBase64WebP(bitmap: Bitmap): String {
        val bytes = compressBitmapToWebPBytes(bitmap)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun savePrivateWebPFromBase64(context: Context, base64: String): String {
        val bytes = Base64.decode(base64, Base64.NO_WRAP)
        val dir = File(context.filesDir, "capsule_media").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.webp")
        file.writeBytes(bytes)
        return file.absolutePath
    }

    fun decodePrivateImage(path: String): Bitmap? {
        val file = File(path)
        return if (file.exists()) BitmapFactory.decodeFile(path) else null
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = minOf(maxDimension.toFloat() / width, maxDimension.toFloat() / height)
        val newWidth = (width * ratio).toInt().coerceAtLeast(1)
        val newHeight = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }
}
