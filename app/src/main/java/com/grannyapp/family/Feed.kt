package com.grannyapp.family

import java.time.LocalDate

/**
 * Something family put in the "family-feed" folder of the app's GitHub repo.
 * File names say who it's from: "2026-12-01 Alastair - At the beach.jpg".
 * The date and caption are optional: "Alastair.m4a" works too.
 */
data class FeedItem(
    val fileName: String,
    val kind: Kind,
    val date: LocalDate?,
    val from: String,
    val caption: String,
) {
    enum class Kind { PHOTO, VOICE, MESSAGE }

    companion object {
        private val PHOTO = setOf("jpg", "jpeg", "png", "webp", "heic")
        private val VOICE = setOf("m4a", "mp3", "ogg", "opus", "aac", "wav", "amr", "3gp")
        private val DATE = Regex("""^(\d{4}-\d{2}-\d{2})[ _-]+""")

        fun parse(fileName: String): FeedItem? {
            val dot = fileName.lastIndexOf('.')
            if (dot <= 0) return null
            val ext = fileName.substring(dot + 1).lowercase()
            val kind = when (ext) {
                in PHOTO -> Kind.PHOTO
                in VOICE -> Kind.VOICE
                "txt" -> Kind.MESSAGE
                else -> return null
            }
            var base = fileName.substring(0, dot).replace('_', ' ').trim()
            val date = DATE.find(base)?.let { m ->
                runCatching { LocalDate.parse(m.groupValues[1]) }.getOrNull()?.also { base = base.substring(m.range.last + 1).trim() }
            }
            val sep = base.indexOf(" - ")
            val from = (if (sep >= 0) base.substring(0, sep) else base).trim()
            val caption = if (sep >= 0) base.substring(sep + 3).trim() else ""
            return FeedItem(fileName, kind, date, from.ifBlank { "Family" }, caption)
        }

        /** Newest first; items without a date go last, by name. */
        fun sort(items: List<FeedItem>): List<FeedItem> =
            items.sortedWith(compareByDescending<FeedItem> { it.date ?: LocalDate.MIN }.thenBy { it.fileName })
    }
}
