package com.grannyapp.bins

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class BinsTest {
    private val known = LocalDate.of(2026, 11, 26) // a Thursday
    private val fortnightly = Bin("r", "Rubbish bin", "🗑", known, 2)
    private val weekly = Bin("g", "Recycling", "♻️", known, 1)

    @Test fun nextCollection() {
        assertEquals(known, Bins.next(fortnightly, LocalDate.of(2026, 11, 20)))
        assertEquals(known, Bins.next(fortnightly, known))
        assertEquals(LocalDate.of(2026, 12, 10), Bins.next(fortnightly, LocalDate.of(2026, 11, 27)))
        assertEquals(LocalDate.of(2026, 12, 3), Bins.next(weekly, LocalDate.of(2026, 11, 27)))
        assertNull(Bins.next(Bin("x", "x", "x", null, 2), known))
    }

    @Test fun whichBinsTonight() {
        val bins = listOf(fortnightly, weekly)
        assertEquals(listOf("Recycling"), Bins.on(bins, LocalDate.of(2026, 12, 3)).map { it.name })
        assertEquals("Put the Rubbish bin and Recycling out tonight.", Bins.eveningLine(Bins.on(bins, LocalDate.of(2026, 12, 10))))
    }

    @Test fun jsonRoundTrip() {
        val bins = listOf(fortnightly, weekly)
        assertEquals(bins, Bins.fromJson(Bins.toJson(bins)))
        assertEquals(Bins.DEFAULTS, Bins.fromJson(""))
    }
}
