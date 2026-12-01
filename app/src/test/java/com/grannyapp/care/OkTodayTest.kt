package com.grannyapp.care

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class OkTodayTest {
    private val day = LocalDate.of(2026, 12, 1)
    private fun at(h: Int, m: Int = 0) = day.atTime(h, m)

    @Test fun messages() {
        assertEquals("Good morning! I'm OK today. 💚 (Sent from my Granny app at 9:12am)", OkPlan.message(LocalTime.of(9, 12)))
        assertTrue(OkPlan.familyAlert(LocalTime.of(12, 0)).contains("12:00pm"))
    }

    @Test fun whatIsDue() {
        val remind = 10 * 60 + 30
        assertNull(OkPlan.due(at(9), "", remind, -1, emptyList()))
        assertEquals("remind", OkPlan.due(at(10, 31), "", remind, -1, emptyList()))
        assertNull(OkPlan.due(at(10, 31), "", remind, -1, listOf("$day|remind")))
        assertNull(OkPlan.due(at(10, 31), "$day|09:00", remind, -1, emptyList()))
        // Yesterday's tap doesn't count.
        assertEquals("remind", OkPlan.due(at(11), "${day.minusDays(1)}|09:00", remind, -1, emptyList()))
        assertEquals("alert", OkPlan.due(at(12, 5), "", remind, 12 * 60, listOf("$day|remind")))
        assertNull(OkPlan.due(at(21), "", remind, -1, emptyList()))
    }

    @Test fun nextCheck() {
        assertEquals(at(10, 30), OkPlan.nextCheck(at(8), 630, -1))
        assertEquals(at(12, 0), OkPlan.nextCheck(at(11), 630, 720))
        assertEquals(LocalDateTime.of(day.plusDays(1), LocalTime.of(10, 30)), OkPlan.nextCheck(at(13), 630, 720))
    }
}
