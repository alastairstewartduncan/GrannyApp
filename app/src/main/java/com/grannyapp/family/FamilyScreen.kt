package com.grannyapp.family

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.grannyapp.FamilyContact
import com.grannyapp.Prefs
import com.grannyapp.callNumber
import com.grannyapp.locationLink
import com.grannyapp.rememberLocation
import com.grannyapp.rememberLocationAccess
import com.grannyapp.sendText
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles

@Composable
fun FamilyScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val contacts = remember { Prefs(ctx).contacts }
    val sendLocation = rememberSendLocation()
    val videoCall = rememberVideoCall()

    var pendingCall by remember { mutableStateOf<String?>(null) }
    val callPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // If she says no, fall back to opening the dialler with the number filled in.
        pendingCall?.let { ctx.callNumber(it, direct = granted) }
        pendingCall = null
    }
    fun call(phone: String) {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            ctx.callNumber(phone, direct = true)
        } else {
            pendingCall = phone
            callPermission.launch(Manifest.permission.CALL_PHONE)
        }
    }

    ScreenFrame("Family", "📞", onBack) {
        if (contacts.isEmpty()) {
            InfoCard {
                Text("No family numbers yet.", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Family can add them: on the home screen, press and hold \"Family settings\".",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        contacts.forEach { c ->
            InfoCard {
                Text(c.name, style = MaterialTheme.typography.headlineSmall)
                BigButton("📞 Call ${c.name}", color = Tiles.Family) { call(c.phone) }
                BigButton("📹 Video call ${c.name}", color = Tiles.Blue) { videoCall(c) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigButton("💬 Text", Modifier.weight(1f)) { ctx.sendText(c.phone, "") }
                    BigButton("📍 Where I am", Modifier.weight(1f)) { sendLocation(c) }
                }
            }
        }
    }
}

/** Returns a function that texts a family member a map link to where Granny is now. */
@Composable
fun rememberSendLocation(): (FamilyContact) -> Unit {
    val ctx = LocalContext.current
    val access = rememberLocationAccess()
    val location by rememberLocation(access.granted)
    return { contact ->
        val here = location
        when {
            !access.granted -> access.request()
            here == null -> toast(ctx, "Still finding where you are. Try again in a moment.")
            else -> ctx.sendText(contact.phone, "I'm here: ${locationLink(here.latitude, here.longitude)}")
        }
    }
}

/** A pop-up list of family, used by the Walks screen's "Send my location" button. */
@Composable
fun PickFamilyDialog(onPick: (FamilyContact) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val contacts = remember { Prefs(ctx).contacts }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send to who?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            if (contacts.isEmpty()) {
                Text("No family numbers set up yet.", style = MaterialTheme.typography.bodyLarge)
            } else {
                androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    contacts.forEach { c -> BigButton(c.name, color = Tiles.Family) { onPick(c) } }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
    )
}

private fun toast(ctx: Context, msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
