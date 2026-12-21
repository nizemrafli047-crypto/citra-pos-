package com.example.data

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
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object AuthHelper {
    private const val TAG = "Auth"

    suspend fun attemptAutoSignIn(context: Context): Boolean {
        if (Firebase.auth.currentUser != null) return true
        val activity = context.findActivity() ?: return false
        val serverClientId = resolveWebClientId(context) ?: return false
        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(serverClientId)
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val credentialManager = CredentialManager.create(context)
            val result = credentialManager.getCredential(request = request, context = activity)
            handleCredentialResult(result.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.d(TAG, "No authorized credential for silent sign-in: ${e.message}")
            false
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Silent sign-in cancelled", e)
            false
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Silent sign-in failed: ${e.type} ${e.message}")
            false
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected silent sign-in error", e)
            false
        }
    }

    suspend fun onGoogleSignInClicked(context: Context): Result<Unit> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Aktivitas tidak tersedia untuk login Google."))
        val serverClientId = resolveWebClientId(context)
            ?: return Result.failure(IllegalStateException("Konfigurasi Web Client ID belum tersedia."))

        return try {
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val credentialManager = CredentialManager.create(context)
            val result = credentialManager.getCredential(request = request, context = activity)
            val ok = handleCredentialResult(result.credential)
            if (ok) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Kredensial Google tidak valid."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Interactive Google Sign-In cancelled", e)
            Result.failure(IllegalStateException("Login Google dibatalkan."))
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account available", e)
            Result.failure(IllegalStateException("Tidak ada akun Google tersedia di perangkat ini."))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager error: ${e.type}", e)
            Result.failure(IllegalStateException("Gagal masuk Google: ${e.message ?: e.type}"))
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected Google Sign-In error", e)
            Result.failure(IllegalStateException("Gagal masuk Google: ${e.message ?: "kesalahan tidak dikenal"}"))
        }
    }

    private suspend fun handleCredentialResult(credential: androidx.credentials.Credential): Boolean {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val authCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            Firebase.auth.signInWithCredential(authCredential).await()
            return Firebase.auth.currentUser != null
        }
        return false
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed clearing credential state", e)
            }
            try {
                Firebase.auth.signOut()
            } catch (e: Exception) {
                Log.w(TAG, "Failed Firebase signOut", e)
            }
        }
    }

    private fun resolveWebClientId(context: Context): String? {
        return try {
            context.getString(R.string.default_web_client_id).takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.getString(resId).takeIf { it.isNotBlank() } else null
        }
    }
}
