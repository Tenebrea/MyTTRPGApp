package com.example.myttrpgapp.data.firebase

import android.app.Application
import com.google.firebase.FirebasePlatform
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseOptions
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.initialize

actual val localhostHost: String = "127.0.0.1"

private var initialized = false

/**
 * The JVM has no `google-services.json` equivalent, so the app object is created by hand.
 * `FirebasePlatform` hooks provide the persistent key/value storage that Firebase Auth
 * needs to keep the signed-in user between launches.
 */
actual fun initFirebase() {
    if (initialized) return
    initialized = true

    FirebasePlatform.initializeFirebasePlatform(
        object : FirebasePlatform() {
            private val storage = java.util.concurrent.ConcurrentHashMap<String, String>()

            override fun store(key: String, value: String) {
                storage[key] = value
            }

            override fun retrieve(key: String): String? = storage[key]

            override fun clear(key: String) {
                storage.remove(key)
            }

            override fun log(msg: String) {
                println("[firebase] $msg")
            }
        },
    )

    val config = firebaseClientConfig()
    Firebase.initialize(
        Application(),
        FirebaseOptions(
            applicationId = config.applicationId,
            apiKey = config.apiKey,
            projectId = config.projectId,
            storageBucket = config.storageBucket,
            gcmSenderId = config.gcmSenderId,
        ),
    )

    if (FirebaseEnvironment.isEmulatorMode) {
        Firebase.auth.useEmulator(localhostHost, TtrpgFirebase.AUTH_EMULATOR_PORT)
    }
}
