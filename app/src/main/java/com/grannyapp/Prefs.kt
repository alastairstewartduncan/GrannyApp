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

    var askedForNotifications: Boolean
        get() = sp.getBoolean("asked_notifications", false)
        set(value) = sp.edit().putBoolean("asked_notifications", value).apply()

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
