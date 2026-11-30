package com.grannyapp.walks

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.grannyapp.Geo
import com.grannyapp.LatLon
import com.grannyapp.Prefs
import com.grannyapp.events.LeaveByWorker
import com.grannyapp.events.clockLabel
import com.grannyapp.locationLink
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Walk check-in: she says how long she'll be. At that time the phone asks
 * "Are you back?". If she still hasn't tapped "I'm back" 20 minutes later,
 * the phone texts her family with where she set off from.
 */
object WalkCheckIn {
    private const val WORK = "walk-check"
    private const val GRACE_MINUTES = 20L

    data class Active(val backBy: LocalDateTime, val start: LatLon, val name: String)

    fun active(prefs: Prefs): Active? {
        val p = prefs.activeWalk.split('|')
        if (p.size < 4) return null
        val ms = p[0].toLongOrNull() ?: return null
        val lat = p[1].toDoubleOrNull() ?: return null
        val lon = p[2].toDoubleOrNull() ?: return null
        return Active(LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault()), LatLon(lat, lon), p[3])
    }

    fun start(ctx: Context, hours: Double, from: LatLon?, name: String) {
        val backBy = LocalDateTime.now().plusMinutes((hours * 60).toLong())
        val ms = backBy.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val start = from ?: Geo.LONGRIDGE
        Prefs(ctx).activeWalk = "$ms|${start.lat}|${start.lon}|${name.replace('|', ' ')}"
        val req = OneTimeWorkRequestBuilder<WalkCheckWorker>()
            .setInitialDelay((hours * 60).toLong(), TimeUnit.MINUTES)
            .setInputData(workDataOf("stage" to 1))
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, req)
    }

    fun finish(ctx: Context) {
        Prefs(ctx).activeWalk = ""
        WorkManager.getInstance(ctx).cancelUniqueWork(WORK)
    }

    internal fun scheduleFollowUp(ctx: Context) {
        val req = OneTimeWorkRequestBuilder<WalkCheckWorker>()
            .setInitialDelay(GRACE_MINUTES, TimeUnit.MINUTES)
            .setInputData(workDataOf("stage" to 2))
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, req)
    }

    fun canText(ctx: Context) =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun lastKnown(ctx: Context): LatLon? {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) return null
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
            ?.let { LatLon(it.latitude, it.longitude) }
    }

    fun overdueMessage(a: Active, lastSeen: LatLon?): String = buildString {
        append("Automatic message from my phone: I went for a walk")
        if (a.name.isNotBlank()) append(" (${a.name})")
        append(" and planned to be back by ${clockLabel(a.backBy)}, but I haven't checked in yet. ")
        append("I set off from ${locationLink(a.start.lat, a.start.lon)}")
        if (lastSeen != null && Geo.distanceMetres(lastSeen, a.start) > 100) {
            append(". My phone was last at ${locationLink(lastSeen.lat, lastSeen.lon)}")
        }
    }
}

class WalkCheckWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val prefs = Prefs(ctx)
        val walk = WalkCheckIn.active(prefs) ?: return Result.success()
        when (inputData.getInt("stage", 1)) {
            1 -> {
                LeaveByWorker.notify(ctx, "🥾 Are you back from your walk?", "Open the app and tap \"I'm back home\".", 1003)
                WalkCheckIn.scheduleFollowUp(ctx)
            }
            else -> {
                val family = prefs.contacts
                if (family.isNotEmpty() && WalkCheckIn.canText(ctx)) {
                    val text = WalkCheckIn.overdueMessage(walk, WalkCheckIn.lastKnown(ctx))
                    val sms: SmsManager = if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(SmsManager::class.java)
                    else @Suppress("DEPRECATION") SmsManager.getDefault()
                    family.forEach { c ->
                        runCatching { sms.sendMultipartTextMessage(c.phone, null, sms.divideMessage(text), null, null) }
                    }
                    LeaveByWorker.notify(ctx, "Family have been told", "Your family got a text because you hadn't checked in. Tap \"I'm back home\" when you're safe.", 1003)
                } else {
                    LeaveByWorker.notify(ctx, "🥾 Please check in", "You haven't tapped \"I'm back home\" yet.", 1003)
                }
            }
        }
        return Result.success()
    }
}
