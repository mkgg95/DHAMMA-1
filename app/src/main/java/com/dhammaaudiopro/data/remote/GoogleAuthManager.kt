package com.dhammaaudiopro.data.remote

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
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.data.model.AccountUser
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class GoogleAuthManager(context: Context) {

    private val appContext: Context = context.applicationContext
    private val credentialManager: CredentialManager = CredentialManager.create(appContext)
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    fun currentUserSnapshot(): AccountUser = auth.currentUser.toAccountUser()

    fun authStateFlow(): Flow<AccountUser> = callbackFlow {
        val emitSnapshot = {
            trySend(auth.currentUser.toAccountUser())
            Unit
        }
        emitSnapshot()
        val listener = FirebaseAuth.AuthStateListener {
            emitSnapshot()
        }
        auth.addAuthStateListener(listener)
        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }

    suspend fun signInInteractive(hostContext: Context): Result<AccountUser> {
        val activity = hostContext.findActivity()
            ?: return Result.failure(IllegalStateException("Google Sign-In ဖွင့်ရန် Activity မတွေ့ရှိပါ"))

        val webClientId = runCatching { appContext.getString(R.string.default_web_client_id) }.getOrNull().orEmpty()
        if (webClientId.isBlank()) {
            return Result.failure(IllegalStateException("Google Sign-In OAuth Client ID မပြည့်စုံပါ"))
        }

        return try {
            val googleSignInOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val credentialRequest = GetCredentialRequest.Builder()
                .addCredentialOption(googleSignInOption)
                .build()

            val credentialResponse = credentialManager.getCredential(
                request = credentialRequest,
                context = activity
            )

            val credential = credentialResponse.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCredential).await()
                val signedInUser = authResult.user.toAccountUser()
                if (!signedInUser.isSignedIn) {
                    Result.failure(IllegalStateException("Firebase Auth User မရရှိပါ"))
                } else {
                    Result.success(signedInUser)
                }
            } else {
                Result.failure(IllegalStateException("Google ID Token Credential မဟုတ်ပါ"))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Google Sign-In ကို ပယ်ဖျက်လိုက်ပါသည်"))
        } catch (_: NoCredentialException) {
            Result.failure(IllegalStateException("ဖုန်းတွင် Google Account မတွေ့ရှိပါ — Google Account ထည့်သွင်းပြီး ထပ်မံကြိုးစားပါ"))
        } catch (ge: GetCredentialException) {
            Log.e(TAG, "CredentialManager error during Google Sign-In", ge)
            Result.failure(IllegalStateException("Google Sign-In မအောင်မြင်ပါ (${ge.errorMessage ?: ge.type})"))
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Google Sign-In failed", e)
            Result.failure(IllegalStateException("Google Sign-In မအောင်မြင်ပါ — ${e.localizedMessage.orEmpty()}"))
        }
    }

    suspend fun switchAccount(hostContext: Context): Result<AccountUser> {
        signOut()
        return signInInteractive(hostContext)
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            runCatching {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            }
            runCatching {
                auth.signOut()
            }
        }
    }

    private fun FirebaseUser?.toAccountUser(): AccountUser {
        if (this == null) return AccountUser()
        return AccountUser(
            uid = uid,
            email = email.orEmpty(),
            displayName = displayName?.takeIf { it.isNotBlank() } ?: email.orEmpty().substringBefore('@'),
            photoUrl = photoUrl?.toString().orEmpty(),
            isSignedIn = true
        )
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    companion object {
        private const val TAG = "GoogleAuthManager"
    }
}
