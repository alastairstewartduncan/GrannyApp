package com.grannyapp.town

import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.xml.parsers.DocumentBuilderFactory

data class NewsItem(val title: String, val source: String, val link: String, val published: ZonedDateTime?)

object News {
    const val URL = "https://news.google.com/rss/search?q=Longridge+Lancashire&hl=en-GB&gl=GB&ceid=GB:en"

    /** Reads a news RSS feed. Google adds " - Source" to the end of titles; that is split off. */
    fun parse(xml: String): List<NewsItem> {
        val f = DocumentBuilderFactory.newInstance()
        runCatching { f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        val doc = f.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        val items = doc.getElementsByTagName("item")
        return (0 until items.length).mapNotNull { i ->
            val e = items.item(i) as? Element ?: return@mapNotNull null
            fun text(tag: String) = e.getElementsByTagName(tag).item(0)?.textContent?.trim().orEmpty()
            var title = text("title")
            var source = text("source")
            if (source.isNotBlank() && title.endsWith(" - $source")) title = title.removeSuffix(" - $source")
            if (title.isBlank()) return@mapNotNull null
            val date = runCatching { ZonedDateTime.parse(text("pubDate"), DateTimeFormatter.RFC_1123_DATE_TIME) }.getOrNull()
            NewsItem(title, source, text("link"), date)
        }.sortedByDescending { it.published }
    }
}

/** A regular town happening, e.g. a market, that family type in as "Thursday: Market on Berry Lane". */
data class TownDay(val day: DayOfWeek, val what: String)

object TownDays {
    fun parse(text: String): List<TownDay> = text.lines().mapNotNull { line ->
        val i = line.indexOf(':')
        if (i <= 0) return@mapNotNull null
        val name = line.substring(0, i).trim().lowercase()
        val what = line.substring(i + 1).trim()
        val day = DayOfWeek.values().firstOrNull { d ->
            val full = d.name.lowercase()
            name == full || name == full + "s" || (name.length >= 3 && full.startsWith(name))
        } ?: return@mapNotNull null
        if (what.isBlank()) null else TownDay(day, what)
    }

    fun on(days: List<TownDay>, day: DayOfWeek) = days.filter { it.day == day }
}
