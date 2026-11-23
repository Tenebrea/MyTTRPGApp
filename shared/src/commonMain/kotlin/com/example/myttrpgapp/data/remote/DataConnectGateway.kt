package com.example.myttrpgapp.data.remote

import kotlinx.serialization.json.JsonObject

/**
 * The subset of the Data Connect transport repositories need.
 *
 * Kept as an interface so repository behaviour can be tested without a live
 * Firebase project or an HTTP client.
 */
interface DataConnectGateway {
    suspend fun executeQuery(
        operationName: String,
        variables: JsonObject = JsonObject(emptyMap()),
    ): JsonObject

    suspend fun executeMutation(
        operationName: String,
        variables: JsonObject = JsonObject(emptyMap()),
    ): JsonObject
}
