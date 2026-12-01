package com.grannyapp.puzzles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TeasersTest {
    @Test fun sameAllDayAndRotates() {
        val d = LocalDate.of(2026, 12, 1)
        assertEquals(Teasers.forDate(d), Teasers.forDate(d))
        val kinds = (0..2).map { Teasers.forDate(d.plusDays(it.toLong())).kind }.toSet()
        assertEquals(3, kinds.size)
        // A full year with no crash, and plenty of variety.
        val year = (0..364).map { Teasers.forDate(d.plusDays(it.toLong())) }
        assertTrue(year.toSet().size > 40)
    }

    @Test fun scrambleNeverGivesTheAnswer() {
        ANAGRAMS.forEach {
            val s = Teasers.scramble(it.word)
            assertNotEquals(it.word, s)
            assertEquals(it.word.toList().sorted(), s.toList().sorted())
            assertEquals(s, Teasers.scramble(it.word))
        }
    }

    @Test fun answersAndStreaks() {
        assertTrue(Teasers.matches(" robin ", "ROBIN"))
        assertTrue(Teasers.matches("wheel barrow", "WHEELBARROW"))
        assertEquals("R O _ _ _", Teasers.pattern("ROBIN", 2))
        val t = LocalDate.of(2026, 12, 1)
        assertEquals(3, Teasers.streak(setOf("2026-12-01", "2026-11-30", "2026-11-29", "2026-11-27"), t))
        assertEquals(2, Teasers.streak(setOf("2026-11-30", "2026-11-29"), t))
        assertEquals(0, Teasers.streak(emptySet(), t))
        QUIZ.forEach { assertTrue(it.question, it.answer in it.options.indices) }
        assertTrue(Teasers.speech(QUIZ[0]).endsWith("or A pup?"))
    }
}
