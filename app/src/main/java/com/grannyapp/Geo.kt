package com.grannyapp

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLon(val lat: Double, val lon: Double)

object Geo {
    /** Longridge town centre, used until the phone knows where Granny is. */
    val LONGRIDGE = LatLon(53.8306, -2.6006)

    fun distanceMetres(a: LatLon, b: LatLon): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(h), sqrt(1 - h))
    }

    /** "150 yards", "0.6 miles", "12 miles". */
    fun friendlyDistance(metres: Double): String {
        val yards = metres * 1.09361
        return when {
            yards < 100 -> "${((yards / 10).roundToInt() * 10).coerceAtLeast(10)} yards"
            yards < 440 -> "${(yards / 50).roundToInt() * 50} yards"
            else -> {
                val miles = metres / 1609.344
                if (miles < 10) String.format(Locale.UK, "%.1f miles", miles) else "${miles.roundToInt()} miles"
            }
        }
    }
}
