package com.example.myttrpgapp.data.firebase

/**
 * Values shared by both targets. The project wiring lives in `firestore-ttrpgapp`.
 */
object TtrpgFirebase {
    const val PROJECT_ID: String = "ttrpgapp-f67f4"
    const val DATA_CONNECT_LOCATION: String = "europe-north1"
    const val DATA_CONNECT_SERVICE_ID: String = "firestore-ttrpgapp"
    const val DATA_CONNECT_CONNECTOR_ID: String = "example"

    const val AUTH_EMULATOR_PORT: Int = 9099
    const val DATA_CONNECT_EMULATOR_PORT: Int = 9399
}

/**
 * Client configuration for the platform.
 *
 * Android values mirror `androidApp/google-services.json`; the JVM values come from the
 * "MyTTRPGApp Desktop" web app. Keep them in sync if either app is re-created.
 */
data class FirebaseClientConfig(
    val apiKey: String,
    val applicationId: String,
    val gcmSenderId: String,
    val storageBucket: String,
    val projectId: String = TtrpgFirebase.PROJECT_ID,
    val dataConnectLocation: String = TtrpgFirebase.DATA_CONNECT_LOCATION,
    val dataConnectServiceId: String = TtrpgFirebase.DATA_CONNECT_SERVICE_ID,
    val dataConnectConnectorId: String = TtrpgFirebase.DATA_CONNECT_CONNECTOR_ID,
)

expect fun firebaseClientConfig(): FirebaseClientConfig

internal val FirebaseClientConfig.connectorResource: String
    get() = "projects/$projectId/locations/$dataConnectLocation/services/$dataConnectServiceId/connectors/$dataConnectConnectorId"
