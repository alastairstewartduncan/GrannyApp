package com.grannyapp.events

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
import com.grannyapp.MainActivity
import com.grannyapp.R
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** "Time to get ready: leave in 15 minutes for Card Making (10am)." */
class LeaveByWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val title = inputData.getString("title") ?: return Result.success()
        val text = inputData.getString("text") ?: ""
        notify(applicationContext, title, text, inputData.getInt("id", 3000))
        return Result.success()
    }

    companion object {
        private const val CHANNEL = "leave_by"
        private const val WARN_MINUTES = 15L

        /** Sets a reminder 15 minutes before each "leave by" time in the next two days. */
        fun schedule(ctx: Context, events: List<CalEvent>, travelMinutes: Int) {
            val now = LocalDateTime.now()
            val wm = WorkManager.getInstance(ctx)
            for (e in events) {
                if (e.description == Diary.APPOINTMENT) continue // has its own spoken alarm
                val leave = LeaveBy.time(e, travelMinutes) ?: continue
                val at = leave.minusMinutes(WARN_MINUTES)
                if (!at.isAfter(now) || at.isAfter(now.plusDays(2))) continue
                val key = "leave-${e.title.hashCode()}-${e.start.toLocalDateTime()}"
                val time = e.start.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a")).lowercase()
                val text = buildString {
                    append("Leave by ${leave.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a")).lowercase()} for $time.")
                    e.location?.let { append(" $it.") }
                    LeaveBy.busPassWarning(leave)?.let { append(" $it") }
                }
                val req = OneTimeWorkRequestBuilder<LeaveByWorker>()
                    .setInitialDelay(Duration.between(now, at).toMinutes(), TimeUnit.MINUTES)
                    .setInputData(workDataOf("title" to "Time to get ready: ${e.title}", "text" to text, "id" to (key.hashCode() and 0xFFFF) + 3000))
                    .build()
                wm.enqueueUniqueWork(key, ExistingWorkPolicy.REPLACE, req)
            }
        }

        fun notify(ctx: Context, title: String, text: String, id: Int) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Time to leave", NotificationManager.IMPORTANCE_HIGH))
            val open = Intent(ctx, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN, MainActivity.OPEN_WHATS_ON)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pending = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val n = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            try {
                NotificationManagerCompat.from(ctx).notify(id, n)
            } catch (e: SecurityException) {
                // Notifications are off.
            }
        }
    }
}
