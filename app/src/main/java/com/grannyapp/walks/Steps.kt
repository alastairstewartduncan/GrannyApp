package com.grannyapp.walks

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.grannyapp.Prefs
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import kotlin.coroutines.resume

object Steps {
    fun hasSensor(ctx: Context) =
        ctx.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null

    fun allowed(ctx: Context) = Build.VERSION.SDK_INT < 29 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

    /** Today's steps as last recorded, or null if none recorded today. */
    fun today(prefs: Prefs, today: LocalDate = LocalDate.now()): Long? =
        StepMath.parse(prefs.stepState)?.takeIf { it.date == today }?.today

    fun record(ctx: Context, reading: Long): Long {
        val prefs = Prefs(ctx)
        val today = LocalDate.now()
        val s = StepMath.update(StepMath.parse(prefs.stepState), reading, today)
        prefs.stepState = s.line()
        prefs.stepHistory = StepMath.history(prefs.stepHistory, today, s.today)
        return s.today
    }

    /** Reads the counter once, for the background check. */
    suspend fun readOnce(ctx: Context): Long? {
        if (!allowed(ctx)) return null
        val sm = ctx.getSystemService(SensorManager::class.java) ?: return null
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return null
        val value = withTimeoutOrNull(10_000) {
            suspendCancellableCoroutine<Long> { cont ->
                val l = object : SensorEventListener {
                    override fun onSensorChanged(e: SensorEvent) {
                        sm.unregisterListener(this)
                        if (cont.isActive) cont.resume(e.values[0].toLong())
                    }
                    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
                }
                sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                cont.invokeOnCancellation { sm.unregisterListener(l) }
            }
        } ?: return null
        return record(ctx, value)
    }
}

/** Today's steps, kept up to date while the screen is showing. Null if the phone can't count steps. */
@Composable
fun rememberStepsToday(allowed: Boolean): State<Long?> {
    val ctx = LocalContext.current
    val state = remember { mutableStateOf(Steps.today(Prefs(ctx))) }
    DisposableEffect(allowed) {
        val sm = ctx.getSystemService(SensorManager::class.java)
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { state.value = Steps.record(ctx, e.values[0].toLong()) }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (allowed && sensor != null) sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm?.unregisterListener(l) }
    }
    return state
}
