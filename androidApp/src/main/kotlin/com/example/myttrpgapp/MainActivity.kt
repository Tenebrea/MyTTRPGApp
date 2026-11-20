package com.example.myttrpgapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.myttrpgapp.data.auth.AndroidHost
import com.example.myttrpgapp.data.firebase.AndroidFirebaseDebug
import com.example.myttrpgapp.data.firebase.FirebaseEnvironment
import com.example.myttrpgapp.data.firebase.initFirebase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Credential Manager needs a live activity to launch the Google sign-in UI.
        AndroidHost.activity = this

        if (AndroidFirebaseDebug.USE_EMULATORS) {
            FirebaseEnvironment.useEmulators = true
        }
        initFirebase()

        setContent {
            App()
        }
    }

    override fun onDestroy() {
        if (AndroidHost.activity === this) {
            AndroidHost.activity = null
        }
        super.onDestroy()
    }
}
