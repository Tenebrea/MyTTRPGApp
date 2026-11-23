package com.example.myttrpgapp.presentation.characterSheet

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

actual suspend fun pickCharacterPortrait(): PickedImage? = withContext(Dispatchers.IO) {
    var chosen: File? = null

    SwingUtilities.invokeAndWait {
        val chooser = JFileChooser().apply {
            dialogTitle = "Choose a character portrait"
            fileSelectionMode = JFileChooser.FILES_ONLY
            isAcceptAllFileFilterUsed = false
            fileFilter = FileNameExtensionFilter(
                "Images (png, jpg, jpeg, webp, gif, bmp)",
                "png", "jpg", "jpeg", "webp", "gif", "bmp",
            )
        }
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            chosen = chooser.selectedFile
        }
    }

    chosen?.takeIf { it.isFile }?.readBytes()?.let(::PickedImage)
}
