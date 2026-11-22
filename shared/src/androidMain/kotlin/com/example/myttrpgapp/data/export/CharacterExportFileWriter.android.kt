package com.example.myttrpgapp.data.export

import android.net.Uri
import android.provider.OpenableColumns
import com.example.myttrpgapp.data.auth.AndroidHost
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

actual suspend fun writeCharacterExport(
    fileName: String,
    contents: String,
): Result<String?> = runCatching {
    val context = AndroidHost.appContext
        ?: error("Android application context is not available")
    val launchPicker = AndroidHost.createDocument
        ?: error("The save-location picker is not available")

    val suggestedName = sanitizeExportFileName(fileName)
    val uri = suspendCancellableCoroutine<Uri?> { continuation ->
        launchPicker(suggestedName) { selected ->
            if (continuation.isActive) continuation.resume(selected)
        }
    } ?: return@runCatching null

    val resolver = context.contentResolver
    try {
        resolver.openOutputStream(uri)?.use { stream ->
            stream.write(contents.toByteArray(Charsets.UTF_8))
        } ?: error("Could not open the export file for writing")
    } catch (error: Throwable) {
        resolver.delete(uri, null, null)
        throw error
    }

    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: uri.toString()
}
