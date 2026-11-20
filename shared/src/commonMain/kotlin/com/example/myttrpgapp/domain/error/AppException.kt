package com.example.myttrpgapp.domain.error

/**
 * The only failure type that presentation code has to understand.
 * Data-layer exceptions (Ktor, GraphQL, Firebase) are translated into these.
 */
sealed class AppException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Unauthorized(cause: Throwable? = null) :
        AppException("Your session has expired. Please sign in again.", cause)

    class Network(cause: Throwable? = null) :
        AppException("No connection to the server. Changes will be retried.", cause)

    class NotFound(what: String) : AppException("$what was not found")

    class Validation(message: String) : AppException(message)

    class Server(message: String, cause: Throwable? = null) : AppException(message, cause)

    /** Text that is safe to show in a snackbar. */
    val userMessage: String get() = message ?: "Something went wrong"
}
