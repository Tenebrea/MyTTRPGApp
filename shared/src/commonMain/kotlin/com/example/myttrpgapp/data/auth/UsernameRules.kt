package com.example.myttrpgapp.data.auth

/**
 * Firebase Authentication has no username login, so a username is mapped onto a
 * synthetic email (`username@myttrpgapp.invalid`). Firebase already enforces unique
 * emails per project, which makes usernames unique without an extra lookup query.
 *
 * `.invalid` is a reserved TLD, so these addresses can never be delivered to a real
 * mailbox. The real address is stored in the Data Connect `users` row.
 */
object UsernameRules {
    const val MIN_LENGTH: Int = 3
    const val MAX_LENGTH: Int = 20
    const val ALIAS_DOMAIN: String = "myttrpgapp.invalid"

    private val allowed = Regex("^[a-z0-9_]+$")

    fun normalize(raw: String): String = raw.trim().lowercase()

    /** @return a human readable problem, or `null` when the username is usable. */
    fun validate(raw: String): String? {
        val normalized = normalize(raw)
        return when {
            normalized.isEmpty() -> "Enter a username"
            normalized.length < MIN_LENGTH -> "Username must be at least $MIN_LENGTH characters"
            normalized.length > MAX_LENGTH -> "Username must be at most $MAX_LENGTH characters"
            !allowed.matches(normalized) -> "Use lowercase letters, digits and underscores only"
            else -> null
        }
    }

    fun aliasFor(raw: String): String = "${normalize(raw)}@$ALIAS_DOMAIN"

    fun isAlias(email: String): Boolean = email.endsWith("@$ALIAS_DOMAIN", ignoreCase = true)

    fun usernameFromAlias(email: String?): String? =
        email?.takeIf { isAlias(it) }?.substringBefore('@')?.takeIf { it.isNotBlank() }
}
