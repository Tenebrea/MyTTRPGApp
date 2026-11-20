package com.example.myttrpgapp.data.firebase

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth

/**
 * Midpoint host that reaches the developer machine from the Android emulator.
 * A physical device needs the machine's LAN address instead.
 */
actual val localhostHost: String = "10.0.2.2"

/**
 * On Android `FirebaseInitProvider` initializes the app from `google-services.json`
 * before the first activity is created, so there is nothing to configure here beyond
 * optional emulator wiring.
 */
actual fun initFirebase() {
    if (FirebaseEnvironment.isEmulatorMode) {
        Firebase.auth.useEmulator(localhostHost, TtrpgFirebase.AUTH_EMULATOR_PORT)
    }
}
