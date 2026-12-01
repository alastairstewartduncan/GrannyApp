package com.grannyapp.help

import com.grannyapp.ReadAloud
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HelpTest {
    @Test fun helpTextHasMapLink() {
        val t = HelpMessage.text(53.83, -2.6, 20f, 1)
        assertTrue(t.contains("https://maps.google.com/?q=53.83000,-2.60000"))
        assertTrue(HelpMessage.text(null, null, null, null).contains("couldn't find"))
        assertTrue(HelpMessage.text(53.83, -2.6, 500f, 40).contains("40 minutes ago"))
    }

    @Test fun readAloudScript() {
        val s = ReadAloud.script(
            ReadAloud.Day(
                LocalDate.of(2026, 12, 1), 9, "It's 6 degrees and cloudy",
                listOf("Card making at 10am. Leave by 9:30am"), listOf("blood pressure tablet at 8pm"),
                "Put the Recycling out tonight.", listOf("Market on Berry Lane"), listOf("Alastair says: see you Sunday"),
            )
        )
        assertTrue(s, s.startsWith("Good morning. It's Tuesday 1 December. It's 6 degrees and cloudy. Today you have one thing on."))
        assertTrue(s.contains("Still to take today: blood pressure tablet at 8pm."))
        assertTrue(s.contains("There's a message from family. Alastair says: see you Sunday."))
    }
}
