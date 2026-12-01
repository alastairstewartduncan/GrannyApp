package com.grannyapp.care

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** A tablet she takes every day at one or more times. */
data class Medicine(val id: String, val name: String, val times: List<LocalTime>, val note: String = "")

/** A one-off appointment family or Granny adds (doctor, dentist, hairdresser...). */
data class Appointment(val id: String, val title: String, val at: LocalDateTime, val place: String = "")

/** Something the alarm needs to say at a given time. */
data class CareAlarm(val at: LocalDateTime, val kind: Kind, val refId: String, val title: String, val spoken: String) {
    enum class Kind { MEDICINE, APPOINTMENT }

    /** A stable key, used to tell the alarm screen what to show. */
    val key: String get() = "${kind.name}|$refId|$at"
}

object Care {
    fun medicinesToJson(list: List<Medicine>): String = JSONArray().apply {
        list.forEach { m ->
            put(
                JSONObject().put("id", m.id).put("name", m.name).put("note", m.note)
                    .put("times", JSONArray().apply { m.times.forEach { put(it.toString()) } })
            )
        }
    }.toString()

    fun medicinesFromJson(raw: String?): List<Medicine> = try {
        val a = JSONArray(raw ?: "[]")
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val t = o.optJSONArray("times") ?: JSONArray()
            Medicine(
                o.optString("id"), o.optString("name"),
                (0 until t.length()).mapNotNull { runCatching { LocalTime.parse(t.getString(it)) }.getOrNull() }.sorted(),
                o.optString("note"),
            )
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun appointmentsToJson(list: List<Appointment>): String = JSONArray().apply {
        list.forEach { a -> put(JSONObject().put("id", a.id).put("title", a.title).put("at", a.at.toString()).put("place", a.place)) }
    }.toString()

    fun appointmentsFromJson(raw: String?): List<Appointment> = try {
        val a = JSONArray(raw ?: "[]")
        (0 until a.length()).mapNotNull { i ->
            val o = a.getJSONObject(i)
            val at = runCatching { LocalDateTime.parse(o.optString("at")) }.getOrNull() ?: return@mapNotNull null
            Appointment(o.optString("id"), o.optString("title"), at, o.optString("place"))
        }.sortedBy { it.at }
    } catch (e: Exception) {
        emptyList()
    }

    fun clock(t: LocalTime): String {
        val h = if (t.hour % 12 == 0) 12 else t.hour % 12
        val ampm = if (t.hour < 12) "am" else "pm"
        return if (t.minute == 0) "$h$ampm" else "$h:${"%02d".format(t.minute)}$ampm"
    }

    /** Key for the "taken" log: "2026-12-01|medId|08:00". */
    fun takenKey(date: LocalDate, medId: String, time: LocalTime) = "$date|$medId|$time"

    /**
     * Every alarm due after [now] in the next [days] days, soonest first.
     * Appointments ring when it's time to get ready: [travelMinutes] + 15 minutes before.
     */
    fun upcoming(
        meds: List<Medicine>,
        appts: List<Appointment>,
        now: LocalDateTime,
        travelMinutes: Int,
        days: Long = 2,
    ): List<CareAlarm> {
        val out = mutableListOf<CareAlarm>()
        val end = now.plusDays(days)
        for (d in 0..days) {
            val date = now.toLocalDate().plusDays(d)
            for (m in meds) for (t in m.times) {
                val at = date.atTime(t)
                if (at.isAfter(now) && !at.isAfter(end)) {
                    out += CareAlarm(
                        at, CareAlarm.Kind.MEDICINE, m.id, "💊 ${m.name}",
                        "It's ${clock(t)}. Time to take your ${m.name}." + (if (m.note.isNotBlank()) " ${m.note}." else ""),
                    )
                }
            }
        }
        for (a in appts) {
            val ring = a.at.minusMinutes(travelMinutes + 15L)
            if (ring.isAfter(now) && !ring.isAfter(end)) {
                val where = if (a.place.isNotBlank()) " at ${a.place}" else ""
                out += CareAlarm(
                    ring, CareAlarm.Kind.APPOINTMENT, a.id, "📅 ${a.title}",
                    "Time to get ready. ${a.title}$where is at ${clock(a.at.toLocalTime())}. " +
                        "Leave by ${clock(a.at.toLocalTime().minusMinutes(travelMinutes.toLong()))}.",
                )
            }
        }
        return out.sortedBy { it.at }
    }

    /** Today's doses with whether each is ticked off. */
    fun todaysDoses(meds: List<Medicine>, date: LocalDate, taken: Set<String>): List<Triple<Medicine, LocalTime, Boolean>> =
        meds.flatMap { m -> m.times.map { t -> Triple(m, t, takenKey(date, m.id, t) in taken) } }.sortedBy { it.second }
}
