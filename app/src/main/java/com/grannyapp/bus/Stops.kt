package com.grannyapp.bus

import android.content.Context
import com.grannyapp.Geo
import com.grannyapp.LatLon
import com.grannyapp.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

data class BusStop(
    val atco: String,
    val name: String,
    val indicator: String,
    val pos: LatLon,
) {
    /** e.g. "Berry Lane, opp Post Office". */
    val label: String get() = listOf(name, indicator).filter { it.isNotBlank() }.joinToString(", ")
}

/** Reads the national bus stop list (NaPTAN) CSV. */
object NaptanCsv {
    private val busStopTypes = setOf("BCT", "BCS", "BCQ", "BST")

    fun splitLine(line: String): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> { out += sb.toString(); sb.setLength(0) }
                else -> sb.append(c)
            }
            i++
        }
        out += sb.toString()
        return out
    }

    fun parse(lines: Sequence<String>, keep: (LatLon) -> Boolean): List<BusStop> {
        val it = lines.iterator()
        if (!it.hasNext()) return emptyList()
        val header = splitLine(it.next().removePrefix("﻿")).map { h -> h.trim().lowercase() }
        fun col(name: String) = header.indexOf(name.lowercase())
        val cAtco = col("ATCOCode")
        val cName = col("CommonName")
        val cInd = col("Indicator")
        val cLat = col("Latitude")
        val cLon = col("Longitude")
        val cType = col("StopType")
        val cStatus = col("Status")
        if (cAtco < 0 || cName < 0 || cLat < 0 || cLon < 0) throw IOException("Unexpected bus stop file")

        val out = ArrayList<BusStop>()
        while (it.hasNext()) {
            val f = splitLine(it.next())
            fun get(i: Int) = if (i in f.indices) f[i].trim() else ""
            if (cType >= 0 && get(cType).isNotEmpty() && get(cType).uppercase() !in busStopTypes) continue
            val status = get(cStatus).lowercase()
            if (status == "inactive" || status == "del") continue
            val lat = get(cLat).toDoubleOrNull() ?: continue
            val lon = get(cLon).toDoubleOrNull() ?: continue
            val pos = LatLon(lat, lon)
            if (!keep(pos)) continue
            out += BusStop(get(cAtco), get(cName), get(cInd), pos)
        }
        return out
    }
}

/**
 * Downloads Lancashire's bus stops once, keeps those within about 20 miles of
 * Longridge, and saves them on the phone so later starts are instant.
 */
object StopRepository {
    private const val LANCASHIRE_CSV =
        "https://naptan.api.dft.gov.uk/v1/access-nodes?atcoAreaCodes=250&dataFormat=csv"
    private const val RADIUS_M = 32_000.0
    private const val MAX_AGE_MS = 60L * 24 * 60 * 60 * 1000

    @Volatile private var memory: List<BusStop>? = null

    suspend fun load(ctx: Context): List<BusStop> = withContext(Dispatchers.IO) {
        memory?.let { return@withContext it }
        val cache = cacheFile(ctx)
        val fresh = cache.exists() && System.currentTimeMillis() - cache.lastModified() < MAX_AGE_MS
        val stops = if (fresh) {
            readCache(cache)
        } else {
            try {
                download(cache)
            } catch (e: Exception) {
                if (cache.exists()) readCache(cache) else throw e
            }
        }
        memory = stops
        stops
    }

    /** Used overnight: fetch a fresh copy if the saved one is older than [days]. */
    suspend fun refreshIfOlderThan(ctx: Context, days: Int) = withContext(Dispatchers.IO) {
        val cache = cacheFile(ctx)
        val ageMs = System.currentTimeMillis() - cache.lastModified()
        if (!cache.exists() || ageMs > days * 24L * 60 * 60 * 1000) {
            memory = download(cache)
        }
    }

    private fun cacheFile(ctx: Context) = File(ctx.filesDir, "stops.tsv")

    private fun download(cache: File): List<BusStop> {
        val downloaded = Net.get(LANCASHIRE_CSV) { input ->
            NaptanCsv.parse(input.bufferedReader().lineSequence()) { Geo.distanceMetres(it, Geo.LONGRIDGE) < RADIUS_M }
        }
        if (downloaded.isEmpty()) throw IOException("No bus stops in the download")
        writeCache(cache, downloaded)
        return downloaded
    }

    private fun writeCache(file: File, stops: List<BusStop>) {
        val tmp = File(file.path + ".tmp")
        tmp.bufferedWriter().use { w ->
            for (s in stops) {
                w.write(listOf(s.atco, s.name, s.indicator, s.pos.lat.toString(), s.pos.lon.toString())
                    .joinToString("\t") { it.replace('\t', ' ').replace('\n', ' ') })
                w.newLine()
            }
        }
        tmp.renameTo(file)
    }

    private fun readCache(file: File): List<BusStop> = file.readLines().mapNotNull { line ->
        val p = line.split('\t')
        if (p.size < 5) return@mapNotNull null
        val lat = p[3].toDoubleOrNull() ?: return@mapNotNull null
        val lon = p[4].toDoubleOrNull() ?: return@mapNotNull null
        BusStop(p[0], p[1], p[2], LatLon(lat, lon))
    }
}
