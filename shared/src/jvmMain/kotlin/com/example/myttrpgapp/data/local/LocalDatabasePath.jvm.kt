package com.example.myttrpgapp.data.local

import java.io.File

actual fun localDatabasePath(): String {
    val home = System.getProperty("user.home") ?: System.getProperty("java.io.tmpdir")
    val directory = File(home, ".myttrpgapp").apply { mkdirs() }
    return File(directory, "ttrpg_cache.db").absolutePath
}
