package com.example.myttrpgapp.data.auth

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** Set by the Android entry point so platform services can reach the running app. */
object AndroidHost {
    var activity: Activity? = null
    var appContext: Context? = null

    /** Set by MainActivity; launches the system "create document" picker. */
    var createDocument: ((String, (Uri?) -> Unit) -> Unit)? = null

    /** Set by MainActivity; launches the system image picker. */
    var pickImage: (((Uri?) -> Unit) -> Unit)? = null
}

actual fun createGoogleSignInProvider(): GoogleSignInProvider = AndroidGoogleSignInProvider()

private class AndroidGoogleSignInProvider : GoogleSignInProvider {

    override val isAvailable: Boolean
        get() = AndroidHost.activity != null && webClientId() != null

    override suspend fun requestIdToken(): String? {
        val activity = AndroidHost.activity ?: return null
        val clientId = webClientId() ?: return null

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(
                GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build(),
            )
            .build()

        return try {
            val credential = CredentialManager.create(activity)
                .getCredential(context = activity, request = request)
                .credential

            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                GoogleIdTokenCredential.createFrom(credential.data).idToken
            } else {
                null
            }
        } catch (error: GetCredentialException) {
            null
        }
    }

    /**
     * The Google Services plugin only generates `default_web_client_id` once the Android app
     * has an OAuth client in the Firebase console. Without it Google sign-in cannot work,
     * so the button stays hidden instead of failing every time.
     */
    private fun webClientId(): String? {
        val activity = AndroidHost.activity ?: return null
        val resourceId = activity.resources.getIdentifier(
            "default_web_client_id",
            "string",
            activity.packageName,
        )
        return if (resourceId != 0) activity.getString(resourceId).takeIf { it.isNotBlank() } else null
    }
}
