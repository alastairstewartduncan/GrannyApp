package com.grannyapp.family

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
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.grannyapp.MainActivity
import com.grannyapp.R
import java.util.concurrent.TimeUnit

/** Looks for new things from family every few hours and lets her know. */
class FeedWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        runCatching { check(applicationContext) }
        return Result.success()
    }

    companion object {
        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<FeedWorker>(3, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("family-feed", ExistingPeriodicWorkPolicy.KEEP, req)
        }

        suspend fun check(ctx: Context) {
            val added = FeedRepo.refresh(ctx).mapNotNull { FeedItem.parse(it) }
            if (added.isEmpty()) return
            val from = added.map { it.from }.distinct().joinToString(" and ")
            val what = when {
                added.all { it.kind == FeedItem.Kind.PHOTO } -> if (added.size == 1) "a photo" else "${added.size} photos"
                added.all { it.kind == FeedItem.Kind.VOICE } -> if (added.size == 1) "a voice note" else "${added.size} voice notes"
                added.all { it.kind == FeedItem.Kind.MESSAGE } -> if (added.size == 1) "a message" else "${added.size} messages"
                else -> "${added.size} new things"
            }
            notify(ctx, "💌 New from $from", "$from sent you $what. Tap to see.")
        }

        private fun notify(ctx: Context, title: String, text: String) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel("family_feed", "From the family", NotificationManager.IMPORTANCE_DEFAULT))
            val open = Intent(ctx, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN, MainActivity.OPEN_FEED)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pi = PendingIntent.getActivity(ctx, 5, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val n = NotificationCompat.Builder(ctx, "family_feed")
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            try {
                NotificationManagerCompat.from(ctx).notify(1005, n)
            } catch (e: SecurityException) {
                // Notifications are off.
            }
        }
    }
}
