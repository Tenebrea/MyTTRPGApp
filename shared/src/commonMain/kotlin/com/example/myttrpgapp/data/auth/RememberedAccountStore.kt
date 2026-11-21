package com.example.myttrpgapp.data.auth

/**
 * Remembers the usernames that have signed in on this device so the auth screen can
 * offer them for quick selection. Passwords are never written here: a remembered
 * account still has to enter its password.
 */
interface RememberedAccountStore {
    fun load(): List<String>
    fun save(usernames: List<String>)
}

expect fun createRememberedAccountStore(): RememberedAccountStore
