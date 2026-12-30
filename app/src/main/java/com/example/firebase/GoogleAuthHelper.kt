package com.example.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "GoogleAuthHelper"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface AuthAttemptResult {
    data class Success(val user: FirebaseUser) : AuthAttemptResult
    data object Cancelled : AuthAttemptResult
    data object NoCredential : AuthAttemptResult
    data class Error(val message: String) : AuthAttemptResult
}

object GoogleAuthHelper {

    fun getCurrentUser(): FirebaseUser? = runCatching { Firebase.auth.currentUser }.getOrNull()

    private fun resolveServerClientId(context: Context): String? {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId).takeIf { it.isNotBlank() } else null
    }

    suspend fun attemptAutoSignIn(context: Context): AuthAttemptResult {
        val existing = getCurrentUser()
        if (existing != null) return AuthAttemptResult.Success(existing)

        val activity = context.findActivity() ?: return AuthAttemptResult.NoCredential
        val serverClientId = resolveServerClientId(context)
            ?: return AuthAttemptResult.Error("Google Web Client ID missing.")

        return try {
            val credentialManager = CredentialManager.create(context)
            val option = GetGoogleIdOption.Builder()
                .setServerClientId(serverClientId)
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                    ?: return AuthAttemptResult.Error("Firebase sign-in returned no user.")
                AuthAttemptResult.Success(user)
            } else {
                AuthAttemptResult.NoCredential
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Auto Google Sign-In cancelled", e)
            AuthAttemptResult.Cancelled
        } catch (e: NoCredentialException) {
            AuthAttemptResult.NoCredential
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Auto Google Sign-In unavailable: ${e.message}")
            AuthAttemptResult.NoCredential
        } catch (e: Exception) {
            Log.e(TAG, "Auto Google Sign-In failed", e)
            AuthAttemptResult.Error(e.localizedMessage ?: "Auto sign-in failed.")
        }
    }

    suspend fun signInInteractive(context: Context): AuthAttemptResult {
        val activity = context.findActivity()
            ?: return AuthAttemptResult.Error("Unable to find Activity for Google Sign-In.")
        val serverClientId = resolveServerClientId(context)
            ?: return AuthAttemptResult.Error(context.getString(R.string.auth_missing_client_id))

        return try {
            val credentialManager = CredentialManager.create(context)
            val option = GetSignInWithGoogleOption.Builder(serverClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                    ?: return AuthAttemptResult.Error("Google sign-in returned no Firebase user.")
                AuthAttemptResult.Success(user)
            } else {
                AuthAttemptResult.Error("Unsupported credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Interactive Google Sign-In cancelled by user", e)
            AuthAttemptResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google accounts available on device", e)
            AuthAttemptResult.NoCredential
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.e(TAG, "CredentialManager error during Google Sign-In", e)
            AuthAttemptResult.Error(e.localizedMessage ?: "Google Sign-In failed.")
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during Google Sign-In", e)
            AuthAttemptResult.Error(e.localizedMessage ?: "Google Sign-In failed.")
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            runCatching {
                val credentialManager = CredentialManager.create(context)
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { e ->
                Log.w(TAG, "Failed to clear credential state", e)
            }
            runCatching {
                Firebase.auth.signOut()
            }.onFailure { e ->
                Log.e(TAG, "Firebase signOut failed", e)
            }
        }
    }
}
