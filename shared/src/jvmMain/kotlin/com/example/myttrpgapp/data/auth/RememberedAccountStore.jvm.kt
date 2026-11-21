package com.example.myttrpgapp.data.auth

import java.util.prefs.Preferences

/**
 * Desktop persistence through the JVM preferences store. It survives restarts without
 * creating a project-local file and stays in the current user's profile.
 */
private class PreferencesRememberedAccountStore : RememberedAccountStore {

    private val preferences = runCatching {
        Preferences.userRoot().node("com/example/myttrpgapp/accounts")
    }.getOrNull()

    private var fallback: List<String> = emptyList()

    override fun load(): List<String> = runCatching {
        val stored = preferences?.get(KEY, null)
        stored?.toUsernameList() ?: fallback
    }.getOrDefault(fallback)

    override fun save(usernames: List<String>) {
        fallback = usernames
        runCatching {
            preferences?.put(KEY, usernames.joinToString(SEPARATOR))
            preferences?.flush()
        }
    }

    private fun String.toUsernameList(): List<String> =
        split(SEPARATOR).map { it.trim() }.filter { it.isNotBlank() }

    private companion object {
        const val KEY = "usernames"
        const val SEPARATOR = "\n"
    }
}

actual fun createRememberedAccountStore(): RememberedAccountStore =
    PreferencesRememberedAccountStore()
