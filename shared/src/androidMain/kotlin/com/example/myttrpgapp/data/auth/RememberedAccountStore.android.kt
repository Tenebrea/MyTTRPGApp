package com.example.myttrpgapp.data.auth

import android.content.Context

/**
 * Android persistence through private app preferences. The application context is set
 * by the Android entry point before Koin builds this store.
 */
private class AndroidRememberedAccountStore : RememberedAccountStore {

    private var fallback: List<String> = emptyList()

    private val preferences
        get() = AndroidHost.appContext
            ?.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(): List<String> {
        val stored = preferences?.getString(KEY, null) ?: return fallback
        return stored.split(SEPARATOR).map { it.trim() }.filter { it.isNotBlank() }
    }

    override fun save(usernames: List<String>) {
        fallback = usernames
        preferences
            ?.edit()
            ?.putString(KEY, usernames.joinToString(SEPARATOR))
            ?.apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "myttrpgapp_accounts"
        const val KEY = "usernames"
        const val SEPARATOR = "\n"
    }
}

actual fun createRememberedAccountStore(): RememberedAccountStore =
    AndroidRememberedAccountStore()
