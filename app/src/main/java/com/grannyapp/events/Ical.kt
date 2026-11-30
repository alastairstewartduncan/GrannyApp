package com.grannyapp.events

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class CalEvent(
    val title: String,
    val location: String?,
    val description: String?,
    val start: ZonedDateTime,
    val end: ZonedDateTime?,
    val allDay: Boolean,
)

internal data class IcsProp(val name: String, val params: Map<String, String>, val value: String)

internal class VEvent(val props: List<IcsProp>) {
    fun first(name: String) = props.firstOrNull { it.name == name }
    fun all(name: String) = props.filter { it.name == name }
}

/**
 * A small iCalendar (.ics) reader: enough for a Google, Outlook or Apple
 * calendar of club meetings, including weekly and "2nd Tuesday" repeats.
 */
object Ical {
    private val BASIC_DATE = DateTimeFormatter.BASIC_ISO_DATE
    private val BASIC_DATE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    internal fun unfold(text: String): List<String> {
        val out = ArrayList<String>()
        for (raw in text.replace("\r\n", "\n").replace('\r', '\n').split('\n')) {
            if ((raw.startsWith(" ") || raw.startsWith("\t")) && out.isNotEmpty()) {
                out[out.size - 1] = out.last() + raw.substring(1)
            } else if (raw.isNotEmpty()) {
                out.add(raw)
            }
        }
        return out
    }

    internal fun parseLine(line: String): IcsProp? {
        var inQuotes = false
        var colon = -1
        for (i in line.indices) {
            val c = line[i]
            if (c == '"') inQuotes = !inQuotes
            else if (c == ':' && !inQuotes) { colon = i; break }
        }
        if (colon < 0) return null
        val parts = line.substring(0, colon).split(';')
        val params = parts.drop(1).mapNotNull { p ->
            val eq = p.indexOf('=')
            if (eq < 0) null else p.substring(0, eq).uppercase() to p.substring(eq + 1).trim('"')
        }.toMap()
        return IcsProp(parts[0].uppercase(), params, line.substring(colon + 1))
    }

    internal fun events(text: String): List<VEvent> {
        val out = ArrayList<VEvent>()
        var current: MutableList<IcsProp>? = null
        var nested = 0
        for (line in unfold(text)) {
            val p = parseLine(line) ?: continue
            when {
                p.name == "BEGIN" && p.value.equals("VEVENT", true) -> { current = ArrayList(); nested = 0 }
                p.name == "END" && p.value.equals("VEVENT", true) -> { current?.let { out += VEvent(it) }; current = null }
                current == null -> Unit
                p.name == "BEGIN" -> nested++ // e.g. VALARM inside an event
                p.name == "END" -> nested--
                nested == 0 -> current.add(p)
            }
        }
        return out
    }

    internal fun unescape(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (val n = s[i + 1]) {
                    'n', 'N' -> sb.append('\n')
                    else -> sb.append(n)
                }
                i += 2
            } else {
                sb.append(c); i++
            }
        }
        return sb.toString().trim()
    }

    internal data class Dt(val time: ZonedDateTime, val allDay: Boolean)

    internal fun parseDate(p: IcsProp, zone: ZoneId): Dt? {
        val v = p.value.trim()
        return try {
            if (p.params["VALUE"].equals("DATE", true) || v.length == 8) {
                Dt(LocalDate.parse(v, BASIC_DATE).atStartOfDay(zone), true)
            } else {
                val ldt = LocalDateTime.parse(v.removeSuffix("Z").take(15), BASIC_DATE_TIME)
                val src: ZoneId = when {
                    v.endsWith("Z") -> ZoneOffset.UTC
                    p.params["TZID"] != null -> runCatching { ZoneId.of(p.params["TZID"]) }.getOrDefault(zone)
                    else -> zone
                }
                Dt(ldt.atZone(src), false)
            }
        } catch (e: Exception) {
            null
        }
    }

    /** Every event happening from [from] for [days] days, earliest first, in the phone's time zone. */
    fun upcoming(text: String, from: LocalDate, days: Int, zone: ZoneId = ZoneId.systemDefault()): List<CalEvent> {
        val to = from.plusDays(days.toLong() - 1)
        val all = events(text)
        val (overrides, masters) = all.partition { it.first("RECURRENCE-ID") != null }
        val overridden = overrides.mapNotNull { ev ->
            val uid = ev.first("UID")?.value ?: return@mapNotNull null
            val rid = parseDate(ev.first("RECURRENCE-ID")!!, zone) ?: return@mapNotNull null
            uid to rid.time.toLocalDate()
        }.toSet()

        val out = ArrayList<CalEvent>()
        for (ev in masters) {
            if (ev.first("STATUS")?.value.equals("CANCELLED", true)) continue
            val start = ev.first("DTSTART")?.let { parseDate(it, zone) } ?: continue
            val duration = duration(ev, start, zone)
            val uid = ev.first("UID")?.value ?: ""
            val exdates = ev.all("EXDATE").flatMap { p ->
                p.value.split(',').mapNotNull { parseDate(p.copy(value = it), zone)?.time?.toLocalDate() }
            }.toSet()
            val rule = ev.first("RRULE")?.value
            val dates = if (rule == null) listOf(start.time.toLocalDate())
            else Recurrence.dates(rule, start.time.toLocalDate(), to.plusDays(1))
            for (d in dates) {
                if (d in exdates || (uid to d) in overridden) continue
                val occ = ZonedDateTime.of(d, start.time.toLocalTime(), start.time.zone)
                out += build(ev, occ, duration, start.allDay, zone)
            }
        }
        for (ev in overrides) {
            if (ev.first("STATUS")?.value.equals("CANCELLED", true)) continue
            val start = ev.first("DTSTART")?.let { parseDate(it, zone) } ?: continue
            out += build(ev, start.time, duration(ev, start, zone), start.allDay, zone)
        }
        return out
            .filter { val d = it.start.toLocalDate(); !d.isBefore(from) && !d.isAfter(to) }
            .sortedWith(compareBy<CalEvent>({ it.start.toLocalDate() }, { !it.allDay }, { it.start }))
    }

    private fun duration(ev: VEvent, start: Dt, zone: ZoneId): Duration? {
        val end = ev.first("DTEND")?.let { parseDate(it, zone) }?.time
        if (end != null) return Duration.between(start.time, end)
        return ev.first("DURATION")?.let { runCatching { Duration.parse(it.value.trim()) }.getOrNull() }
    }

    private fun build(ev: VEvent, start: ZonedDateTime, duration: Duration?, allDay: Boolean, zone: ZoneId): CalEvent {
        val local = if (allDay) start.toLocalDate().atStartOfDay(zone) else start.withZoneSameInstant(zone)
        return CalEvent(
            title = ev.first("SUMMARY")?.value?.let(::unescape)?.ifBlank { null } ?: "Event",
            location = ev.first("LOCATION")?.value?.let(::unescape)?.ifBlank { null },
            description = ev.first("DESCRIPTION")?.value?.let(::unescape)?.ifBlank { null },
            start = local,
            end = duration?.let { local.plus(it) },
            allDay = allDay,
        )
    }
}

