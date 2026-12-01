package com.grannyapp.walks

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NewWalksTest {
    private val d = LocalDate.of(2026, 4, 20)

    @Test fun challengesForTheSeason() {
        val ids = Challenges.open(d).map { it.id }
        assertTrue("bluebells" in ids)
        assertTrue("blackberries" !in ids)
        assertTrue(Challenges.open(LocalDate.of(2026, 9, 1)).any { it.id == "blackberries" })
        (1..12).forEach { m -> assertTrue("month $m", Challenges.open(LocalDate.of(2026, m, 1)).isNotEmpty()) }
        val found = Challenges.found(listOf("2026-04-22|bluebells", "2026-04-18|bluebells", "2025-04-01|lambs", "x"), 2026)
        assertEquals(mapOf("bluebells" to LocalDate.of(2026, 4, 18)), found)
    }

    @Test fun stepsThroughADay() {
        var s = StepMath.update(null, 10_000, d)
        assertEquals(0, s.today)
        s = StepMath.update(s, 11_500, d)
        assertEquals(1_500, s.today)
        // Phone restarted: counter starts again from 0.
        s = StepMath.update(s, 300, d)
        assertEquals(1_800, s.today)
        // Next morning: steps since last night's reading count for today.
        s = StepMath.update(s, 900, d.plusDays(1))
        assertEquals(600, s.today)
        // After a gap of days, start fresh.
        s = StepMath.update(s, 5_000, d.plusDays(5))
        assertEquals(0, s.today)
        assertEquals(s, StepMath.parse(s.line()))
    }

    @Test fun stepHistoryAndGoal() {
        var h = emptyList<String>()
        for (i in 0..20) h = StepMath.history(h, d.minusDays(20L - i), 1000L * (i % 4))
        assertEquals(14, h.size)
        h = StepMath.history(h, d, 4000)
        assertEquals("2026-04-20|4000", h.last())
        assertEquals(3, StepMath.daysMetGoal(h, 3000, d))
        assertEquals("Goal reached. Well done!", StepMath.cheer(2600, 2500))
        assertEquals("Halfway there.", StepMath.cheer(1300, 2500))
    }
}
