package com.grannyapp.garden

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Garden club swap board: what she has spare to give (cuttings, seeds,
 * seedlings, divisions) and what she'd like, shared with garden friends by
 * text or WhatsApp, plus a log of swaps done. Pure, so it can be tested.
 */
data class SwapItem(val id: String, val giving: Boolean, val what: String, val note: String = "", val added: LocalDate)

object Swap {
    fun fromJson(json: String): List<SwapItem> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            runCatching {
                SwapItem(o.getString("id"), o.optBoolean("giving", true), o.getString("what"), o.optString("note"), LocalDate.parse(o.getString("added")))
            }.getOrNull()
        }
    }.getOrDefault(emptyList())

    fun toJson(items: List<SwapItem>): String {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().put("id", it.id).put("giving", it.giving).put("what", it.what).put("note", it.note).put("added", it.added.toString()))
        }
        return arr.toString()
    }

    /** The message she sends to garden friends. */
    fun shareText(items: List<SwapItem>): String = buildString {
        val give = items.filter { it.giving }
        val want = items.filter { !it.giving }
        append("🌱 Garden swap\n")
        if (give.isNotEmpty()) {
            append("\nI have spare, free to a good home:\n")
            give.forEach { append("• ${it.what}${if (it.note.isNotBlank()) " (${it.note})" else ""}\n") }
        }
        if (want.isNotEmpty()) {
            append("\nI'm looking for:\n")
            want.forEach { append("• ${it.what}${if (it.note.isNotBlank()) " (${it.note})" else ""}\n") }
        }
        if (give.isEmpty() && want.isEmpty()) append("\nNothing on my list just now.\n")
        append("\nLet me know if you'd like anything, or have something to swap!")
    }

    data class Done(val date: LocalDate, val who: String, val what: String)

    fun doneLine(d: Done) = "${d.date}|${d.who.replace('|', ' ')}|${d.what.replace('|', ' ')}"

    fun parseDone(lines: List<String>): List<Done> = lines.mapNotNull { l ->
        val p = l.split('|')
        if (p.size < 3) null else runCatching { Done(LocalDate.parse(p[0]), p[1], p[2]) }.getOrNull()
    }.sortedByDescending { it.date }

    /** What's good to share at this time of year in a north-west garden. */
    val IDEAS: Map<Int, String> = mapOf(
        1 to "Seed swap season: share spare seed packets before spring sowing starts.",
        2 to "Share spare seeds and seed potatoes. Snowdrops can be split and shared \"in the green\" after flowering.",
        3 to "Split snowdrops after flowering. Spare seedlings will be along soon.",
        4 to "Spare seedlings: tomatoes, sweet peas, cosmos. Split hostas and other clumps as they wake up.",
        5 to "Spare bedding plants and vegetable plants, ready to go out once frosts are over.",
        6 to "Softwood cuttings root easily now: fuchsias and geraniums (pelargoniums).",
        7 to "Take cuttings of lavender, rosemary and penstemons. Strawberry runners can be potted up.",
        8 to "Collect seed from sweet peas, calendula and love-in-a-mist on a dry day.",
        9 to "Collect foxglove, aquilegia and poppy seed. Split perennials to share.",
        10 to "Spare bulbs, and clumps of perennials split up for friends.",
        11 to "Hardwood cuttings: roses, dogwood and blackcurrants root in a pot of gritty compost over winter.",
        12 to "Clean and label the seeds you saved, ready for a new year swap.",
    )
}
