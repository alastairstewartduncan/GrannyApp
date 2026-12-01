package com.grannyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class FamilyContact(val name: String, val phone: String)

/** Everything family sets up for Granny, kept on the phone. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("granny", Context.MODE_PRIVATE)

    /** Key typed in Family settings. Blank means "use the key built into the app". */
    var bodsApiKeyOverride: String
        get() = sp.getString("bods_api_key", "") ?: ""
        set(value) = sp.edit().putString("bods_api_key", value.trim()).apply()

    val bodsApiKey: String
        get() = bodsApiKeyOverride.ifBlank { BuildConfig.BODS_API_KEY }

    var calendarUrl: String
        get() = sp.getString("calendar_url", "") ?: ""
        set(value) = sp.edit().putString("calendar_url", value.trim()).apply()

    var homeStopAtco: String?
        get() = sp.getString("home_stop", null)
        set(value) = sp.edit().putString("home_stop", value).apply()

    var lastReminderDate: String?
        get() = sp.getString("last_reminder", null)
        set(value) = sp.edit().putString("last_reminder", value).apply()

    /** Optional GitHub token (read-only) so the phone can fetch updates from a private repo. */
    var updateToken: String
        get() = sp.getString("update_token", "") ?: ""
        set(value) = sp.edit().putString("update_token", value.trim()).apply()

    /** A short note for family about the last overnight check, shown in Family settings. */
    var lastUpdateNote: String
        get() = sp.getString("update_note", "") ?: ""
        set(value) = sp.edit().putString("update_note", value).apply()

    // ---- Garden ----
    /** Dates (yyyy-mm-dd) she tapped "I mowed today". */
    var mowDates: Set<String>
        get() = sp.getStringSet("mow_dates", emptySet())!!.toSet()
        set(value) = sp.edit().putStringSet("mow_dates", value).apply()

    /** Garden jobs ticked off, as "2026:jan-birds". */
    var gardenJobsDone: Set<String>
        get() = sp.getStringSet("garden_jobs", emptySet())!!.toSet()
        set(value) = sp.edit().putStringSet("garden_jobs", value).apply()

    // ---- Walks ----
    /** Walks done, as "yyyy-mm-dd|walk name|miles". */
    var walkLog: List<String>
        get() = (sp.getString("walk_log", "") ?: "").split('\n').filter { it.isNotBlank() }
        set(value) = sp.edit().putString("walk_log", value.joinToString("\n")).apply()

    /** The walk she's on: "backByEpochMillis|startLat|startLon|walk name", or blank. */
    var activeWalk: String
        get() = sp.getString("active_walk", "") ?: ""
        set(value) = sp.edit().putString("active_walk", value).apply()

    // ---- Diary ----
    /** Built-in u3a groups she belongs to (ids from U3A_GROUPS). */
    var u3aGroups: Set<String>
        get() = sp.getStringSet("u3a_groups", emptySet())!!.toSet()
        set(value) = sp.edit().putStringSet("u3a_groups", value).apply()

    /** Minutes she needs to get to an event, for "leave by" times. */
    var travelMinutes: Int
        get() = sp.getInt("travel_minutes", 30)
        set(value) = sp.edit().putInt("travel_minutes", value).apply()

    // ---- Crafts ----
    /** Row counters as JSON: [{"name": "...", "count": 12}]. */
    var rowCountersJson: String
        get() = sp.getString("row_counters", "[]") ?: "[]"
        set(value) = sp.edit().putString("row_counters", value).apply()

    // ---- Look ----
    /** 1.0 normal, 1.15 larger, 1.3 largest. */
    var textScale: Float
        get() = sp.getFloat("text_scale", 1.0f)
        set(value) = sp.edit().putFloat("text_scale", value).apply()

    var askedForNotifications: Boolean
        get() = sp.getBoolean("asked_notifications", false)
        set(value) = sp.edit().putBoolean("asked_notifications", value).apply()

    // ---- Tablets and appointments ----
    var medicinesJson: String
        get() = sp.getString("medicines", "[]") ?: "[]"
        set(value) = sp.edit().putString("medicines", value).apply()

    var appointmentsJson: String
        get() = sp.getString("appointments", "[]") ?: "[]"
        set(value) = sp.edit().putString("appointments", value).apply()

    /** Doses ticked off, as "2026-12-01|medId|08:00". Old days are trimmed. */
    var medsTaken: Set<String>
        get() = sp.getStringSet("meds_taken", emptySet())!!.toSet()
        set(value) = sp.edit().putStringSet("meds_taken", value).apply()

    // ---- Bins ----
    var binsJson: String
        get() = sp.getString("bins", "") ?: ""
        set(value) = sp.edit().putString("bins", value).apply()

    var lastBinReminderDate: String
        get() = sp.getString("last_bin_reminder", "") ?: ""
        set(value) = sp.edit().putString("last_bin_reminder", value).apply()

    // ---- Garden planting log, as "2026-10-12|Daffodils|note" lines ----
    var plantedLog: List<String>
        get() = (sp.getString("planted_log", "") ?: "").split('\n').filter { it.isNotBlank() }
        set(value) = sp.edit().putString("planted_log", value.joinToString("\n")).apply()

    // ---- Town ----
    /** Regular town days typed by family, one per line: "Thursday: Market". */
    var townDaysText: String
        get() = sp.getString("town_days", "") ?: ""
        set(value) = sp.edit().putString("town_days", value).apply()

    // ---- Photo identifier ----
    /** Claude API key for "What's this?". Blank means "use Google Lens instead". */
    var claudeApiKey: String
        get() = sp.getString("claude_api_key", "") ?: ""
        set(value) = sp.edit().putString("claude_api_key", value.trim()).apply()

    // ---- Family feed ----
    /** Feed file names she has already seen, so new ones can be marked. */
    var feedSeen: Set<String>
        get() = sp.getStringSet("feed_seen", emptySet())!!.toSet()
        set(value) = sp.edit().putStringSet("feed_seen", value).apply()

    var contacts: List<FamilyContact>
        get() {
            val raw = sp.getString("contacts", null) ?: return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    FamilyContact(o.optString("name"), o.optString("phone"))
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
        set(value) {
            val arr = JSONArray()
            value.forEach { arr.put(JSONObject().put("name", it.name).put("phone", it.phone)) }
            sp.edit().putString("contacts", arr.toString()).apply()
        }
}
