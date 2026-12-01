package com.grannyapp.walks

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.grannyapp.LatLon
import com.grannyapp.Prefs
import com.grannyapp.events.clockLabel
import com.grannyapp.family.PickFamilyDialog
import com.grannyapp.family.rememberSendLocation
import com.grannyapp.garden.NATURE_NOTES
import com.grannyapp.openMapAt
import com.grannyapp.openUrl
import com.grannyapp.rememberLocation
import com.grannyapp.rememberLocationAccess
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import com.grannyapp.ui.WeatherStrip
import com.grannyapp.ui.rememberWeather
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

data class WalkStats(val count: Int, val miles: Double)

fun walkStats(log: List<String>, year: Int): WalkStats {
    val thisYear = log.mapNotNull { line ->
        val p = line.split('|')
        val d = runCatching { LocalDate.parse(p[0]) }.getOrNull() ?: return@mapNotNull null
        if (d.year == year) p.getOrNull(2)?.toDoubleOrNull() ?: 0.0 else null
    }
    return WalkStats(thisYear.size, thisYear.sum())
}

@Composable
fun WalksScreen(onBack: () -> Unit, openBuses: () -> Unit, openChallenges: () -> Unit = {}) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val sendLocation = rememberSendLocation()
    val access = rememberLocationAccess()
    val location by rememberLocation(access.granted)
    val weather by rememberWeather()
    val today = remember { LocalDate.now() }
    var picking by remember { mutableStateOf(false) }
    var choosingLength by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(WalkCheckIn.active(prefs)) }
    var log by remember { mutableStateOf(prefs.walkLog) }
    var route by remember { mutableStateOf<Walk?>(null) }
    route?.let { w ->
        RouteScreen(w, onBack = { route = null }, openBuses = openBuses)
        return
    }
    val smsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    ScreenFrame("Walks", "🥾", onBack) {
        val a = active
        if (a == null) {
            BigButton("🥾 I'm going for a walk", color = Tiles.Walks) {
                if (!access.granted) access.request()
                if (!WalkCheckIn.canText(ctx) && prefs.contacts.isNotEmpty()) smsPermission.launch(Manifest.permission.SEND_SMS)
                choosingLength = true
            }
        } else {
            InfoCard {
                Text("You're out walking", style = MaterialTheme.typography.titleLarge)
                Text("Back by ${clockLabel(a.backBy)}", style = MaterialTheme.typography.headlineSmall)
                if (a.backBy.isBefore(LocalDateTime.now())) {
                    Text("It's past your time, so tap below when you're home.", style = MaterialTheme.typography.bodyLarge)
                }
                BigButton("🏠 I'm back home", color = Tiles.Green) {
                    WalkCheckIn.finish(ctx)
                    active = null
                    Toast.makeText(ctx, "Welcome home!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        StepsCard()
        BigButton("🔎 Seasonal challenges: what can I find?", color = Tiles.Garden, onClick = openChallenges)

        val stats = walkStats(log, today.year)
        InfoCard {
            Text("🏅 Your walks this year", style = MaterialTheme.typography.titleLarge)
            Text(
                if (stats.count == 0) "None logged yet. Tap \"I did this walk\" after a walk."
                else "${stats.count} walks, about ${"%.0f".format(stats.miles)} miles",
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        weather?.let { w ->
            WeatherStrip(w)
            w.day(today)?.sunset?.let { sunset ->
                Text(
                    "🌅 Sunset is at ${clockLabel(sunset)}, so aim to be home by ${clockLabel(sunset.minusMinutes(30))}.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        InfoCard {
            Text("🐦 Look out for in ${today.month.getDisplayName(TextStyle.FULL, Locale.UK)}", style = MaterialTheme.typography.titleLarge)
            Text(NATURE_NOTES[today.month].orEmpty(), style = MaterialTheme.typography.bodyLarge)
        }

        BigButton("📍 Send my location to family", color = Tiles.Family) { picking = true }

        LOCAL_WALKS.forEach { w ->
            InfoCard {
                Text("${w.emoji} ${w.name}", style = MaterialTheme.typography.titleLarge)
                Text("${w.distance} · ${w.terrain}", style = MaterialTheme.typography.titleMedium)
                Text(w.about, style = MaterialTheme.typography.bodyLarge)
                Text("Getting there: ${w.gettingThere}", style = MaterialTheme.typography.bodyMedium)
                w.busHome?.let { Text("🚌 Home: $it", style = MaterialTheme.typography.bodyMedium) }
                if (w.steps.isNotEmpty()) BigButton("🧭 Big-print directions", color = Tiles.Walks) { route = w }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigButton("🗺 Map", Modifier.weight(1f), color = Tiles.Walks) { ctx.openMapAt(w.lat, w.lon, w.start) }
                    BigButton("🚌 Buses", Modifier.weight(1f), color = Tiles.Bus, onClick = openBuses)
                }
                BigButton("✅ I did this walk", color = Tiles.Green) {
                    log = log + "$today|${w.name.replace('|', ' ')}|${w.miles}"
                    prefs.walkLog = log
                    Toast.makeText(ctx, "Well done! Added to your walks.", Toast.LENGTH_SHORT).show()
                }
            }
        }
        BigButton("Group walks near Longridge (Ramblers)") {
            ctx.openUrl("https://www.ramblers.org.uk/go-walking/group-walks/longridge")
        }
    }

    if (choosingLength) {
        AlertDialog(
            onDismissRequest = { choosingLength = false },
            title = { Text("How long will you be?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "If you're not back by then, the phone will ask you. If you still don't answer, it texts your family.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    listOf("1 hour" to 1.0, "2 hours" to 2.0, "3 hours" to 3.0, "Half a day" to 5.0).forEach { (label, hours) ->
                        BigButton(label, color = Tiles.Walks) {
                            val here = location?.let { LatLon(it.latitude, it.longitude) }
                            WalkCheckIn.start(ctx, hours, here, "")
                            active = WalkCheckIn.active(prefs)
                            choosingLength = false
                            Toast.makeText(ctx, "Have a lovely walk!", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { choosingLength = false }) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
        )
    }

    if (picking) {
        PickFamilyDialog(
            onPick = { picking = false; sendLocation(it) },
            onDismiss = { picking = false },
        )
    }
}
