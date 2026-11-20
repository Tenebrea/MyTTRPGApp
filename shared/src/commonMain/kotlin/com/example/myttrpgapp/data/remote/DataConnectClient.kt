package com.example.myttrpgapp.data.remote

import com.example.myttrpgapp.data.firebase.FirebaseClientConfig
import com.example.myttrpgapp.data.firebase.FirebaseEnvironment
import com.example.myttrpgapp.data.firebase.TtrpgFirebase
import com.example.myttrpgapp.data.firebase.connectorResource
import com.example.myttrpgapp.data.firebase.localhostHost
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

class DataConnectException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Minimal Data Connect transport.
 *
 * Data Connect ships SDKs for Android/iOS/Flutter/Web only, so the desktop and Android
 * targets share this Ktor client instead. It speaks the same REST surface that the
 * generated SDKs use internally:
 *
 * `POST /v1/projects/{project}/locations/{location}/services/{service}/connectors/{connector}:executeQuery`
 */
class DataConnectClient(
    private val http: HttpClient,
    private val config: FirebaseClientConfig,
    private val tokenProvider: suspend () -> String?,
) {
    suspend fun executeQuery(
        operationName: String,
        variables: JsonObject = JsonObject(emptyMap()),
    ): JsonObject = execute("executeQuery", operationName, variables)

    suspend fun executeMutation(
        operationName: String,
        variables: JsonObject = JsonObject(emptyMap()),
    ): JsonObject = execute("executeMutation", operationName, variables)

    private suspend fun execute(
        type: String,
        operationName: String,
        variables: JsonObject,
    ): JsonObject {
        val token = tokenProvider()
            ?: throw DataConnectException("You need to be signed in to load data from Data Connect")

        val response = http.post("$baseUrl:$type") {
            header("X-Firebase-Auth-Token", token)
            header("x-firebase-gmpid", config.applicationId)
            contentType(ContentType.Application.Json)
            setBody(
                ExecuteRequest(
                    name = config.connectorResource,
                    operationName = operationName,
                    variables = variables,
                ),
            )
        }

        if (!response.status.isSuccess()) {
            throw DataConnectException(
                "Data Connect request failed (${response.status.value}): ${response.bodyAsText().take(300)}",
            )
        }

        val payload = response.body<ExecuteResponse>()
        payload.errors?.firstOrNull()?.let { throw DataConnectException(it.message) }
        return payload.data ?: JsonObject(emptyMap())
    }

    private val baseUrl: String
        get() = if (FirebaseEnvironment.isEmulatorMode) {
            "http://$localhostHost:${TtrpgFirebase.DATA_CONNECT_EMULATOR_PORT}/v1/${config.connectorResource}"
        } else {
            "https://firebasedataconnect.googleapis.com/v1/${config.connectorResource}"
        }
}

@Serializable
private data class ExecuteRequest(
    val name: String,
    val operationName: String,
    val variables: JsonObject,
)

@Serializable
private data class ExecuteResponse(
    val data: JsonObject? = null,
    val errors: List<GraphQlError>? = null,
)

@Serializable
private data class GraphQlError(
    val message: String,
)
