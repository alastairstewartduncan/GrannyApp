package com.grannyapp.garden

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.Month

class NewGardenTest {
    private val apr = LocalDate.of(2026, 4, 10)

    @Test fun lawnCheckRoundTrips() {
        val c = LawnCheck(apr, Moss.SOME, Bare.FEW, Colour.PATCHY, "/x/lawn.jpg")
        assertEquals(c, LawnCheck.parse(c.line()))
        assertNull(LawnCheck.parse("rubbish"))
        val t = LawnTreatment(apr, LawnJob.SCARIFY)
        assertEquals(t, LawnTreatment.parse(t.line()))
    }

    @Test fun lawnTrend() {
        val a = LawnCheck(LocalDate.of(2026, 3, 1), Moss.LOTS, Bare.FEW, Colour.PATCHY)
        val b = LawnCheck(apr, Moss.SOME, Bare.FEW, Colour.PATCHY)
        assertEquals("Better than last time: less moss.", LawnLog.trend(listOf(a, b)))
        assertEquals("About the same as last time.", LawnLog.trend(listOf(b, b)))
        assertNull(LawnLog.trend(listOf(a)))
    }

    @Test fun lawnAdviceInSpring() {
        val checks = listOf(LawnCheck(apr, Moss.LOTS, Bare.FEW, Colour.GREEN))
        val advice = LawnLog.advice(checks, emptyList(), apr)
        assertTrue(advice.any { it.contains("spring feed") })
        assertTrue(advice.any { it.contains("Moss: treat it now") })
        assertTrue(advice.any { it.contains("sow the bare patches") })
        assertFalse(advice.any { it.contains("lawn photo") })
        // Fed three weeks ago: no feed due.
        val fed = listOf(LawnTreatment(apr.minusWeeks(3), LawnJob.FEED))
        assertFalse(LawnLog.advice(checks, fed, apr).any { it.contains("feed") && it.startsWith("🌾") })
    }

    @Test fun lawnAdviceInAutumnAndWinter() {
        val sep = LocalDate.of(2026, 9, 5)
        val a = LawnLog.advice(emptyList(), listOf(LawnTreatment(LocalDate.of(2026, 9, 1), LawnJob.SCARIFY)), sep)
        assertTrue(a.first().contains("lawn photo"))
        assertFalse(a.any { it.contains("scarify") })
        assertTrue(a.any { it.contains("Spike") })
        assertTrue(LawnLog.advice(emptyList(), emptyList(), LocalDate.of(2026, 12, 1)).any { it.contains("frosty") })
    }

    @Test fun lawnAgo() {
        assertEquals("today", LawnLog.ago(apr, apr))
        assertEquals("3 days ago", LawnLog.ago(apr.minusDays(3), apr))
        assertEquals("6 weeks ago", LawnLog.ago(apr.minusWeeks(6), apr))
        assertEquals("4 months ago", LawnLog.ago(LocalDate.of(2025, 12, 20), apr))
    }

    @Test fun whoCameToTea() {
        val log = Visitors.parse(
            listOf("2025-06-01|robin") +
                List(5) { "2026-01-0${it + 1}|robin" } +
                List(3) { "2026-05-0${it + 1}|hedgehog" } + "2026-05-09|goldfinch" + "bad line"
        )
        val s = Visitors.summary(log, 2026)
        assertEquals(9, s.total)
        assertEquals("robin", s.ranking.first().first.id)
        assertEquals(Month.JANUARY, s.busiestMonth)
        assertEquals(listOf("Goldfinch", "Hedgehog"), s.newThisYear.map { it.name })
        assertEquals(LocalDate.of(2026, 5, 1), s.firstSeen["hedgehog"])
        val words = Visitors.speech(s)
        assertTrue(words, words.contains("most regular guest was the robin, 5 times"))
        assertTrue(words.contains("the hedgehog 3 times"))
        assertTrue(words.contains("busiest month was January"))
        assertEquals(mapOf("robin" to 1), Visitors.countOn(log, LocalDate.of(2026, 1, 2)))
        assertTrue(Visitors.speech(Visitors.summary(log, 2030)).startsWith("No visitors"))
    }

    @Test fun swapBoard() {
        val items = listOf(
            SwapItem("1", true, "Spider plant babies", "3 of them", apr),
            SwapItem("2", false, "Sweet pea seeds", "", apr),
        )
        assertEquals(items, Swap.fromJson(Swap.toJson(items)))
        val text = Swap.shareText(items)
        assertTrue(text.contains("I have spare, free to a good home:\n• Spider plant babies (3 of them)"))
        assertTrue(text.contains("I'm looking for:\n• Sweet pea seeds\n"))
        val done = Swap.parseDone(listOf(Swap.doneLine(Swap.Done(apr, "Jean", "Gave dahlias|got seeds")), "x"))
        assertEquals("Gave dahlias got seeds", done.single().what)
        assertEquals(12, Swap.IDEAS.size)
    }
}
