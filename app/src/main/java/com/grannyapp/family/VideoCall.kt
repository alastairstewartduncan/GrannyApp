package com.grannyapp.family

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.grannyapp.FamilyContact
import com.grannyapp.Prefs
import com.grannyapp.callNumber

/**
 * One-tap video call. With WhatsApp, the app finds that person's WhatsApp
 * video-call entry in the phone's contacts and rings it straight away. That
 * needs the person saved in her phone's contacts with the same number.
 * If it can't, it opens their WhatsApp chat (she taps the camera at the top).
 */
object VideoCall {
    const val WHATSAPP = "whatsapp"
    const val MEET = "meet"
    private const val WA_PACKAGE = "com.whatsapp"
    private const val WA_VIDEO = "vnd.android.cursor.item/vnd.com.whatsapp.video.call"
    private const val MEET_PACKAGE = "com.google.android.apps.tachyon"

    /** Who the big button rings: the person chosen in Family settings, or the first person. */
    fun person(prefs: Prefs): FamilyContact? {
        val all = prefs.contacts
        return all.firstOrNull { it.name == prefs.videoCallName } ?: all.firstOrNull()
    }

    fun installed(ctx: Context, pkg: String) =
        runCatching { ctx.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)

    fun canReadContacts(ctx: Context) =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    /** Starts the call. Returns a short note if it had to fall back to something else. */
    fun start(ctx: Context, who: FamilyContact, app: String): String? {
        if (app == MEET && installed(ctx, MEET_PACKAGE)) {
            val ok = runCatching {
                ctx.startActivity(
                    Intent("com.google.android.apps.tachyon.action.CALL", Uri.parse("tel:+${PhoneNumbers.digits(who.phone)}"))
                        .setPackage(MEET_PACKAGE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.isSuccess
            if (ok) return null
        }
        if (installed(ctx, WA_PACKAGE)) {
            whatsAppVideoRow(ctx, who.phone)?.let { id ->
                val ok = runCatching {
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW)
                            .setDataAndType(Uri.parse("content://com.android.contacts/data/$id"), WA_VIDEO)
                            .setPackage(WA_PACKAGE)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }.isSuccess
                if (ok) return null
            }
            val ok = runCatching {
                ctx.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/${PhoneNumbers.digits(who.phone)}"))
                        .setPackage(WA_PACKAGE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.isSuccess
            if (ok) return "Tap the little camera at the top to see ${who.name}."
        }
        ctx.callNumber(who.phone, direct = false)
        return "Video calling isn't set up, so this is an ordinary phone call."
    }

    /** The contacts row WhatsApp adds for "Video call +44…", for this number. */
    private fun whatsAppVideoRow(ctx: Context, phone: String): Long? {
        if (!canReadContacts(ctx)) return null
        return runCatching {
            ctx.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data._ID, ContactsContract.Data.DATA1, ContactsContract.Data.DATA3),
                "${ContactsContract.Data.MIMETYPE} = ?", arrayOf(WA_VIDEO), null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val d1 = c.getString(1).orEmpty().substringBefore('@')
                    val d3 = c.getString(2).orEmpty()
                    if (PhoneNumbers.sameNumber("+$d1", phone) || PhoneNumbers.sameNumber(d3.filter { it.isDigit() || it == '+' }, phone)) return@use c.getLong(0)
                }
                null
            }
        }.getOrNull()
    }
}

/** Returns a function that starts a video call, asking once to look in her contacts first. */
@Composable
fun rememberVideoCall(): (FamilyContact) -> Unit {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var pending by remember { mutableStateOf<FamilyContact?>(null) }
    fun go(who: FamilyContact) {
        VideoCall.start(ctx, who, prefs.videoCallApp)?.let { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show() }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pending?.let { go(it) }
        pending = null
    }
    return { who ->
        if (prefs.videoCallApp == VideoCall.WHATSAPP && !VideoCall.canReadContacts(ctx)) {
            pending = who
            ask.launch(Manifest.permission.READ_CONTACTS)
        } else {
            go(who)
        }
    }
}
