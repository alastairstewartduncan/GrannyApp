package com.grannyapp.weather

import android.content.Context
import com.grannyapp.Geo
import com.grannyapp.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object WeatherRepo {
    private const val MAX_AGE_MS = 30L * 60 * 1000

    /** Granny lives in Longridge, so the forecast is always for there: no location needed. */
    suspend fun load(ctx: Context, force: Boolean = false): Weather = withContext(Dispatchers.IO) {
        val cache = File(ctx.filesDir, "weather.json")
        val fresh = cache.exists() && System.currentTimeMillis() - cache.lastModified() < MAX_AGE_MS
        if (fresh && !force) return@withContext WeatherApi.parse(cache.readText())
        try {
            val text = Net.getText(WeatherApi.url(Geo.LONGRIDGE.lat, Geo.LONGRIDGE.lon))
            val w = WeatherApi.parse(text)
            cache.writeText(text)
            w
        } catch (e: Exception) {
            if (cache.exists()) WeatherApi.parse(cache.readText()) else throw e
        }
    }
}
