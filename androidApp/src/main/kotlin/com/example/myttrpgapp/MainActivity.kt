package com.example.myttrpgapp

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.example.myttrpgapp.data.auth.AndroidHost
import com.example.myttrpgapp.data.firebase.AndroidFirebaseDebug
import com.example.myttrpgapp.data.firebase.FirebaseEnvironment
import com.example.myttrpgapp.data.firebase.initFirebase

class MainActivity : ComponentActivity() {

    private var createDocumentCallback: ((Uri?) -> Unit)? = null
    private var pickImageCallback: ((Uri?) -> Unit)? = null

    private val createDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val callback = createDocumentCallback
        createDocumentCallback = null
        callback?.invoke(uri)
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        val callback = pickImageCallback
        pickImageCallback = null
        callback?.invoke(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Credential Manager needs a live activity to launch the Google sign-in UI.
        AndroidHost.activity = this
        AndroidHost.createDocument = { suggestedName, onResult ->
            createDocumentCallback = onResult
            createDocumentLauncher.launch(suggestedName)
        }
        AndroidHost.pickImage = { onResult ->
            pickImageCallback = onResult
            pickImageLauncher.launch("image/*")
        }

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
            AndroidHost.createDocument = null
            AndroidHost.pickImage = null
            createDocumentCallback = null
            pickImageCallback = null
        }
        super.onDestroy()
    }
}
