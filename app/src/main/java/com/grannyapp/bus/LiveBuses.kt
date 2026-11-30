package com.grannyapp.bus

import com.grannyapp.LatLon
import com.grannyapp.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.w3c.dom.Element
import java.io.InputStream
import java.net.URLEncoder
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

data class LiveBus(
    val id: String,
    val line: String,
    val destination: String?,
    val operator: String,
    val pos: LatLon,
    val bearing: Float?,
)

/** An area of map, sent to the Bus Open Data Service as minLon,minLat,maxLon,maxLat. */
data class AreaBox(val minLat: Double, val minLon: Double, val maxLat: Double, val maxLon: Double) {
    fun toQuery(): String = String.format(Locale.UK, "%.4f,%.4f,%.4f,%.4f", minLon, minLat, maxLon, maxLat)

    companion object {
        fun around(c: LatLon, dLat: Double, dLon: Double) = AreaBox(c.lat - dLat, c.lon - dLon, c.lat + dLat, c.lon + dLon)
    }
}

/** Reads SIRI-VM, the live vehicle location format published by the Bus Open Data Service. */
object Siri {
    fun parse(input: InputStream, now: Instant = Instant.now(), maxAge: Duration = Duration.ofMinutes(10)): List<LiveBus> {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val doc = factory.newDocumentBuilder().parse(input)
        val activities = doc.getElementsByTagNameNS("*", "VehicleActivity")
        val out = ArrayList<LiveBus>()
        val seen = HashSet<String>()
        for (i in 0 until activities.length) {
            val a = activities.item(i) as Element
            fun text(name: String): String? =
                a.getElementsByTagNameNS("*", name).item(0)?.textContent?.trim()?.takeIf { it.isNotEmpty() }

            val lat = text("Latitude")?.toDoubleOrNull() ?: continue
            val lon = text("Longitude")?.toDoubleOrNull() ?: continue
            val recorded = text("RecordedAtTime")?.let { runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull() }
            if (recorded != null && Duration.between(recorded, now) > maxAge) continue

            val operator = text("OperatorRef") ?: ""
            val vehicle = text("VehicleRef") ?: "$lat,$lon"
            val id = "$operator-$vehicle"
            if (!seen.add(id)) continue
            out += LiveBus(
                id = id,
                line = text("PublishedLineName") ?: text("LineRef") ?: "?",
                destination = text("DestinationName")?.replace('_', ' '),
                operator = operator,
                pos = LatLon(lat, lon),
                bearing = text("Bearing")?.toFloatOrNull(),
            )
        }
        return out
    }
}

object BusApi {
    private const val FEED = "https://data.bus-data.dft.gov.uk/api/v1/datafeed/"

    fun url(apiKey: String, box: AreaBox): String =
        "$FEED?boundingBox=${box.toQuery()}&api_key=${URLEncoder.encode(apiKey, "UTF-8")}"

    suspend fun fetch(apiKey: String, box: AreaBox): List<LiveBus> = withContext(Dispatchers.IO) {
        Net.get(url(apiKey, box)) { Siri.parse(it) }
    }
}
