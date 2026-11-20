package com.example.myttrpgapp.di

import com.example.myttrpgapp.data.auth.AuthRepository
import com.example.myttrpgapp.data.auth.FirebaseAuthRepository
import com.example.myttrpgapp.data.auth.createGoogleSignInProvider
import com.example.myttrpgapp.data.firebase.firebaseClientConfig
import com.example.myttrpgapp.data.remote.DataConnectClient
import com.example.myttrpgapp.data.remote.ProfileRemoteDataSource
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Small manual service locator. Deliberately kept dependency-injection-framework free
 * until the data layer exists; Koin can replace it without touching the call sites.
 */
object AppGraph {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private val httpClient: HttpClient by lazy {
        HttpClient {
            install(ContentNegotiation) { json(json) }
            install(HttpTimeout) {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 15_000
            }
        }
    }

    val dataConnectClient: DataConnectClient by lazy {
        DataConnectClient(
            http = httpClient,
            config = firebaseClientConfig(),
            tokenProvider = { authRepository.idToken() },
        )
    }

    val authRepository: AuthRepository by lazy {
        FirebaseAuthRepository(
            profileRemote = ProfileRemoteDataSource(dataConnectClient),
            googleSignIn = createGoogleSignInProvider(),
        )
    }
}
