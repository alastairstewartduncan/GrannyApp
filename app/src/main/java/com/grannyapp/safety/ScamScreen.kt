package com.grannyapp.safety

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.grannyapp.FamilyContact
import com.grannyapp.Prefs
import com.grannyapp.callNumber
import com.grannyapp.rememberSpeaker
import com.grannyapp.safeStart
import com.grannyapp.sendText
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles

private val TIPS = listOf(
    "🏦" to "Your bank and the police will never ask for your PIN or passwords, or ask you to move money to a \"safe account\".",
    "⏰" to "Scammers rush you. If someone says you must act now, stop. A real company will wait while you check.",
    "📞" to "If a call worries you, hang up. Then ring 159 to reach your bank safely.",
    "💬" to "Don't press links in texts about parcels, fines, refunds or your bank. Forward scam texts to 7726, it's free.",
    "👪" to "\"Hi Mum, I've a new number\" messages are a common trick. Ring their old number to check.",
    "🚪" to "Doorstep traders who say your roof or drive needs urgent work: say no, and ask family.",
    "🔒" to "Never let anyone you don't know take control of your computer or phone.",
)

/** Scam tips, plus "Was this real?" to ask family about a message. */
@Composable
fun ScamScreen(onBack: () -> Unit, shared: String? = null) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val speaker = rememberSpeaker()
    var asking by remember { mutableStateOf(shared != null) }
    var message by remember { mutableStateOf(shared ?: "") }

    ScreenFrame("Is it a scam?", "🛡", onBack) {
        BigButton("❓ Was this real? Ask family", Modifier.heightIn(min = 90.dp), color = Tiles.WhatsOn) { asking = true }
        Text(
            "Got a worrying text or email? In that message, press Share and pick Granny's app, or press the button above.",
            style = MaterialTheme.typography.bodyLarge,
        )
        BigButton("📞 Ring my bank safely (159)", color = Tiles.Family) { ctx.callNumber("159", direct = false) }
        BigButton("💬 Report a scam text (7726)", color = Tiles.Blue) { ctx.sendText("7726", "") }
        BigButton(if (speaker.speaking) "⏹ Stop" else "🔊 Read the tips to me", color = Tiles.Blue) {
            if (speaker.speaking) speaker.stop() else speaker.speak(TIPS.joinToString(" ") { it.second })
        }
        TIPS.forEach { (emoji, tip) ->
            InfoCard { Text("$emoji $tip", style = MaterialTheme.typography.bodyLarge) }
        }
        Text("To report a fraud, ring Action Fraud on 0300 123 2040.", style = MaterialTheme.typography.bodyLarge)
    }

    if (asking) AskFamilyDialog(
        message = message, onMessage = { message = it }, contacts = prefs.contacts,
        onDone = { asking = false },
    )
}

@Composable
private fun AskFamilyDialog(message: String, onMessage: (String) -> Unit, contacts: List<FamilyContact>, onDone: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Ask family: is this real?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Don't reply to it or press any links until family have checked.", style = MaterialTheme.typography.bodyLarge)
                OutlinedTextField(
                    message, onMessage, label = { Text("The message, or what they said") },
                    minLines = 3, modifier = Modifier.fillMaxWidth(),
                )
                if (contacts.isEmpty()) Text("No family numbers set up yet.", style = MaterialTheme.typography.bodyLarge)
                contacts.forEach { c ->
                    BigButton("Ask ${c.name}", color = Tiles.Family) {
                        ctx.sendText(c.phone, "Is this real or a scam? I got this:\n\n${message.take(1200)}")
                        onDone()
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDone) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
    )
}

/** Shares a screenshot of a worrying message to family through the Messages app. */
fun shareImageToFamily(ctx: android.content.Context, image: Uri) {
    val send = Intent(Intent.ACTION_SEND).setType("image/*").putExtra(Intent.EXTRA_STREAM, image)
        .putExtra(Intent.EXTRA_TEXT, "Is this real or a scam?").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.safeStart(Intent.createChooser(send, "Ask family"))
}
