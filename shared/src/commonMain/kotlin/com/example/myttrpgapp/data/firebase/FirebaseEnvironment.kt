package com.example.myttrpgapp.data.firebase

/**
 * Runtime switch between the local Firebase emulator suite and the real project.
 *
 * Platform entry points must set [useEmulators] before [initFirebase] is called.
 */
object FirebaseEnvironment {
    var useEmulators: Boolean = false

    val isEmulatorMode: Boolean
        get() = useEmulators
}

/** Host that reaches the developer machine from this platform. */
expect val localhostHost: String
