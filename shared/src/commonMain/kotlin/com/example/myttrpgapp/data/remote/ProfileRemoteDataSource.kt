package com.example.myttrpgapp.data.remote

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Writes for the signed-in user's profile row.
 *
 * The operation name and variables mirror `firestore-ttrpgapp/dataconnect/example/mutations.gql`.
 */
class ProfileRemoteDataSource(
    private val client: DataConnectClient,
) {
    suspend fun upsertMyProfile(
        username: String,
        email: String,
        description: String = "",
        avatarId: Int = 1,
    ) {
        client.executeMutation(
            operationName = "UpsertMyProfile",
            variables = buildJsonObject {
                put("name", username)
                put("email", email)
                put("description", description)
                put("avatarId", avatarId)
            },
        )
    }
}
