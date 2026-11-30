package com.grannyapp.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.grannyapp.BuildConfig
import com.grannyapp.Prefs
import com.grannyapp.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Fetches the newest version of the app from the repo's GitHub Releases and
 * installs it. On Android 12 and later, once this app has installed itself
 * once, Android lets later updates go in without asking Granny anything.
 * If the phone does insist on asking, a "tap to update" notification appears.
 */
object Updater {
    private const val APK_NAME = "granny.apk"
    const val CHANNEL = "updates"

    data class Release(val versionCode: Int, val apiUrl: String, val downloadUrl: String)

    /** Release tags look like "v57"; the number is the app's versionCode. */
    fun versionFromTag(tag: String): Int? = tag.trim().removePrefix("v").removePrefix("V").toIntOrNull()

    fun parseLatest(json: String): Release? {
        val o = JSONObject(json)
        val version = versionFromTag(o.optString("tag_name")) ?: return null
        val assets = o.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            if (a.optString("name") == APK_NAME) {
                return Release(version, a.optString("url"), a.optString("browser_download_url"))
            }
        }
        return null
    }

    /** Checks for a newer version and starts installing it. Returns a short note for family. */
    suspend fun checkAndInstall(ctx: Context): String = withContext(Dispatchers.IO) {
        val prefs = Prefs(ctx)
        val token = prefs.updateToken
        val note = try {
            val latestJson = open("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/latest", token, "application/vnd.github+json")
                .use { it.readBytes().toString(Charsets.UTF_8) }
            val release = parseLatest(latestJson)
            when {
                release == null -> "No app versions published yet."
                release.versionCode <= BuildConfig.VERSION_CODE -> "Up to date (version 1.${BuildConfig.VERSION_CODE})."
                else -> {
                    val apk = download(ctx, release, token)
                    val info = ctx.packageManager.getPackageArchiveInfo(apk.path, 0)
                    if (info == null || info.packageName != ctx.packageName) {
                        apk.delete()
                        "The downloaded update didn't look right, so it was skipped."
                    } else {
                        install(ctx, apk)
                        "Installing version 1.${release.versionCode}…"
                    }
                }
            }
        } catch (e: IOException) {
            if (e.message?.contains("HTTP 404") == true && token.isBlank()) {
                "Couldn't see the updates. If the GitHub repo is private, add an update token in Family settings."
            } else {
                "Couldn't check for updates (${e.message})."
            }
        }
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("d MMM, h:mm a"))
        prefs.lastUpdateNote = "$stamp: $note"
        note
    }

    private fun open(url: String, token: String, accept: String): InputStream {
        var target = url
        var sendAuth = token.isNotBlank()
        repeat(5) {
            val conn = URL(target).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 20_000
            conn.readTimeout = 120_000
            conn.setRequestProperty("Accept", accept)
            conn.setRequestProperty("User-Agent", "GrannyApp-updater")
            // The token goes only to GitHub's API, never to the file host it redirects to.
            if (sendAuth) conn.setRequestProperty("Authorization", "Bearer $token")
            val code = conn.responseCode
            if (code in 300..399) {
                val next = conn.getHeaderField("Location") ?: throw IOException("HTTP $code without a location")
                conn.disconnect()
                target = URL(URL(target), next).toString()
                sendAuth = sendAuth && URL(target).host == "api.github.com"
                return@repeat
            }
            if (code !in 200..299) {
                conn.disconnect()
                throw IOException("HTTP $code")
            }
            return conn.inputStream
        }
        throw IOException("Too many redirects")
    }

    private fun download(ctx: Context, release: Release, token: String): File {
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "granny-${release.versionCode}.apk")
        val input = if (token.isNotBlank()) open(release.apiUrl, token, "application/octet-stream")
        else open(release.downloadUrl, "", "application/octet-stream")
        input.use { i -> file.outputStream().use { o -> i.copyTo(o) } }
        return file
    }

    private fun install(ctx: Context, apk: File) {
        val installer = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(ctx.packageName)
            if (Build.VERSION.SDK_INT >= 31) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("granny.apk", 0, apk.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val result = PendingIntent.getBroadcast(
                ctx, sessionId, Intent(ctx, InstallResultReceiver::class.java), flags,
            )
            session.commit(result.intentSender)
        }
    }

    /** Shown when Android wants a tap before installing: Granny or family taps it in the morning. */
    fun notifyTapToUpdate(ctx: Context, confirm: Intent) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_DEFAULT))
        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pending = PendingIntent.getActivity(ctx, 2, confirm, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("A new version of the app is ready")
            .setContentText("Tap here, then tap Update.")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(2002, n)
        } catch (e: SecurityException) {
            // Notifications turned off; family can use "Check for updates now" instead.
        }
    }
}
