package com.example.myttrpgapp.data.image

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.math.max

private const val MAX_PORTRAIT_DIMENSION = 1024

actual fun decodeCharacterImage(dataUrl: String?): ImageBitmap? = runCatching {
    val encoded = dataUrl
        ?.substringAfter("base64,", missingDelimiterValue = "")
        ?.takeIf { it.isNotBlank() }
        ?: return null
    val bytes = Base64.getDecoder().decode(encoded)
    ImageIO.read(ByteArrayInputStream(bytes))?.toComposeImageBitmap()
}.getOrNull()

actual suspend fun encodeCharacterImage(bytes: ByteArray): String? = withContext(Dispatchers.IO) {
    runCatching {
        val source = ImageIO.read(ByteArrayInputStream(bytes)) ?: return@runCatching null
        val scaled = scaleDown(source)

        // JPEG has no alpha channel, so paint the image onto an opaque RGB buffer.
        val rgb = BufferedImage(scaled.width, scaled.height, BufferedImage.TYPE_INT_RGB)
        rgb.createGraphics().apply {
            drawImage(scaled, 0, 0, null)
            dispose()
        }

        val output = ByteArrayOutputStream()
        ImageIO.write(rgb, "jpg", output)
        "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(output.toByteArray())
    }.getOrNull()
}

private fun scaleDown(source: BufferedImage): BufferedImage {
    val longestSide = max(source.width, source.height)
    if (longestSide <= MAX_PORTRAIT_DIMENSION) return source

    val ratio = MAX_PORTRAIT_DIMENSION.toDouble() / longestSide
    val width = (source.width * ratio).toInt().coerceAtLeast(1)
    val height = (source.height * ratio).toInt().coerceAtLeast(1)

    val target = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    target.createGraphics().apply {
        setRenderingHint(
            RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_BILINEAR,
        )
        drawImage(source, 0, 0, width, height, null)
        dispose()
    }
    return target
}
