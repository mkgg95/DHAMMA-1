package com.dhammaaudiopro.ui.components

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.dhammaaudiopro.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Jetpack Credential Manager + Google Sign-In helper backed by Firebase Authentication.
 */
object GoogleAuthManager {

    private fun webClientIdOrNull(context: Context): String? {
        // google-services.json is optional for local/offline app builds.
        // The Google Services Gradle plugin normally generates this resource.
        val resourceId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resourceId == 0) return null
        return context.getString(resourceId).takeIf { it.isNotBlank() }
    }

    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        return try {
            Firebase.auth.currentUser?.let { return it }
            val webClientId = webClientIdOrNull(context) ?: return null

            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = CredentialManager.create(context).getCredential(context, request)
            signInWithCredentialResult(result.credential).getOrNull()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun signInWithGoogle(context: Context): Result<FirebaseUser> {
        return try {
            val webClientId = webClientIdOrNull(context)
                ?: return Result.failure(
                    IllegalStateException("Google အကောင့်ချိတ်ဆက်မှု မပြင်ဆင်ရသေးပါ။ Offline အသုံးပြုမှုကို ဆက်လက်အသုံးပြုနိုင်ပါသည်။")
                )
            val googleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()

            val result = CredentialManager.create(context).getCredential(context, request)
            signInWithCredentialResult(result.credential)
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("SIGN_IN_CANCELLED"))
        } catch (_: NoCredentialException) {
            Result.failure(
                IllegalStateException("Google အကောင့် မတွေ့ရှိပါ — ဖုန်းဆက်တင်တွင် Google Account ထည့်သွင်းထားကြောင်း စစ်ဆေးပါ။")
            )
        } catch (e: GetCredentialException) {
            Result.failure(
                IllegalStateException("Google Sign-In ချိတ်ဆက်၍ မရပါ (${e.errorMessage ?: e.localizedMessage ?: "error"})")
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun signInWithCredentialResult(credential: androidx.credentials.Credential): Result<FirebaseUser> {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("အကောင့်ဝင်ရောက်မှု မပြည့်စုံပါ"))
            return Result.success(user)
        }
        return Result.failure(IllegalStateException("မသိရှိသော Credential အမျိုးအစား ဖြစ်နေပါသည်"))
    }

    suspend fun signOut(
        context: Context,
        beforeFirebaseSignOut: suspend () -> Unit
    ) {
        withContext(NonCancellable) {
            runCatching { beforeFirebaseSignOut() }
            runCatching {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
            runCatching { Firebase.auth.signOut() }
        }
    }
}
