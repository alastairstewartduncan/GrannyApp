package com.grannyapp.events

import android.Manifest
import android.annotation.SuppressLint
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
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.grannyapp.MainActivity
import com.grannyapp.Prefs
import com.grannyapp.R
import com.grannyapp.weather.WeatherRepo
import java.time.LocalDate
import kotlin.math.roundToInt
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Runs about once an hour. The first run after 5pm each day looks at
 * tomorrow's diary and, if anything is on, shows a reminder.
 */
class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        // Keep the step count up to date through the day.
        runCatching { com.grannyapp.walks.Steps.readOnce(applicationContext) }
        if (LocalTime.now().hour < 17) return Result.success()
        val today = LocalDate.now().toString()
        if (prefs.lastReminderDate == today) return Result.success()

        val ctx = applicationContext
        val diary = Diary.upcoming(ctx, LocalDate.now(), 2)
        if (diary.calendarProblem && diary.events.isEmpty()) return Result.success() // try again next hour
        val tomorrow = diary.events.filter { it.start.toLocalDate() == LocalDate.now().plusDays(1) }
        if (tomorrow.isNotEmpty()) showReminder(ctx, tomorrow)
        LeaveByWorker.schedule(ctx, diary.events, prefs.travelMinutes)

        // Bins go out tonight?
        com.grannyapp.bins.Bins.eveningLine(
            com.grannyapp.bins.Bins.on(com.grannyapp.bins.Bins.fromJson(prefs.binsJson), LocalDate.now().plusDays(1))
        )?.let { LeaveByWorker.notify(ctx, "🗑 Bin day tomorrow", it, 1004) }

        // Frost warning for the garden.
        runCatching { WeatherRepo.load(ctx) }.getOrNull()?.day(LocalDate.now().plusDays(1))?.let { d ->
            if (d.minC <= 1.0) {
                LeaveByWorker.notify(
                    ctx, "❄️ Frost tonight",
                    "It could drop to ${d.minC.roundToInt()}°. Bring tender pots in and cover young plants.", 1002,
                )
            }
        }
        prefs.lastReminderDate = today
        return Result.success()
    }

    companion object {
        private const val CHANNEL = "reminders"

        fun schedule(ctx: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.HOURS).build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork("evening-reminder", ExistingPeriodicWorkPolicy.KEEP, request)
        }

        @SuppressLint("MissingPermission")
        fun showReminder(ctx: Context, events: List<CalEvent>) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return

            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Tomorrow's diary", NotificationManager.IMPORTANCE_DEFAULT))

            val lines = events.joinToString("\n") { e ->
                "${timeLabel(e)}  ${e.title}" + (e.location?.let { " ($it)" } ?: "")
            }
            val open = Intent(ctx, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN, MainActivity.OPEN_WHATS_ON)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pending = PendingIntent.getActivity(ctx, 1, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

            val n = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Tomorrow")
                .setContentText(events.first().title)
                .setStyle(NotificationCompat.BigTextStyle().bigText(lines))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(ctx).notify(1001, n)
        }
    }
}
