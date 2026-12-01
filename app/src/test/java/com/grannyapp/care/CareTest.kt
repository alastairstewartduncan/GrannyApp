package com.grannyapp.care

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class CareTest {
    private val meds = listOf(Medicine("bp", "blood pressure tablet", listOf(LocalTime.of(8, 0), LocalTime.of(20, 0)), "With water"))

    @Test fun jsonRoundTrip() {
        val back = Care.medicinesFromJson(Care.medicinesToJson(meds))
        assertEquals(meds, back)
        val appts = listOf(Appointment("a1", "Doctor", LocalDateTime.of(2026, 12, 3, 14, 30), "Longridge Health Centre"))
        assertEquals(appts, Care.appointmentsFromJson(Care.appointmentsToJson(appts)))
        assertEquals(emptyList<Medicine>(), Care.medicinesFromJson("not json"))
    }

    @Test fun nextAlarmsAreInOrder() {
        val now = LocalDateTime.of(2026, 12, 1, 9, 0)
        val appts = listOf(Appointment("a1", "Doctor", LocalDateTime.of(2026, 12, 1, 14, 30), "the surgery"))
        val list = Care.upcoming(meds, appts, now, travelMinutes = 30, days = 1)
        assertEquals(LocalDateTime.of(2026, 12, 1, 13, 45), list[0].at)
        assertEquals(CareAlarm.Kind.APPOINTMENT, list[0].kind)
        assertTrue(list[0].spoken.contains("Leave by 2pm"))
        assertEquals(LocalDateTime.of(2026, 12, 1, 20, 0), list[1].at)
        assertEquals(LocalDateTime.of(2026, 12, 2, 8, 0), list[2].at)
        assertTrue(list[1].spoken.contains("8pm"))
        assertTrue(list[1].spoken.contains("With water"))
    }

    @Test fun pastAppointmentsDoNotRing() {
        val now = LocalDateTime.of(2026, 12, 1, 14, 0)
        val appts = listOf(Appointment("a1", "Doctor", LocalDateTime.of(2026, 12, 1, 14, 30)))
        assertTrue(Care.upcoming(emptyList(), appts, now, 30).isEmpty())
    }

    @Test fun clockWords() {
        assertEquals("8am", Care.clock(LocalTime.of(8, 0)))
        assertEquals("12:30pm", Care.clock(LocalTime.of(12, 30)))
        assertEquals("12am", Care.clock(LocalTime.MIDNIGHT))
    }

    @Test fun todaysDosesKnowWhatIsTaken() {
        val d = LocalDate.of(2026, 12, 1)
        val doses = Care.todaysDoses(meds, d, setOf(Care.takenKey(d, "bp", LocalTime.of(8, 0))))
        assertEquals(listOf(true, false), doses.map { it.third })
    }
}
