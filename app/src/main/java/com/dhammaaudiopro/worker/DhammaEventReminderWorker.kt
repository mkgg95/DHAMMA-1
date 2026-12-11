package com.dhammaaudiopro.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.MainActivity
import com.dhammaaudiopro.data.local.DhammaDatabase
import com.dhammaaudiopro.data.model.DhammaEvent
import java.util.concurrent.TimeUnit

/**
 * Play-Policy compliant WorkManager reminder worker for verified Dhamma Live & Events
 * (uses OneTimeWorkRequest without requiring SCHEDULE_EXACT_ALARM).
 */
class DhammaEventReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val eventId = inputData.getString(KEY_EVENT_ID).orEmpty()
        val title = inputData.getString(KEY_TITLE).orEmpty().ifBlank { "တရားပွဲ အစီအစဉ်" }
        val sayadaw = inputData.getString(KEY_SAYADAW).orEmpty()
        val timeText = inputData.getString(KEY_TIME_TEXT).orEmpty()

        val canNotify = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (canNotify) {
            ensureChannel(applicationContext)
            val contentText = buildString {
                if (sayadaw.isNotBlank()) append(sayadaw)
                if (timeText.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(timeText)
                }
                if (isEmpty()) append("တရားပွဲ စတင်ရန် နီးကပ်နေပါပြီ")
            }

            val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_EVENTS, true)
                putExtra(KEY_EVENT_ID, eventId)
            }
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                eventId.hashCode(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_dhamma)
                .setContentTitle("တရားပွဲ အသိပေးချက် · $title")
                .setContentText(contentText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            try {
                NotificationManagerCompat.from(applicationContext).notify(
                    (eventId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1000),
                    notification
                )
            } catch (_: SecurityException) {
            }
        }

        if (eventId.isNotBlank()) {
            runCatching {
                DhammaDatabase.getInstance(applicationContext).dhammaEventDao().deleteReminder(eventId)
            }
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "dhamma_event_reminders"
        const val EXTRA_OPEN_EVENTS = "extra_open_events"
        const val KEY_EVENT_ID = "event_id"
        const val KEY_TITLE = "event_title"
        const val KEY_SAYADAW = "event_sayadaw"
        const val KEY_TIME_TEXT = "event_time_text"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val mgr = context.getSystemService(NotificationManager::class.java) ?: return
                if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.events_reminder_channel_name),
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = context.getString(R.string.events_reminder_channel_description)
                    }
                    mgr.createNotificationChannel(channel)
                }
            }
        }
    }
}

object DhammaEventReminderScheduler {
    fun uniqueWorkName(eventId: String): String {
        val safe = eventId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return "dhamma_event_rem_$safe"
    }

    fun computeDelayMs(
        startTimeEpochMs: Long,
        leadMinutes: Int = 30,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Pair<Long, Long> {
        if (startTimeEpochMs <= 0L) return nowEpochMs to 0L
        val targetTrigger = startTimeEpochMs - leadMinutes * 60_000L
        val delayMs = (targetTrigger - nowEpochMs).coerceAtLeast(0L)
        return (nowEpochMs + delayMs) to delayMs
    }

    fun scheduleReminder(
        context: Context,
        event: DhammaEvent,
        leadMinutes: Int = 30
    ): Long {
        DhammaEventReminderWorker.ensureChannel(context)
        val (scheduledAtMs, delayMs) = computeDelayMs(event.startTimeEpochMs, leadMinutes)
        val input = workDataOf(
            DhammaEventReminderWorker.KEY_EVENT_ID to event.id,
            DhammaEventReminderWorker.KEY_TITLE to event.title,
            DhammaEventReminderWorker.KEY_SAYADAW to event.sayadawName,
            DhammaEventReminderWorker.KEY_TIME_TEXT to event.eventDateText
        )
        val request = OneTimeWorkRequestBuilder<DhammaEventReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag("dhamma_event_reminder")
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName(event.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
        return scheduledAtMs
    }

    fun cancelReminder(context: Context, eventId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(eventId))
    }
}
