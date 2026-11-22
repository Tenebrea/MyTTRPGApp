package com.example.myttrpgapp.data.export

/**
 * Prompts the user for a save location and writes the JSON there.
 * Returns null when the user cancels the picker.
 */
expect suspend fun writeCharacterExport(fileName: String, contents: String): Result<String?>

internal fun sanitizeExportFileName(value: String): String =
    value.trim()
        .replace(Regex("[^A-Za-z0-9._-]+"), "_")
        .trim('_')
        .take(60)
        .ifBlank { "character" }
