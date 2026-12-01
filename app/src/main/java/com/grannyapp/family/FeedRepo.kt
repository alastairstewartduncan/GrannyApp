package com.grannyapp.family

import android.content.Context
import com.grannyapp.BuildConfig
import com.grannyapp.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Photos, voice notes and messages from family. Family upload them to the
 * "family-feed" folder of the app's GitHub repo; the phone copies them down.
 * Downloaded files are kept, so they still show without the internet.
 */
object FeedRepo {
    private const val FOLDER = "family-feed"
    private const val MAX_BYTES = 15L * 1024 * 1024

    fun dir(ctx: Context) = File(ctx.filesDir, "feed").apply { mkdirs() }

    /** What's on the phone now, newest first. */
    fun local(ctx: Context): List<Pair<FeedItem, File>> =
        FeedItem.sort(dir(ctx).listFiles().orEmpty().filter { it.isFile && !it.name.endsWith(".part") }.mapNotNull { FeedItem.parse(it.name) })
            .map { it to File(dir(ctx), it.fileName) }

    fun messageText(file: File): String = runCatching { file.readText().trim() }.getOrDefault("")

    /** Fetches anything new. Returns the names of new files. Files family removed are removed here too. */
    suspend fun refresh(ctx: Context): List<String> = withContext(Dispatchers.IO) {
        val token = Prefs(ctx).updateToken
        val listing = JSONArray(read("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/contents/$FOLDER", token, "application/vnd.github+json", missingOk = true).toString(Charsets.UTF_8))
        val remote = (0 until listing.length()).map { listing.getJSONObject(it) }
            .filter { it.optString("type") == "file" && FeedItem.parse(it.optString("name")) != null && it.optLong("size") <= MAX_BYTES }
        val dir = dir(ctx)
        val names = remote.map { it.optString("name") }.toSet()
        dir.listFiles().orEmpty().filter { it.name !in names }.forEach { it.delete() }
        val added = mutableListOf<String>()
        for (o in remote) {
            val name = o.optString("name")
            val target = File(dir, name)
            if (target.exists() && target.length() == o.optLong("size")) continue
            val part = File(dir, "$name.part")
            runCatching {
                part.writeBytes(read(o.optString("url"), token, "application/vnd.github.raw"))
                part.renameTo(target)
                added += name
            }.onFailure { part.delete() }
        }
        added
    }

    private fun read(url: String, token: String, accept: String, missingOk: Boolean = false): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 60_000
        conn.setRequestProperty("Accept", accept)
        conn.setRequestProperty("User-Agent", "GrannyApp-feed")
        if (token.isNotBlank()) conn.setRequestProperty("Authorization", "Bearer $token")
        try {
            val code = conn.responseCode
            if (code == 404 && missingOk) return "[]".toByteArray() // no folder yet
            if (code !in 200..299) throw IOException("HTTP $code")
            return conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }
}
