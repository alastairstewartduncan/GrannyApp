package com.grannyapp.events

import android.content.Context
import com.grannyapp.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

object Diary {
    data class Result(val events: List<CalEvent>, val fromSavedCopy: Boolean, val calendarProblem: Boolean)

    /** Everything on: the family calendar plus her u3a groups. */
    suspend fun upcoming(ctx: Context, from: LocalDate, days: Int): Result = withContext(Dispatchers.Default) {
        val prefs = Prefs(ctx)
        val url = prefs.calendarUrl
        var saved = false
        var problem = false
        val fromCalendar = if (url.isBlank()) emptyList() else try {
            val r = CalendarRepo.load(ctx, url)
            saved = r.fromSavedCopy
            Ical.upcoming(r.text, from, days)
        } catch (e: Exception) {
            problem = true
            emptyList()
        }
        val all = (fromCalendar + U3a.events(prefs.u3aGroups, from, days))
            .sortedWith(compareBy<CalEvent>({ it.start.toLocalDate() }, { !it.allDay }, { it.start }))
        Result(all, saved, problem)
    }
}
