package com.grannyapp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat

object Sms {
    fun canSend(ctx: Context) =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    /** Sends [text] to each contact in the background. Returns how many it went to. */
    fun sendToAll(ctx: Context, contacts: List<FamilyContact>, text: String): Int {
        if (!canSend(ctx)) return 0
        val sms: SmsManager = if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(SmsManager::class.java)
        else @Suppress("DEPRECATION") SmsManager.getDefault()
        return contacts.count { c ->
            runCatching { sms.sendMultipartTextMessage(c.phone, null, sms.divideMessage(text), null, null) }.isSuccess
        }
    }

    /** Opens the Messages app with all their numbers and the text filled in, for her to press Send. */
    fun openForAll(ctx: Context, contacts: List<FamilyContact>, text: String) {
        ctx.sendText(contacts.joinToString(";") { it.phone }, text)
    }
}
