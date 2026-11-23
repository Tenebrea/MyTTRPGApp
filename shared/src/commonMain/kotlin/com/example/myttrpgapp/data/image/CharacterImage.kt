package com.example.myttrpgapp.data.image

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Decodes a persisted portrait `data:` URL.
 *
 * Returns null for blank or unsupported values, so a broken image never fails a
 * character load; the UI falls back to its placeholder in that case.
 */
expect fun decodeCharacterImage(dataUrl: String?): ImageBitmap?

/**
 * Normalises picked image bytes into a JPEG `data:` URL (max 1024 px on the long
 * side) so the value fits comfortably in the `characters.portrait_url` text column.
 */
expect suspend fun encodeCharacterImage(bytes: ByteArray): String?
