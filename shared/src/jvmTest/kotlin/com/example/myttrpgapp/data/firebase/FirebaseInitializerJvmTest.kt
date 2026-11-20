package com.example.myttrpgapp.data.firebase

import com.example.myttrpgapp.di.dataModule
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import org.koin.test.check.checkModules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Smoke tests for the desktop bootstrap: Firebase options must be installed before any
 * Firebase call, and the Koin data graph must be resolvable before the UI starts.
 */
class FirebaseInitializerJvmTest {

    @Test
    fun initializesDesktopFirebaseApp() {
        initFirebase()

        assertEquals(TtrpgFirebase.PROJECT_ID, firebaseClientConfig().projectId)
        assertNull(Firebase.auth.currentUser)
    }

    @Test
    fun validatesKoinDataGraph() {
        initFirebase()

        checkModules { modules(dataModule) }
    }
}
