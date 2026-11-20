package com.example.myttrpgapp

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.example.myttrpgapp.data.firebase.FirebaseEnvironment
import com.example.myttrpgapp.data.firebase.initFirebase
import com.example.myttrpgapp.di.initKoin

fun main() {
    // `FIREBASE_EMULATOR=1 ./gradlew :desktopApp:run` targets the local emulator suite.
    if (System.getenv("FIREBASE_EMULATOR") == "1") {
        FirebaseEnvironment.useEmulators = true
    }
    initFirebase()
    initKoin()

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "MyTTRPGApp",
        ) {
            App()
        }
    }
}
