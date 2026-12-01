package com.grannyapp.help

import com.grannyapp.locationLink

object HelpMessage {
    /** The text family get when she presses Help. */
    fun text(lat: Double?, lon: Double?, accuracyMetres: Float?, ageMinutes: Long?): String = buildString {
        append("HELP: I pressed the help button on my phone. Please call me now.")
        if (lat != null && lon != null) {
            append(" I'm here: ${locationLink(lat, lon)}")
            if (accuracyMetres != null && accuracyMetres > 200) append(" (rough position)")
            if (ageMinutes != null && ageMinutes > 15) append(" (from $ageMinutes minutes ago)")
        } else {
            append(" My phone couldn't find where I am.")
        }
    }
}
