package com.example.myttrpgapp.data.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

private const val MAX_PORTRAIT_DIMENSION = 1024
private const val JPEG_QUALITY = 85

actual fun decodeCharacterImage(dataUrl: String?): ImageBitmap? = runCatching {
    val encoded = dataUrl
        ?.substringAfter("base64,", missingDelimiterValue = "")
        ?.takeIf { it.isNotBlank() }
        ?: return null
    val bytes = Base64.decode(encoded, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()

actual suspend fun encodeCharacterImage(bytes: ByteArray): String? = withContext(Dispatchers.IO) {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        // Down-sample while decoding so very large camera images never hit the heap.
        var sampleSize = 1
        while (
            bounds.outWidth / (sampleSize * 2) >= MAX_PORTRAIT_DIMENSION ||
            bounds.outHeight / (sampleSize * 2) >= MAX_PORTRAIT_DIMENSION
        ) {
            sampleSize *= 2
        }

        val decoded = BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        ) ?: return@runCatching null

        val scaled = scaleDown(decoded)
        val output = ByteArrayOutputStream()
        try {
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
        } finally {
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
        }

        "data:image/jpeg;base64," + Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
}

private fun scaleDown(source: Bitmap): Bitmap {
    val longestSide = max(source.width, source.height)
    if (longestSide <= MAX_PORTRAIT_DIMENSION) return source

    val ratio = MAX_PORTRAIT_DIMENSION.toFloat() / longestSide
    return Bitmap.createScaledBitmap(
        source,
        (source.width * ratio).toInt().coerceAtLeast(1),
        (source.height * ratio).toInt().coerceAtLeast(1),
        true,
    )
}
