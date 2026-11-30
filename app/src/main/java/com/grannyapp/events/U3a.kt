package com.grannyapp.events

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** A regular Longridge u3a group, so nobody has to type its dates in. */
data class U3aGroup(
    val id: String,
    val name: String,
    val rule: String,
    val start: LocalTime?,
    val end: LocalTime?,
    val note: String,
)

/**
 * Meeting patterns from the Longridge u3a groups page (November 2026). Where no
 * time is published the event shows as "all day"; check the monthly bulletin.
 */
val U3A_GROUPS = listOf(
    U3aGroup("walking", "u3a Walking group", "FREQ=MONTHLY;BYDAY=1WE", null, null, "First Wednesday. Check the bulletin for the start point."),
    U3aGroup("cardmaking", "u3a Card Making & Crochet", "FREQ=MONTHLY;BYDAY=2MO,4MO", LocalTime.of(10, 0), LocalTime.of(12, 0), "2nd and 4th Monday, 10am to 12."),
    U3aGroup("artscrafts", "u3a Arts and Crafts", "FREQ=MONTHLY;BYDAY=2FR,4FR", LocalTime.of(10, 0), LocalTime.of(12, 0), "2nd and 4th Friday, 10am to 12."),
    U3aGroup("sewing", "u3a Sewing Crafts", "FREQ=MONTHLY;BYDAY=1MO,3MO", null, null, "1st and 3rd Monday."),
    U3aGroup("lunch", "u3a Let's Do Lunch", "FREQ=MONTHLY;BYDAY=2FR", null, null, "2nd Friday. Check the bulletin for where."),
)

object U3a {
    fun events(groups: Set<String>, from: LocalDate, days: Int, zone: ZoneId = ZoneId.systemDefault()): List<CalEvent> {
        val to = from.plusDays(days.toLong() - 1)
        return U3A_GROUPS.filter { it.id in groups }.flatMap { g ->
            Recurrence.dates(g.rule, LocalDate.of(2026, 1, 1), to)
                .filter { !it.isBefore(from) }
                .map { d ->
                    CalEvent(
                        title = g.name,
                        location = null,
                        description = g.note,
                        start = (g.start?.let { d.atTime(it) } ?: d.atStartOfDay()).atZone(zone),
                        end = g.end?.let { d.atTime(it).atZone(zone) },
                        allDay = g.start == null,
                    )
                }
        }
    }

}

/** "Leave by" times, and the bus pass rule: free on weekdays from 9:30am. */
object LeaveBy {
    private val BUS_PASS_FROM: LocalTime = LocalTime.of(9, 30)

    fun time(e: CalEvent, travelMinutes: Int): LocalDateTime? =
        if (e.allDay) null else e.start.toLocalDateTime().minusMinutes(travelMinutes.toLong())

    fun busPassWarning(leave: LocalDateTime): String? {
        val weekday = leave.dayOfWeek != DayOfWeek.SATURDAY && leave.dayOfWeek != DayOfWeek.SUNDAY
        return if (weekday && leave.toLocalTime().isBefore(BUS_PASS_FROM))
            "Your bus pass isn't free until 9:30am on weekdays."
        else null
    }
}
