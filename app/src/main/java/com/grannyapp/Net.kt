package com.grannyapp

import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

object Net {
    fun <T> get(url: String, read: (InputStream) -> T): T {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 60_000
        conn.setRequestProperty("User-Agent", "GrannyApp/0.1 (Android)")
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return conn.inputStream.use(read)
        } finally {
            conn.disconnect()
        }
    }

    fun getText(url: String): String = get(url) { it.readBytes().toString(Charsets.UTF_8) }
}
