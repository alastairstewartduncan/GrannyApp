package com.grannyapp.settings

import android.content.Intent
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

/** Set-up for family. Reached by pressing and holding "Family settings" on the home screen. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val contacts = remember { mutableStateListOf<FamilyContact>().apply { addAll(prefs.contacts) } }
    var calendar by remember { mutableStateOf(prefs.calendarUrl) }
    var apiKey by remember { mutableStateOf(prefs.bodsApiKeyOverride) }
    var updateToken by remember { mutableStateOf(prefs.updateToken) }
    var updateNote by remember { mutableStateOf(prefs.lastUpdateNote) }
    var checking by remember { mutableStateOf(false) }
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
            prefs.contacts = contacts.filter { it.phone.isNotBlank() }.map { it.copy(name = it.name.trim().ifBlank { it.phone.trim() }, phone = it.phone.trim()) }
            prefs.calendarUrl = calendar
            prefs.bodsApiKeyOverride = apiKey
            Toast.makeText(ctx, "Saved", Toast.LENGTH_SHORT).show()
            onBack()
        }
    }
}
