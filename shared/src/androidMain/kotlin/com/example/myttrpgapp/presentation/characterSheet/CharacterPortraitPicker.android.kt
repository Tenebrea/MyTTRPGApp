package com.example.myttrpgapp.presentation.characterSheet

import android.net.Uri
import com.example.myttrpgapp.data.auth.AndroidHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

actual suspend fun pickCharacterPortrait(): PickedImage? {
    val context = AndroidHost.appContext
        ?: error("Android application context is not available")
    val launchPicker = AndroidHost.pickImage
        ?: error("The image picker is not available")

    val uri = suspendCancellableCoroutine<Uri?> { continuation ->
        launchPicker { selected ->
            if (continuation.isActive) continuation.resume(selected)
        }
    } ?: return null

    val bytes = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    } ?: error("Could not read the selected image")
    return PickedImage(bytes)
}
