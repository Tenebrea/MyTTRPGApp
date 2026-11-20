package com.example.myttrpgapp.data.firebase

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import com.example.myttrpgapp.di.AppGraph
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * Smoke test for the desktop bootstrap: `FirebasePlatform` hooks and `FirebaseOptions`
 * must be installed before any Firebase call, and a fresh install has no signed-in user.
 */
class FirebaseInitializerJvmTest {

    @Test
    fun initializesDesktopFirebaseApp() {
        initFirebase()

        assertEquals(TtrpgFirebase.PROJECT_ID, firebaseClientConfig().projectId)
        assertNull(Firebase.auth.currentUser)
    }

    @Test
    fun buildsAppGraph() {
        initFirebase()

        val repository = AppGraph.authRepository
        assertNull(repository.authState.value)
        assertFalse(repository.isGoogleSignInAvailable)
    }
}
