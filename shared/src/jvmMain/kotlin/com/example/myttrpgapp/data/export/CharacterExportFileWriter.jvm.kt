package com.example.myttrpgapp.data.export

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities

actual suspend fun writeCharacterExport(
    fileName: String,
    contents: String,
): Result<String?> = withContext(Dispatchers.IO) {
    runCatching {
        val suggestedName = sanitizeExportFileName(fileName)
        var chosen: File? = null

        SwingUtilities.invokeAndWait {
            val chooser = JFileChooser().apply {
                dialogTitle = "Save character JSON"
                selectedFile = File(suggestedName)
            }
            if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                chosen = chooser.selectedFile
            }
        }

        val target = chosen ?: return@runCatching null
        val file = if (target.extension.equals("json", ignoreCase = true)) {
            target
        } else {
            File(target.parentFile, "${target.name}.json")
        }
        file.writeText(contents, Charsets.UTF_8)
        file.absolutePath
    }
}
