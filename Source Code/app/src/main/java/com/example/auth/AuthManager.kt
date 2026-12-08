package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "AuthManager"

object AuthManager {

    val currentUser: FirebaseUser?
        get() = Firebase.auth.currentUser

    internal fun resolveWebClientId(context: Context): String? {
        return try {
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            if (resId != 0) {
                context.getString(resId).trim().takeIf { it.isNotBlank() }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gagal membaca default_web_client_id: ${e.message}")
            null
        }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSuccess: (FirebaseUser) -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        val existing = Firebase.auth.currentUser
        if (existing != null) {
            onSuccess(existing)
            return
        }

        val clientId = resolveWebClientId(context)
        if (clientId == null) {
            Log.w(TAG, "default_web_client_id tidak ditemukan di google-services.json; melewati auto sign-in.")
            onUnauthenticated()
            return
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(context, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    val authResult = Firebase.auth.signInWithCredential(authCredential).await()
                    val user = authResult.user
                    if (user != null) {
                        onSuccess(user)
                    } else {
                        onUnauthenticated()
                    }
                } else {
                    onUnauthenticated()
                }
            } catch (_: NoCredentialException) {
                // Auto sign-in skipped cleanly when no authorized credential is stored
                onUnauthenticated()
            } catch (_: Exception) {
                // Auto sign-in failed silently
                onUnauthenticated()
            }
        }
    }

    fun signInWithGoogle(
        activity: Activity,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSuccess: (FirebaseUser) -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit
    ) {
        val clientId = resolveWebClientId(activity)
        if (clientId == null) {
            onError("Konfigurasi Google Sign-In belum aktif (default_web_client_id tidak ditemukan). Pastikan Google Sign-In aktif di Firebase Console dan unduh ulang google-services.json.")
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    val authResult = Firebase.auth.signInWithCredential(authCredential).await()
                    val user = authResult.user
                    if (user != null) {
                        onSuccess(user)
                    } else {
                        onError("Gagal mengambil data akun Google pengguna.")
                    }
                } else {
                    onError("Tipe kredensial tidak sesuai.")
                }
            } catch (e: NoCredentialException) {
                Log.w(TAG, "Tidak ada kredensial Google yang tersedia: ${e.message}")
                onError("Tidak ada akun Google yang tersedia di perangkat ini.")
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In dibatalkan oleh pengguna: ${e.message}", e)
                onCancelled()
            } catch (e: Exception) {
                Log.e(TAG, "Login Google gagal", e)
                onError(e.localizedMessage ?: "Terjadi kesalahan saat masuk dengan Google.")
            }
        }
    }

    fun signUpWithEmail(
        name: String,
        email: String,
        password: String,
        scope: CoroutineScope,
        onFirebaseSuccess: (FirebaseUser) -> Unit,
        onLocalFallback: (displayName: String, email: String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanName = name.trim().ifBlank { email.substringBefore("@").ifBlank { "Pengguna" } }
        val cleanEmail = email.trim()
        scope.launch {
            try {
                val result = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                val user = result.user
                if (user != null) {
                    runCatching {
                        user.updateProfile(
                            userProfileChangeRequest { displayName = cleanName }
                        ).await()
                    }
                    onFirebaseSuccess(user)
                } else {
                    onLocalFallback(cleanName, cleanEmail)
                }
            } catch (e: FirebaseAuthUserCollisionException) {
                onError("Email ini sudah terdaftar. Silakan masuk menggunakan akun tersebut.")
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                onError("Format email atau kata sandi belum valid (minimal 6 karakter).")
            } catch (e: Exception) {
                Log.w(TAG, "Firebase Email SignUp fallback ke akun lokal: ${e.message}")
                onLocalFallback(cleanName, cleanEmail)
            }
        }
    }

    fun signInWithEmail(
        email: String,
        password: String,
        scope: CoroutineScope,
        onFirebaseSuccess: (FirebaseUser) -> Unit,
        onLocalFallback: (displayName: String, email: String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        val fallbackName = cleanEmail.substringBefore("@")
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Pengguna" }
        scope.launch {
            try {
                val result = Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
                val user = result.user
                if (user != null) {
                    onFirebaseSuccess(user)
                } else {
                    onLocalFallback(fallbackName, cleanEmail)
                }
            } catch (e: FirebaseAuthInvalidUserException) {
                onError("Akun dengan email tersebut belum ditemukan. Yuk daftar dulu!")
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                onError("Email atau kata sandi tidak sesuai. Coba periksa lagi ya.")
            } catch (e: Exception) {
                Log.w(TAG, "Firebase Email SignIn fallback ke akun lokal: ${e.message}")
                onLocalFallback(fallbackName, cleanEmail)
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onComplete: () -> Unit
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Gagal membersihkan kredensial lokal: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onComplete()
                }
            }
        }
    }
}
