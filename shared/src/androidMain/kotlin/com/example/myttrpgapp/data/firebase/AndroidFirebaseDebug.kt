package com.example.myttrpgapp.data.firebase

/**
 * Development switch for the Android target.
 *
 * Set [USE_EMULATORS] to `true` while running
 * `firebase emulators:start --only auth,dataconnect` from `firestore-ttrpgapp`.
 * Android always talks to `10.0.2.2`, which is the emulator's alias for the host machine.
 */
object AndroidFirebaseDebug {
    const val USE_EMULATORS: Boolean = false
}
