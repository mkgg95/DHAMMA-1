package com.dhammaaudiopro.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.model.AccountUser
import com.dhammaaudiopro.data.remote.CloudSyncRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import java.util.concurrent.TimeUnit

class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (FirebaseApp.getApps(applicationContext).isEmpty()) {
            return Result.success()
        }
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            ?: return Result.success()

        val accountUser = AccountUser(
            uid = currentUser.uid,
            email = currentUser.email.orEmpty(),
            displayName = currentUser.displayName?.takeIf { it.isNotBlank() }
                ?: currentUser.email.orEmpty().substringBefore('@'),
            photoUrl = currentUser.photoUrl?.toString().orEmpty(),
            isSignedIn = true
        )

        val db = DhammaDatabase.getInstance(applicationContext)
        val syncRepo = CloudSyncRepository(applicationContext, db)
        val res = syncRepo.syncAll(accountUser, isExplicitBackup = false)

        return if (res.isSuccess) {
            Result.success()
        } else if (runAttemptCount < 3) {
            Result.retry()
        } else {
            Result.failure()
        }
    }

    companion object {
        private const val UNIQUE_SYNC_WORK = "dhamma_cloud_sync_pending"

        fun enqueuePendingSync(context: Context) {
            val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
                ?: return
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<CloudSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            wm.enqueueUniqueWork(UNIQUE_SYNC_WORK, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
