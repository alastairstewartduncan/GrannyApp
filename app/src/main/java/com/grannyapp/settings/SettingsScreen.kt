package com.grannyapp.settings

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.grannyapp.events.U3A_GROUPS
import com.grannyapp.ui.TextSize
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import com.grannyapp.safeStart
import com.grannyapp.update.Updater
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import com.grannyapp.BuildConfig
import com.grannyapp.FamilyContact
import com.grannyapp.Prefs
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.bins.BinSettings

/** Set-up for family. Reached by pressing and holding "Family settings" on the home screen. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val contacts = remember { mutableStateListOf<FamilyContact>().apply { addAll(prefs.contacts) } }
    var calendar by remember { mutableStateOf(prefs.calendarUrl) }
    var apiKey by remember { mutableStateOf(prefs.bodsApiKeyOverride) }
    var updateToken by remember { mutableStateOf(prefs.updateToken) }
    var textScale by remember { mutableStateOf(prefs.textScale) }
    var u3a by remember { mutableStateOf(prefs.u3aGroups) }
    var travel by remember { mutableStateOf(prefs.travelMinutes) }
    var updateNote by remember { mutableStateOf(prefs.lastUpdateNote) }
    var checking by remember { mutableStateOf(false) }
    var townDays by remember { mutableStateOf(prefs.townDaysText) }
    var claudeKey by remember { mutableStateOf(prefs.claudeApiKey) }
    var videoName by remember { mutableStateOf(prefs.videoCallName) }
    var videoApp by remember { mutableStateOf(prefs.videoCallApp) }
    var okRemind by remember { mutableStateOf(prefs.okRemindAt) }
    var okAlert by remember { mutableStateOf(prefs.okAlertAt) }
    var stepGoal by remember { mutableStateOf(prefs.stepGoal) }
    val scope = rememberCoroutineScope()

    ScreenFrame("Family settings", "⚙️", onBack) {
        Text("Family to call", style = MaterialTheme.typography.headlineSmall)
        contacts.forEachIndexed { i, c ->
            InfoCard {
                OutlinedTextField(
                    value = c.name,
                    onValueChange = { contacts[i] = c.copy(name = it) },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = c.phone,
                    onValueChange = { contacts[i] = c.copy(phone = it) },
                    label = { Text("Phone number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { contacts.removeAt(i) }) { Text("Remove ${c.name.ifBlank { "this person" }}") }
            }
        }
        OutlinedButton(onClick = { contacts.add(FamilyContact("", "")) }) {
            Text("➕ Add a person", style = MaterialTheme.typography.labelLarge)
        }

        Text("Video call button", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Who the big Video call button on the home screen rings. For WhatsApp, save that person in her phone's " +
                "contacts with the same number, and the call starts straight away.",
            style = MaterialTheme.typography.bodyMedium,
        )
        ChoiceRow(contacts.map { it.name }.filter { it.isNotBlank() }.map { it to it }, videoName.ifBlank { contacts.firstOrNull()?.name ?: "" }) { videoName = it }
        ChoiceRow(listOf("WhatsApp" to com.grannyapp.family.VideoCall.WHATSAPP, "Google Meet" to com.grannyapp.family.VideoCall.MEET), videoApp) { videoApp = it }

        Text("\"I'm OK today\"", style = MaterialTheme.typography.headlineSmall)
        Text("When she taps it, every family number gets a text. If she hasn't tapped by…", style = MaterialTheme.typography.bodyMedium)
        Text("…remind her on the phone at", style = MaterialTheme.typography.titleMedium)
        ChoiceRow(listOf("Off" to -1, "9:30" to 570, "10:30" to 630, "11:30" to 690), okRemind) { okRemind = it }
        Text("…text the family at", style = MaterialTheme.typography.titleMedium)
        ChoiceRow(listOf("Never" to -1, "11am" to 660, "12 noon" to 720, "2pm" to 840), okAlert) { okAlert = it }

        Text("Daily step goal (gentle)", style = MaterialTheme.typography.headlineSmall)
        ChoiceRow(listOf("1,500" to 1500, "2,500" to 2500, "4,000" to 4000, "6,000" to 6000), stepGoal) { stepGoal = it }

        Text("Text size", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Normal" to 1.0f, "Larger" to 1.15f, "Largest" to 1.3f).forEach { (label, scale) ->
                val selected = kotlin.math.abs(textScale - scale) < 0.01f
                OutlinedButton(
                    onClick = { textScale = scale; TextSize.scale.floatValue = scale; prefs.textScale = scale },
                    modifier = Modifier.weight(1f),
                ) { Text((if (selected) "✓ " else "") + label, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
            }
        }

        Text("Her u3a groups", style = MaterialTheme.typography.headlineSmall)
        Text("Tick her groups and their regular dates appear in What's on automatically.", style = MaterialTheme.typography.bodyMedium)
        U3A_GROUPS.forEach { g ->
            val ticked = g.id in u3a
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { u3a = if (ticked) u3a - g.id else u3a + g.id },
            ) {
                Checkbox(checked = ticked, onCheckedChange = null)
                Column(Modifier.padding(start = 8.dp)) {
                    Text(g.name, style = MaterialTheme.typography.titleMedium)
                    Text(g.note, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Text("Time she needs to get to things (for \"leave by\" reminders)", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 30, 45, 60).forEach { m ->
                OutlinedButton(onClick = { travel = m }, modifier = Modifier.weight(1f)) {
                    Text((if (travel == m) "✓" else "") + "$m min", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }

        Text("Diary for What's on", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Paste a calendar's iCal address. In Google Calendar on a computer: Settings, pick the calendar, " +
                "then copy \"Secret address in iCal format\". Add u3a, WI and craft dates to that calendar.",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = calendar,
            onValueChange = { calendar = it },
            label = { Text("Calendar address (https://… .ics)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )

        BinSettings()

        Text("Market and town days", style = MaterialTheme.typography.headlineSmall)
        Text(
            "One per line, like \"Thursday: Market on Berry Lane\". They show on her Today card and the news screen.",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = townDays,
            onValueChange = { townDays = it },
            label = { Text("Town days") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("\"What's this?\" photo identifier", style = MaterialTheme.typography.headlineSmall)
        Text(
            "With a Claude API key (from console.anthropic.com) the app names birds and plants itself and reads the answer out. " +
                "Each photo costs a few pence. Without a key it offers Google Lens instead.",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = claudeKey,
            onValueChange = { claudeKey = it },
            label = { Text("Claude API key (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Family wall", style = MaterialTheme.typography.headlineSmall)
        Text(
            "To send her photos, voice notes or messages, upload them to the family-feed folder of the app's GitHub repo. " +
                "Name files like \"2026-12-01 Alastair - At the beach.jpg\". Messages are .txt files. " +
                "The newest photo shows on her Today card.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Text("Live buses", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Live bus positions come from the government's Bus Open Data Service. Register free at " +
                "data.bus-data.dft.gov.uk, then paste your API key here." +
                if (BuildConfig.BODS_API_KEY.isNotBlank()) " (A key is already built in; leave blank to use it.)" else "",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("Bus Open Data API key") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (prefs.homeStopAtco != null) {
            OutlinedButton(onClick = {
                prefs.homeStopAtco = null
                Toast.makeText(ctx, "The nearest stop will be used again.", Toast.LENGTH_LONG).show()
            }) { Text("Forget her chosen bus stop", style = MaterialTheme.typography.labelLarge) }
        }

        Text("App updates", style = MaterialTheme.typography.headlineSmall)
        Text(
            "This is version ${BuildConfig.VERSION_NAME}. Each night around 2:30am, on Wi-Fi, the phone refreshes " +
                "the diary and bus stops and installs any new version published on GitHub.",
            style = MaterialTheme.typography.bodyMedium,
        )
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            OutlinedButton(onClick = {
                ctx.safeStart(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                )
            }) { Text("Allow this app to install its updates", style = MaterialTheme.typography.labelLarge) }
        }
        Text(
            "If the GitHub repo is private, paste a read-only token (fine-grained, this repo only, Contents: read).",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = updateToken,
            onValueChange = { updateToken = it },
            label = { Text("GitHub update token (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(enabled = !checking, onClick = {
            prefs.updateToken = updateToken
            checking = true
            scope.launch {
                Updater.checkAndInstall(ctx)
                updateNote = prefs.lastUpdateNote
                checking = false
            }
        }) { Text(if (checking) "Checking…" else "Check for updates now", style = MaterialTheme.typography.labelLarge) }
        if (updateNote.isNotBlank()) Text("Last check: $updateNote", style = MaterialTheme.typography.bodyMedium)

        BigButton("💾 Save") {
            prefs.updateToken = updateToken
            prefs.u3aGroups = u3a
            prefs.travelMinutes = travel
            prefs.contacts = contacts.filter { it.phone.isNotBlank() }.map { it.copy(name = it.name.trim().ifBlank { it.phone.trim() }, phone = it.phone.trim()) }
            prefs.calendarUrl = calendar
            prefs.bodsApiKeyOverride = apiKey
            prefs.townDaysText = townDays
            prefs.claudeApiKey = claudeKey
            prefs.videoCallName = videoName
            prefs.videoCallApp = videoApp
            prefs.okRemindAt = okRemind
            prefs.okAlertAt = okAlert
            prefs.stepGoal = stepGoal
            com.grannyapp.care.OkToday.schedule(ctx)
            com.grannyapp.care.CareAlarms.reschedule(ctx)
            Toast.makeText(ctx, "Saved", Toast.LENGTH_SHORT).show()
            onBack()
        }
    }
}

/** A row of buttons to pick one option; the chosen one has a tick. */
@Composable
private fun <T> ChoiceRow(options: List<Pair<String, T>>, chosen: T, onPick: (T) -> Unit) {
    if (options.isEmpty()) {
        Text("Add a family member above first.", style = MaterialTheme.typography.bodyMedium)
        return
    }
    options.chunked(4).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { (label, value) ->
                OutlinedButton(onClick = { onPick(value) }, modifier = Modifier.weight(1f)) {
                    Text((if (value == chosen) "✓ " else "") + label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
    }
}