/** Expands an RRULE into dates. Covers DAILY, WEEKLY, MONTHLY and YEARLY with the usual options. */
object Recurrence {
    private val DAYS = mapOf(
        "MO" to DayOfWeek.MONDAY, "TU" to DayOfWeek.TUESDAY, "WE" to DayOfWeek.WEDNESDAY,
        "TH" to DayOfWeek.THURSDAY, "FR" to DayOfWeek.FRIDAY, "SA" to DayOfWeek.SATURDAY, "SU" to DayOfWeek.SUNDAY,
    )

    fun dates(rule: String, start: LocalDate, limit: LocalDate): List<LocalDate> {
        val parts = rule.split(';').mapNotNull {
            val i = it.indexOf('=')
            if (i < 0) null else it.substring(0, i).trim().uppercase() to it.substring(i + 1).trim()
        }.toMap()
        val freq = parts["FREQ"]?.uppercase() ?: return listOf(start)
        val interval = parts["INTERVAL"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val count = parts["COUNT"]?.toIntOrNull()
        val until = parts["UNTIL"]?.take(8)?.let { runCatching { LocalDate.parse(it, DateTimeFormatter.BASIC_ISO_DATE) }.getOrNull() }
        val setPos = parts["BYSETPOS"]?.toIntOrNull()
        val byDay: List<Pair<Int?, DayOfWeek>> = parts["BYDAY"]?.split(',')?.mapNotNull { tok ->
            val t = tok.trim().uppercase()
            if (t.length < 2) return@mapNotNull null
            val dow = DAYS[t.takeLast(2)] ?: return@mapNotNull null
            val n = t.dropLast(2).removePrefix("+").takeIf { it.isNotEmpty() }?.toIntOrNull()
            (n ?: setPos) to dow
        } ?: emptyList()
        val byMonthDay = parts["BYMONTHDAY"]?.split(',')?.mapNotNull { it.trim().toIntOrNull() } ?: emptyList()

        val end = if (until != null && until.isBefore(limit)) until else limit
        val startWeek = start.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        fun matches(d: LocalDate): Boolean = when (freq) {
            "DAILY" -> ChronoUnit.DAYS.between(start, d) % interval == 0L &&
                (byDay.isEmpty() || byDay.any { it.second == d.dayOfWeek })
            "WEEKLY" -> ChronoUnit.WEEKS.between(startWeek, d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))) % interval == 0L &&
                (if (byDay.isEmpty()) d.dayOfWeek == start.dayOfWeek else byDay.any { it.second == d.dayOfWeek })
            "MONTHLY" -> {
                val months = (d.year - start.year) * 12 + (d.monthValue - start.monthValue)
                months % interval == 0 && when {
                    byDay.isNotEmpty() -> byDay.any { (nth, dow) -> d.dayOfWeek == dow && (nth == null || nthOfMonth(d, nth)) }
                    byMonthDay.isNotEmpty() -> byMonthDay.any { md -> if (md > 0) d.dayOfMonth == md else d.dayOfMonth == d.lengthOfMonth() + md + 1 }
                    else -> d.dayOfMonth == start.dayOfMonth
                }
            }
            "YEARLY" -> (d.year - start.year) % interval == 0 && d.month == start.month && d.dayOfMonth == start.dayOfMonth
            else -> d == start
        }

        val out = ArrayList<LocalDate>()
        // Without COUNT we don't need to walk through years of old repeats.
        var d = if (count == null && start.isBefore(limit.minusDays(400))) limit.minusDays(400) else start
        var n = 0
        while (!d.isAfter(end)) {
            if (matches(d)) {
                n++
                if (count != null && n > count) break
                out += d
            }
            d = d.plusDays(1)
        }
        return out
    }

    private fun nthOfMonth(d: LocalDate, nth: Int): Boolean =
        if (nth > 0) (d.dayOfMonth - 1) / 7 + 1 == nth
        else (d.lengthOfMonth() - d.dayOfMonth) / 7 + 1 == -nth
}
