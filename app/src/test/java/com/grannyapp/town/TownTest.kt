package com.grannyapp.town

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek

class TownTest {
    @Test fun parsesGoogleNewsRss() {
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
<rss version="2.0"><channel><title>Longridge</title>
<item><title>Longridge Christmas lights switched on - Lancashire Post</title><link>https://example.com/a</link>
<pubDate>Sat, 28 Nov 2026 09:00:00 GMT</pubDate><source url="https://www.lep.co.uk">Lancashire Post</source></item>
<item><title>Road closure &amp; diversion on Berry Lane - Longridge News</title><link>https://example.com/b</link>
<pubDate>Mon, 30 Nov 2026 12:00:00 GMT</pubDate><source url="https://x">Longridge News</source></item>
</channel></rss>"""
        val items = News.parse(xml)
        assertEquals(2, items.size)
        assertEquals("Road closure & diversion on Berry Lane", items[0].title)
        assertEquals("Longridge News", items[0].source)
        assertEquals("Longridge Christmas lights switched on", items[1].title)
    }

    @Test fun parsesTownDays() {
        val days = TownDays.parse("Thursday: Market on Berry Lane\nsat: Farmers' market\nnonsense\nFridays: Fish van")
        assertEquals(listOf(DayOfWeek.THURSDAY, DayOfWeek.SATURDAY, DayOfWeek.FRIDAY), days.map { it.day })
        assertEquals("Market on Berry Lane", days[0].what)
        assertEquals(1, TownDays.on(days, DayOfWeek.FRIDAY).size)
    }
}
