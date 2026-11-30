package com.grannyapp.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class IcalTest {
    private val london = ZoneId.of("Europe/London")

    private fun cal(vararg events: String) =
        "BEGIN:VCALENDAR\r\nVERSION:2.0\r\n" + events.joinToString("") + "END:VCALENDAR\r\n"

    private fun ev(vararg lines: String) = "BEGIN:VEVENT\r\n" + lines.joinToString("\r\n") + "\r\nEND:VEVENT\r\n"

    @Test
    fun singleEventWithFoldedTextAndEscapes() {
        val text = cal(
            ev(
                "UID:1",
                "DTSTART;TZID=Europe/London:20261202T100000",
                "DTEND;TZID=Europe/London:20261202T120000",
                "SUMMARY:u3a Walking\\, Alston",
                "LOCATION:Longridge Civic Hall\\nBerry Lane",
                "DESCRIPTION:Bring a flask and",
                "  sturdy boots",
            )
        )
        val evs = Ical.upcoming(text, LocalDate.of(2026, 12, 1), 7, london)
        assertEquals(1, evs.size)
        val e = evs[0]
        assertEquals("u3a Walking, Alston", e.title)
        assertEquals("Longridge Civic Hall\nBerry Lane", e.location)
        assertEquals("Bring a flask and sturdy boots", e.description)
        assertEquals(10, e.start.hour)
        assertEquals(12, e.end!!.hour)
    }

    @Test
    fun utcTimesShowInLocalSummerTime() {
        val text = cal(ev("UID:2", "DTSTART:20260701T090000Z", "SUMMARY:Craft club"))
        val evs = Ical.upcoming(text, LocalDate.of(2026, 7, 1), 1, london)
        assertEquals(10, evs.single().start.hour) // BST is UTC+1
    }

    @Test
    fun weeklyRepeatWithExdate() {
        val text = cal(
            ev(
                "UID:3",
                "DTSTART;TZID=Europe/London:20260106T100000",
                "RRULE:FREQ=WEEKLY;BYDAY=TU",
                "EXDATE;TZID=Europe/London:20261208T100000",
                "SUMMARY:Walking group",
            )
        )
        val evs = Ical.upcoming(text, LocalDate.of(2026, 12, 1), 21, london)
        val dates = evs.map { it.start.toLocalDate() }
        assertEquals(listOf(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15)), dates)
    }

    @Test
    fun monthlySecondTuesdayAndLastFriday() {
        val text = cal(
            ev("UID:4", "DTSTART;TZID=Europe/London:20260113T193000", "RRULE:FREQ=MONTHLY;BYDAY=2TU", "SUMMARY:WI meeting"),
            ev("UID:5", "DTSTART;TZID=Europe/London:20260130T140000", "RRULE:FREQ=MONTHLY;BYDAY=-1FR", "SUMMARY:u3a monthly meeting"),
        )
        val evs = Ical.upcoming(text, LocalDate.of(2026, 12, 1), 31, london)
        val wi = evs.filter { it.title == "WI meeting" }.map { it.start.toLocalDate() }
        val u3a = evs.filter { it.title == "u3a monthly meeting" }.map { it.start.toLocalDate() }
        assertEquals(listOf(LocalDate.of(2026, 12, 8)), wi)
        assertEquals(listOf(LocalDate.of(2026, 12, 25)), u3a)
    }

    @Test
    fun bySetPosMeansNthWeekday() {
        val dates = Recurrence.dates("FREQ=MONTHLY;BYDAY=WE;BYSETPOS=1", LocalDate.of(2026, 1, 7), LocalDate.of(2026, 3, 31))
        assertEquals(listOf(LocalDate.of(2026, 1, 7), LocalDate.of(2026, 2, 4), LocalDate.of(2026, 3, 4)), dates)
    }

    @Test
    fun countAndUntilStopRepeats() {
        assertEquals(
            3,
            Recurrence.dates("FREQ=DAILY;COUNT=3", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)).size,
        )
        assertEquals(
            listOf(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 15)),
            Recurrence.dates("FREQ=WEEKLY;INTERVAL=2;UNTIL=20260120T000000Z", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)),
        )
    }

    @Test
    fun movedOccurrenceReplacesOriginal() {
        val text = cal(
            ev("UID:6", "DTSTART;TZID=Europe/London:20261103T100000", "RRULE:FREQ=WEEKLY", "SUMMARY:Card making"),
            ev(
                "UID:6",
                "RECURRENCE-ID;TZID=Europe/London:20261208T100000",
                "DTSTART;TZID=Europe/London:20261209T140000",
                "SUMMARY:Card making (moved)",
            ),
        )
        val evs = Ical.upcoming(text, LocalDate.of(2026, 12, 7), 7, london)
        assertEquals(1, evs.size)
        assertEquals("Card making (moved)", evs[0].title)
        assertEquals(LocalDate.of(2026, 12, 9), evs[0].start.toLocalDate())
    }

    @Test
    fun cancelledAndAlarmsIgnored() {
        val text = cal(
            ev("UID:7", "DTSTART;VALUE=DATE:20261205", "SUMMARY:Christmas fair", "BEGIN:VALARM", "SUMMARY:Alarm", "END:VALARM"),
            ev("UID:8", "DTSTART;VALUE=DATE:20261205", "SUMMARY:Off", "STATUS:CANCELLED"),
        )
        val evs = Ical.upcoming(text, LocalDate.of(2026, 12, 1), 7, london)
        assertEquals(1, evs.size)
        assertEquals("Christmas fair", evs[0].title)
        assertTrue(evs[0].allDay)
    }
}
