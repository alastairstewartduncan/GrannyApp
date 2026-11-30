package com.grannyapp.events

import android.content.Context
import com.grannyapp.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Fetches the family calendar, keeping the last good copy for when the internet is off. */
object CalendarRepo {
    data class Result(val text: String, val fromSavedCopy: Boolean)

    suspend fun load(ctx: Context, url: String): Result = withContext(Dispatchers.IO) {
        val cache = File(ctx.filesDir, "calendar.ics")
        try {
            val fixed = url.trim().replaceFirst(Regex("^webcal://", RegexOption.IGNORE_CASE), "https://")
            val text = Net.getText(fixed)
            if (!text.contains("BEGIN:VCALENDAR")) throw IllegalStateException("Not a calendar")
            cache.writeText(text)
            Result(text, false)
        } catch (e: Exception) {
            if (cache.exists()) Result(cache.readText(), true) else throw e
        }
    }
}
