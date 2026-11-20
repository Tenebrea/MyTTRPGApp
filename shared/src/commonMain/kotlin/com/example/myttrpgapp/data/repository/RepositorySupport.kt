package com.example.myttrpgapp.data.repository

import com.example.myttrpgapp.data.remote.DataConnectException
import com.example.myttrpgapp.domain.error.AppException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.random.Random

internal fun Throwable.toAppException(): AppException {
    if (this is AppException) return this
    val text = message.orEmpty().lowercase()
    return when {
        text.contains("401") || text.contains("403") || text.contains("unauthenticated") ||
            text.contains("permission denied") || text.contains("not authorized") ->
            AppException.Unauthorized(this)

        text.contains("not found") || text.contains("does not exist") ->
            AppException.NotFound("Record")

        text.contains("timeout") || text.contains("network") || text.contains("connection") ||
            text.contains("unavailable") || text.contains("socket") || text.contains("failed to connect") ->
            AppException.Network(this)

        text.contains("validation") || text.contains("invalid") || text.contains("required") ->
            AppException.Validation(message ?: "Invalid data")

        else -> AppException.Server(message?.take(300) ?: "Server error", this)
    }
}

internal fun <T> Result<T>.mapDataError(): Result<T> = recoverCatching { throw it.toAppException() }

internal fun <T> Json.decode(element: JsonElement, serializer: KSerializer<T>): T =
    decodeFromJsonElement(serializer, element)

internal fun <T> Json.decodeOrNull(element: JsonElement?, serializer: KSerializer<T>): T? =
    element?.takeIf { it !is JsonNull }?.let { decodeFromJsonElement(serializer, it) }

internal object Ids {
    private val HEX = "0123456789abcdef"

    /** RFC 4122 v4, generated locally so a new row can be referenced in one mutation. */
    fun uuid(): String {
        val b = ByteArray(16).also { Random.nextBytes(it) }
        b[6] = ((b[6].toInt() and 0x0F) or 0x40).toByte()
        b[8] = ((b[8].toInt() and 0x3F) or 0x80).toByte()
        val hex = buildString(32) {
            b.forEach { byte ->
                val v = byte.toInt() and 0xFF
                append(HEX[v shr 4])
                append(HEX[v and 0x0F])
            }
        }
        return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-" +
            "${hex.substring(16, 20)}-${hex.substring(20)}"
    }
}

internal fun uuidVar(name: String, value: String) = buildJsonObject { put(name, value) }
