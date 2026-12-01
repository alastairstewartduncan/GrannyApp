package com.grannyapp.events

import android.content.Context
import com.grannyapp.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

object Diary {
    /** Marks diary entries that came from the app's own appointments list. */
    const val APPOINTMENT = "granny-appointment"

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
        // Appointments added in the app (doctor, dentist...) show here too. Their spoken alarm
        // is separate, so they are not given a second leave-by notification.
        val zone = java.time.ZoneId.systemDefault()
        val appts = com.grannyapp.care.Care.appointmentsFromJson(prefs.appointmentsJson)
            .filter { !it.at.toLocalDate().isBefore(from) && it.at.toLocalDate().isBefore(from.plusDays(days.toLong())) }
            .map { CalEvent(it.title, it.place.ifBlank { null }, APPOINTMENT, it.at.atZone(zone), it.at.plusHours(1).atZone(zone), false) }
        val all = (fromCalendar + U3a.events(prefs.u3aGroups, from, days) + appts)
            .sortedWith(compareBy<CalEvent>({ it.start.toLocalDate() }, { !it.allDay }, { it.start }))
        Result(all, saved, problem)
    }
}
