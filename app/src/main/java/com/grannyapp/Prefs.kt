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

    // ---- Helpers for simple "one record per line" lists ----
    private fun lines(key: String): List<String> =
        (sp.getString(key, "") ?: "").split('\n').filter { it.isNotBlank() }
    private fun setLines(key: String, value: List<String>) = sp.edit().putString(key, value.joinToString("\n")).apply()

    // ---- Lawn health log ----
    /** Monthly lawn checks, as LawnLog lines. */
    var lawnChecks: List<String>
        get() = lines("lawn_checks")
        set(value) = setLines("lawn_checks", value)

    /** Lawn jobs done, as "2026-04-12|feed" lines. */
    var lawnTreatments: List<String>
        get() = lines("lawn_treatments")
        set(value) = setLines("lawn_treatments", value)

    // ---- Garden visitors, as "2026-12-01|robin" lines (one per sighting) ----
    var visitorLog: List<String>
        get() = lines("visitor_log")
        set(value) = setLines("visitor_log", value)

    // ---- Seasonal walk challenges found, as "2026-04-20|bluebells" lines ----
    var challengesFound: List<String>
        get() = lines("challenges_found")
        set(value) = setLines("challenges_found", value)

    // ---- Steps ----
    /** Gentle daily step goal, set by family. */
    var stepGoal: Int
        get() = sp.getInt("step_goal", 2500)
        set(value) = sp.edit().putInt("step_goal", value).apply()

    /** Step counter bookkeeping, see walks/Steps.kt. */
    var stepState: String
        get() = sp.getString("step_state", "") ?: ""
        set(value) = sp.edit().putString("step_state", value).apply()

    /** Steps on recent days, as "2026-12-01|3120" lines. */
    var stepHistory: List<String>
        get() = lines("step_history")
        set(value) = setLines("step_history", value)

    // ---- Recipe box: her own recipes as JSON ----
    var recipesJson: String
        get() = sp.getString("recipes", "[]") ?: "[]"
        set(value) = sp.edit().putString("recipes", value).apply()

    // ---- Daily brain teaser: dates she solved it ----
    var teasersDone: Set<String>
        get() = sp.getStringSet("teasers_done", emptySet())!!.toSet()
        set(value) = sp.edit().putStringSet("teasers_done", value).apply()

    // ---- Video call ----
    /** Name of the family member the big Video call button rings. Blank means the first person. */
    var videoCallName: String
        get() = sp.getString("video_call_name", "") ?: ""
        set(value) = sp.edit().putString("video_call_name", value).apply()

    /** "whatsapp" or "meet". */
    var videoCallApp: String
        get() = sp.getString("video_call_app", "whatsapp") ?: "whatsapp"
        set(value) = sp.edit().putString("video_call_app", value).apply()

    // ---- "I'm OK today" ----
    /** When she last tapped, as "2026-12-01|09:12". */
    var okLast: String
        get() = sp.getString("ok_last", "") ?: ""
        set(value) = sp.edit().putString("ok_last", value).apply()

    /** Minutes after midnight for the gentle "tap I'm OK" reminder (default 10:30). -1 means off. */
    var okRemindAt: Int
        get() = sp.getInt("ok_remind_at", 10 * 60 + 30)
        set(value) = sp.edit().putInt("ok_remind_at", value).apply()

    /** Minutes after midnight to text family if she hasn't tapped (-1 means never, the default). */
    var okAlertAt: Int
        get() = sp.getInt("ok_alert_at", -1)
        set(value) = sp.edit().putInt("ok_alert_at", value).apply()

    /** Dates the reminder and family alert went out, as "2026-12-01|remind" lines. */
    var okNotified: List<String>
        get() = lines("ok_notified")
        set(value) = setLines("ok_notified", value.takeLast(10))

    // ---- Garden club swap board ----
    var swapJson: String
        get() = sp.getString("swap", "[]") ?: "[]"
        set(value) = sp.edit().putString("swap", value).apply()

    /** Swaps done, as "2026-09-10|Jean|gave|got" lines. */
    var swapLog: List<String>
        get() = lines("swap_log")
        set(value) = setLines("swap_log", value)

    var gardenFriends: List<FamilyContact>
        get() = contactsFrom(sp.getString("garden_friends", null))
        set(value) = sp.edit().putString("garden_friends", contactsJson(value)).apply()

    var contacts: List<FamilyContact>
        get() = contactsFrom(sp.getString("contacts", null))
        set(value) = sp.edit().putString("contacts", contactsJson(value)).apply()

    private fun contactsFrom(raw: String?): List<FamilyContact> {
        raw ?: return emptyList()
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

    private fun contactsJson(value: List<FamilyContact>): String {
        val arr = JSONArray()
        value.forEach { arr.put(JSONObject().put("name", it.name).put("phone", it.phone)) }
        return arr.toString()
    }
}
