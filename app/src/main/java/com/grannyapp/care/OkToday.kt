package com.grannyapp.care

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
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
import com.grannyapp.MainActivity
import com.grannyapp.Prefs
import com.grannyapp.R
import com.grannyapp.Sms
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object OkToday {
    fun tappedToday(prefs: Prefs): LocalTime? = OkPlan.tappedOn(prefs.okLast, LocalDate.now())

    /** Records the tap and texts family. Returns how many were texted in the background (0 if she'll send it herself). */
    fun send(ctx: Context): Int {
        val prefs = Prefs(ctx)
        val now = LocalTime.now().withSecond(0).withNano(0)
        prefs.okLast = "${LocalDate.now()}|$now"
        NotificationManagerCompat.from(ctx).cancel(NOTIFICATION_ID)
        val text = OkPlan.message(now)
        val n = Sms.sendToAll(ctx, prefs.contacts, text)
        if (n == 0 && prefs.contacts.isNotEmpty() && !Sms.canSend(ctx)) Sms.openForAll(ctx, prefs.contacts, text)
        return n
    }

    fun schedule(ctx: Context) {
        val prefs = Prefs(ctx)
        val now = LocalDateTime.now()
        val next = OkPlan.nextCheck(now, prefs.okRemindAt, prefs.okAlertAt)
        val req = OneTimeWorkRequestBuilder<OkWorker>()
            .setInitialDelay(Duration.between(now, next).plusSeconds(30))
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork("ok-today", ExistingWorkPolicy.REPLACE, req)
    }

    const val NOTIFICATION_ID = 1010
    private const val CHANNEL = "ok_today"

    fun remind(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "I'm OK today", NotificationManager.IMPORTANCE_HIGH))
        val open = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val openPi = PendingIntent.getActivity(ctx, 10, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val okPi = PendingIntent.getBroadcast(
            ctx, 11, Intent(ctx, OkReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("👍 Are you OK today?")
            .setContentText("Tap \"I'm OK\" and the family will know you're well.")
            .setContentIntent(openPi)
            .addAction(0, "👍 I'm OK", okPi)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(NOTIFICATION_ID, n)
        } catch (e: SecurityException) {
            // Notifications are off.
        }
    }
}

class OkWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val prefs = Prefs(ctx)
        val now = LocalDateTime.now()
        when (OkPlan.due(now, prefs.okLast, prefs.okRemindAt, prefs.okAlertAt, prefs.okNotified)) {
            "remind" -> {
                OkToday.remind(ctx)
                prefs.okNotified = prefs.okNotified + "${now.toLocalDate()}|remind"
            }
            "alert" -> {
                Sms.sendToAll(ctx, prefs.contacts, OkPlan.familyAlert(now.toLocalTime()))
                prefs.okNotified = prefs.okNotified + "${now.toLocalDate()}|alert" + "${now.toLocalDate()}|remind"
            }
        }
        OkToday.schedule(ctx)
        return Result.success()
    }
}

/** The "I'm OK" button on the reminder notification. */
class OkReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val n = OkToday.send(context)
        if (n > 0) android.widget.Toast.makeText(context, "Thank you. The family know you're OK.", android.widget.Toast.LENGTH_LONG).show()
    }
}
