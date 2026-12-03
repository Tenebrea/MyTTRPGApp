package com.example.myttrpgapp.data.local

import com.example.myttrpgapp.data.auth.AndroidHost

actual fun localDatabasePath(): String {
    val context = AndroidHost.appContext
        ?: error("Android application context is not initialised yet")
    val file = context.applicationContext.getDatabasePath("ttrpg_cache.db")
    file.parentFile?.mkdirs()
    return file.absolutePath
}
