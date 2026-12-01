package com.grannyapp.family

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class FeedTest {
    @Test fun parsesNames() {
        val p = FeedItem.parse("2026-12-01 Alastair - At the beach.jpg")!!
        assertEquals(FeedItem.Kind.PHOTO, p.kind)
        assertEquals(LocalDate.of(2026, 12, 1), p.date)
        assertEquals("Alastair", p.from)
        assertEquals("At the beach", p.caption)

        val v = FeedItem.parse("Sophie.m4a")!!
        assertEquals(FeedItem.Kind.VOICE, v.kind)
        assertEquals("Sophie", v.from)
        assertNull(v.date)

        assertEquals(FeedItem.Kind.MESSAGE, FeedItem.parse("2026-11-30_Tom - hello.txt")!!.kind)
        assertNull(FeedItem.parse("README.md"))
    }

    @Test fun newestFirst() {
        val items = listOf("a.jpg", "2026-01-01 B.jpg", "2026-06-01 C.jpg").mapNotNull { FeedItem.parse(it) }
        assertEquals(listOf("C", "B", "a"), FeedItem.sort(items).map { it.from })
    }
}
