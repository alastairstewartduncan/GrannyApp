package com.grannyapp.help

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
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
import com.grannyapp.Prefs
import com.grannyapp.Sms
import com.grannyapp.callNumber
import com.grannyapp.hasLocationPermission
import com.grannyapp.rememberLocation
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.Tiles
import com.grannyapp.walks.WalkCheckIn

/**
 * One big red button. She confirms once, then every family member gets a text
 * saying she needs help, with a map link to where she is.
 */
@Composable
fun HelpButton() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var asking by remember { mutableStateOf(false) }
    var located by remember { mutableStateOf(hasLocationPermission(ctx)) }
    val location by rememberLocation(located)

    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        located = hasLocationPermission(ctx)
        asking = true
    }

    fun send() {
        val contacts = prefs.contacts
        if (contacts.isEmpty()) {
            Toast.makeText(ctx, "No family numbers are set up yet. Please ring 999 if it's an emergency.", Toast.LENGTH_LONG).show()
            return
        }
        val here = location
        val fallback = if (here == null) WalkCheckIn.lastKnown(ctx) else null
        val ageMin = here?.let { (SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos) / 60_000_000_000L }
        val text = HelpMessage.text(
            here?.latitude ?: fallback?.lat, here?.longitude ?: fallback?.lon,
            here?.accuracy, ageMin,
        )
        val sent = Sms.sendToAll(ctx, contacts, text)
        if (sent > 0) {
            Toast.makeText(ctx, "Sent to ${contacts.joinToString(", ") { it.name }}. Help is on its way.", Toast.LENGTH_LONG).show()
        } else {
            // No permission to text in the background: open Messages so she just presses Send.
            Sms.openForAll(ctx, contacts, text)
        }
    }

    BigButton("🆘  Help", Modifier.heightIn(min = 88.dp), color = Tiles.Red) {
        val need = listOf(Manifest.permission.SEND_SMS, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            .filter { ContextCompat.checkSelfPermission(ctx, it) != PackageManager.PERMISSION_GRANTED }
        if (need.isEmpty()) asking = true else permissions.launch(need.toTypedArray())
    }

    if (asking) {
        val contacts = prefs.contacts
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text("Do you need help?", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "This texts your family to say you need help, with a map of where you are.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    BigButton("✅ Yes, text my family", Modifier.heightIn(min = 80.dp), color = Tiles.Red) {
                        asking = false
                        send()
                    }
                    contacts.firstOrNull()?.let { c ->
                        BigButton("📞 Ring ${c.name}", color = Tiles.Family) { asking = false; ctx.callNumber(c.phone, direct = false) }
                    }
                    BigButton("🚑 Ring 999", color = Tiles.Red) { asking = false; ctx.callNumber("999", direct = false) }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text("No, I'm fine", style = MaterialTheme.typography.labelLarge) }
            },
        )
    }
}

