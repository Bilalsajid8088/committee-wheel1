package com.example.ui.auth

import android.content.Context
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
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleSignInResult {
    data object Success : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data object NoCredential : GoogleSignInResult
    data class Error(val message: String) : GoogleSignInResult
}

object AuthHelpers {

    suspend fun attemptAutoSignIn(context: Context): GoogleSignInResult {
        if (Firebase.auth.currentUser != null) return GoogleSignInResult.Success
        return try {
            val credentialManager = CredentialManager.create(context)
            val webClientId = context.getString(R.string.default_web_client_id)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(context = context, request = request)
            handleCredential(result.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            GoogleSignInResult.NoCredential
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (e: GetCredentialException) {
            Log.w("AuthHelpers", "Auto sign-in unavailable: ${e.message}")
            GoogleSignInResult.NoCredential
        } catch (e: Exception) {
            Log.e("AuthHelpers", "Unexpected auto sign-in error", e)
            GoogleSignInResult.Error(e.message ?: "Sign-in failed")
        }
    }

    suspend fun signInWithGoogleButton(context: Context): GoogleSignInResult {
        return try {
            val credentialManager = CredentialManager.create(context)
            val webClientId = context.getString(R.string.default_web_client_id)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val result = credentialManager.getCredential(context = context, request = request)
            handleCredential(result.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.NoCredential
        } catch (e: GetCredentialException) {
            Log.e("AuthHelpers", "Credential error during Google sign-in", e)
            GoogleSignInResult.Error(e.message ?: "Sign-in failed")
        } catch (e: Exception) {
            Log.e("AuthHelpers", "Firebase sign-in error", e)
            GoogleSignInResult.Error(e.message ?: "Sign-in failed")
        }
    }

    private suspend fun handleCredential(credential: androidx.credentials.Credential): GoogleSignInResult {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return try {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential =
                    GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                Firebase.auth.signInWithCredential(firebaseCredential).await()
                GoogleSignInResult.Success
            } catch (e: GoogleIdTokenParsingException) {
                Log.e("AuthHelpers", "Invalid Google ID token response", e)
                GoogleSignInResult.Error(e.message ?: "Invalid Google ID token")
            }
        }
        return GoogleSignInResult.Error("Unsupported credential type")
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            Firebase.auth.signOut()
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("AuthHelpers", "clearCredentialState warning: ${e.message}")
            }
        }
    }
}
