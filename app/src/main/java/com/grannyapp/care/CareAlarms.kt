package com.grannyapp.care

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.grannyapp.Prefs
import com.grannyapp.R
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Tablet and appointment alarms. Only the next alarm is set with the phone's
 * alarm clock; when it rings, the one after is set. Rebuilt whenever the list
 * changes, the app opens, or the phone restarts.
 */
object CareAlarms {
    const val EXTRA_KEY = "care_key"
    const val EXTRA_TITLE = "care_title"
    const val EXTRA_SPOKEN = "care_spoken"
    const val EXTRA_KIND = "care_kind"
    const val EXTRA_REF = "care_ref"
    const val EXTRA_TIME = "care_time"
    private const val CHANNEL = "care_alarm"
    const val NOTIFICATION_ID = 4000

    fun medicines(prefs: Prefs) = Care.medicinesFromJson(prefs.medicinesJson)
    fun appointments(prefs: Prefs) = Care.appointmentsFromJson(prefs.appointmentsJson)

    fun next(ctx: Context): CareAlarm? {
        val p = Prefs(ctx)
        return Care.upcoming(medicines(p), appointments(p), LocalDateTime.now(), p.travelMinutes).firstOrNull()
    }

    @SuppressLint("ScheduleExactAlarm")
    fun reschedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            ctx, 0, Intent(ctx, CareAlarmReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        am.cancel(pi)
        val alarm = next(ctx) ?: return
        val intent = Intent(ctx, CareAlarmReceiver::class.java).apply { putAlarm(alarm) }
        val fire = PendingIntent.getBroadcast(ctx, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val ms = alarm.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val canExact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        try {
            if (canExact) {
                val show = PendingIntent.getActivity(
                    ctx, 1, Intent(ctx, CareAlarmActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(ms, show), fire)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, fire)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, fire)
        }
    }

    /** "Remind me again in 10 minutes." */
    @SuppressLint("ScheduleExactAlarm")
    fun snooze(ctx: Context, from: Intent, minutes: Long = 10) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val again = Intent(ctx, CareAlarmReceiver::class.java).putExtras(from).putExtra("snoozed", true)
        val pi = PendingIntent.getBroadcast(ctx, 2, again, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val ms = System.currentTimeMillis() + minutes * 60_000
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        }
    }

    fun markTaken(ctx: Context, medId: String, time: java.time.LocalTime, date: LocalDate = LocalDate.now()) {
        val p = Prefs(ctx)
        val keep = date.minusDays(7).toString()
        p.medsTaken = p.medsTaken.filter { it.substringBefore('|') >= keep }.toSet() + Care.takenKey(date, medId, time)
    }

    private fun Intent.putAlarm(a: CareAlarm) {
        putExtra(EXTRA_KEY, a.key)
        putExtra(EXTRA_TITLE, a.title)
        putExtra(EXTRA_SPOKEN, a.spoken)
        putExtra(EXTRA_KIND, a.kind.name)
        putExtra(EXTRA_REF, a.refId)
        putExtra(EXTRA_TIME, a.at.toLocalTime().toString())
    }

    /** Shows the alarm: a full-screen page that speaks, or a loud notification if the phone won't allow that. */
    @SuppressLint("MissingPermission")
    fun ring(ctx: Context, data: Intent) {
        val title = data.getStringExtra(EXTRA_TITLE) ?: return
        val spoken = data.getStringExtra(EXTRA_SPOKEN) ?: title
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL, "Tablets and appointments", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
            )
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
        val open = Intent(ctx, CareAlarmActivity::class.java).putExtras(data)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = PendingIntent.getActivity(ctx, 3, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(spoken)
            .setStyle(NotificationCompat.BigTextStyle().bigText(spoken))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        val allowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (allowed) {
            try {
                NotificationManagerCompat.from(ctx).notify(NOTIFICATION_ID, n)
            } catch (e: SecurityException) {
                // Notifications are off.
            }
        }
    }
}

class CareAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        CareAlarms.ring(context, intent)
        // A snoozed alarm doesn't move the main schedule on.
        if (!intent.getBooleanExtra("snoozed", false)) {
            // Alarms never ring early, so "now" is already past this one and the next is picked.
            CareAlarms.reschedule(context.applicationContext)
        }
    }
}

/** The phone forgets alarms when it restarts, so set them again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            CareAlarms.reschedule(context)
            com.grannyapp.events.ReminderWorker.schedule(context)
            com.grannyapp.update.NightlyWorker.schedule(context)
            com.grannyapp.care.OkToday.schedule(context)
        }
    }
}
