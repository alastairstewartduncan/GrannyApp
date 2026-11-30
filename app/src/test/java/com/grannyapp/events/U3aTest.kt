package com.grannyapp.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class U3aTest {
    private val london = ZoneId.of("Europe/London")

    @Test
    fun builtInGroupsLandOnTheRightDays() {
        val evs = U3a.events(setOf("cardmaking", "walking"), LocalDate.of(2026, 12, 1), 31, london)
        val card = evs.filter { it.title.contains("Card") }.map { it.start.toLocalDate() }
        val walk = evs.filter { it.title.contains("Walking") }.map { it.start.toLocalDate() }
        assertEquals(listOf(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 28)), card)
        assertEquals(listOf(LocalDate.of(2026, 12, 2)), walk)
        assertEquals(10, evs.first { it.title.contains("Card") }.start.hour)
        assertTrue(evs.first { it.title.contains("Walking") }.allDay)
    }

    @Test
    fun leaveByAndBusPass() {
        val e = U3a.events(setOf("cardmaking"), LocalDate.of(2026, 12, 14), 1, london).single()
        val leave = LeaveBy.time(e, 45)!!
        assertEquals(LocalDateTime.of(2026, 12, 14, 9, 15), leave)
        assertTrue(LeaveBy.busPassWarning(leave)!!.contains("9:30"))
        assertNull(LeaveBy.busPassWarning(LocalDateTime.of(2026, 12, 14, 9, 30)))
        assertNull(LeaveBy.busPassWarning(LocalDateTime.of(2026, 12, 12, 8, 0))) // Saturday
    }
}
