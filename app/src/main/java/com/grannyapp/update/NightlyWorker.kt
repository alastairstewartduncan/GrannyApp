package com.grannyapp.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.grannyapp.Prefs
import com.grannyapp.bus.StopRepository
import com.grannyapp.events.Diary
import com.grannyapp.events.LeaveByWorker
import com.grannyapp.weather.WeatherRepo
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Runs once a night, around 2:30am, on Wi-Fi: refreshes the saved diary and
 * bus stops, then installs a new version of the app if one has been published.
 */
class NightlyWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val prefs = Prefs(ctx)
        runCatching {
            val diary = Diary.upcoming(ctx, LocalDate.now(), 2) // also refreshes the saved calendar
            LeaveByWorker.schedule(ctx, diary.events, prefs.travelMinutes)
        }
        runCatching { WeatherRepo.load(ctx, force = true) }
        runCatching { StopRepository.refreshIfOlderThan(ctx, days = 7) }
        runCatching { com.grannyapp.town.NewsRepo.load(ctx) }
        runCatching { com.grannyapp.care.CareAlarms.reschedule(ctx) }
        runCatching { com.grannyapp.family.FeedWorker.check(ctx) }
        Updater.checkAndInstall(ctx) // last, because a successful update restarts the app
        return Result.success()
    }

    companion object {
        fun schedule(ctx: Context) {
            val now = LocalDateTime.now()
            var next = LocalDate.now().atTime(LocalTime.of(2, 30))
            if (!next.isAfter(now)) next = next.plusDays(1)
            val request = PeriodicWorkRequestBuilder<NightlyWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.UNMETERED)
                        .setRequiresBatteryNotLow(true)
                        .build()
                )
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork("nightly", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
