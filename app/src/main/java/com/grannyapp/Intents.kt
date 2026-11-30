package com.grannyapp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.util.Locale

fun Context.safeStart(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, "Sorry, the phone can't open that.", Toast.LENGTH_LONG).show()
    } catch (e: SecurityException) {
        Toast.makeText(this, "Sorry, the phone wouldn't allow that.", Toast.LENGTH_LONG).show()
    }
}

fun Context.openUrl(url: String) = safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

fun Context.openMapAt(lat: Double, lon: Double, label: String) =
    safeStart(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(label)})")))

fun Context.openMapSearch(query: String) =
    safeStart(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}")))

fun Context.sendText(phone: String, body: String) =
    safeStart(
        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phone)}"))
            .putExtra("sms_body", body)
    )

fun Context.callNumber(phone: String, direct: Boolean) =
    safeStart(Intent(if (direct) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}")))

fun locationLink(lat: Double, lon: Double): String =
    String.format(Locale.UK, "https://maps.google.com/?q=%.5f,%.5f", lat, lon)
