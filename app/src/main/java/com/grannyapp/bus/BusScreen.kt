package com.grannyapp.bus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.grannyapp.Geo
import com.grannyapp.LatLon
import com.grannyapp.Prefs
import com.grannyapp.openUrl
import com.grannyapp.rememberLocation
import com.grannyapp.rememberLocationAccess
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val REFRESH_MS = 15_000L

@Composable
fun BusScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }

    val access = rememberLocationAccess()
    LaunchedEffect(Unit) { if (!access.granted) access.request() }
    val location by rememberLocation(access.granted)
    val here = location?.let { LatLon(it.latitude, it.longitude) }

    var stops by remember { mutableStateOf<List<BusStop>>(emptyList()) }
    var stopsProblem by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        try {
            stops = StopRepository.load(ctx)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            stopsProblem = true
        }
    }

    var homeAtco by remember { mutableStateOf(prefs.homeStopAtco) }
    val nearestStop = remember(stops, here) {
        here?.let { h -> stops.minByOrNull { Geo.distanceMetres(h, it.pos) } }
    }
    val myStop = stops.firstOrNull { it.atco == homeAtco } ?: nearestStop
    val focus = myStop?.pos ?: here ?: Geo.LONGRIDGE
    val stopsOnMap = remember(stops, myStop?.atco, here) {
        stops.map { it to Geo.distanceMetres(it.pos, focus) }
            .filter { it.second < 1_200 }
            .sortedBy { it.second }
            .take(30)
            .map { it.first }
    }

    var buses by remember { mutableStateOf<List<LiveBus>>(emptyList()) }
    var previous by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var updatedAt by remember { mutableStateOf<LocalTime?>(null) }
    var busProblem by remember { mutableStateOf<String?>(null) }
    val target by rememberUpdatedState(focus)
    val apiKey = prefs.bodsApiKey
    // Only restart the feed when the area moves noticeably (about half a mile).
    val areaKey = "%.2f,%.2f".format(focus.lat, focus.lon)

    LaunchedEffect(apiKey, areaKey) {
        if (apiKey.isBlank()) {
            busProblem = "Live buses need a free key. Ask family to add it in Family settings."
            return@LaunchedEffect
        }
        while (isActive) {
            try {
                // About 8 miles each way, enough to see a bus leave Preston for Longridge.
                val fresh = BusApi.fetch(apiKey, AreaBox.around(target, 0.12, 0.20))
                previous = buses.associate { it.id to Geo.distanceMetres(it.pos, target) }
                buses = fresh
                updatedAt = LocalTime.now()
                busProblem = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                busProblem = "Can't get the bus information just now. Trying again…"
            }
            delay(REFRESH_MS)
        }
    }

    var confirmStop by remember { mutableStateOf<BusStop?>(null) }
    var recentre by remember { mutableIntStateOf(0) }

    ScreenFrame("Buses", "🚌", onBack, scrollable = false) {
        InfoCard {
            when {
                myStop != null -> {
                    Text(if (homeAtco != null && myStop.atco == homeAtco) "Your stop" else "Nearest stop", style = MaterialTheme.typography.titleMedium)
                    Text(myStop.label, style = MaterialTheme.typography.headlineSmall)
                    here?.let { Text("${Geo.friendlyDistance(Geo.distanceMetres(it, myStop.pos))} from you", style = MaterialTheme.typography.bodyLarge) }
                }
                stopsProblem -> Text("Couldn't load the bus stops. Check the internet is on.", style = MaterialTheme.typography.bodyLarge)
                !access.granted -> BigButton("📍 Let the app see where I am") { access.request() }
                else -> Text("Finding where you are…", style = MaterialTheme.typography.bodyLarge)
            }
        }

        busProblem?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error) }

        val nearby = myStop?.let { s ->
            buses.map { it to Geo.distanceMetres(it.pos, s.pos) }.sortedBy { it.second }.take(3)
        } ?: emptyList()
        if (myStop != null && buses.isNotEmpty() && nearby.isEmpty()) {
            Text("No buses nearby just now.", style = MaterialTheme.typography.bodyLarge)
        }
        nearby.forEach { (bus, dist) -> BusRow(bus, dist, previous[bus.id]) }

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
        ) {
            LiveBusMap(
                buses = buses,
                me = here,
                stops = stopsOnMap,
                myStop = myStop,
                recentre = recentre,
                onStopTapped = { confirmStop = it },
                modifier = Modifier.fillMaxSize(),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton("📍 Show me", Modifier.weight(1f)) { recentre++ }
            if (myStop != null) {
                BigButton("🕑 Times", Modifier.weight(1f), color = Tiles.Bus) {
                    ctx.openUrl("https://bustimes.org/stops/${myStop.atco}")
                }
            }
        }
        updatedAt?.let {
            Text(
                "Buses checked at ${it.format(DateTimeFormatter.ofPattern("h:mm:ss a"))}. Tap a 🚏 to make it your stop.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    confirmStop?.let { s ->
        AlertDialog(
            onDismissRequest = { confirmStop = null },
            title = { Text("Make this your stop?", style = MaterialTheme.typography.headlineSmall) },
            text = { Text(s.label, style = MaterialTheme.typography.titleLarge) },
            confirmButton = {
                BigButton("Yes", Modifier.widthIn(min = 120.dp)) {
                    prefs.homeStopAtco = s.atco
                    homeAtco = s.atco
                    confirmStop = null
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmStop = null }) { Text("No", style = MaterialTheme.typography.labelLarge) }
            },
        )
    }
}

@Composable
private fun BusRow(bus: LiveBus, distance: Double, previousDistance: Double?) {
    val trend = when {
        previousDistance == null -> ""
        distance < previousDistance - 40 -> " · coming closer"
        distance > previousDistance + 40 -> " · going away"
        else -> ""
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            bus.line,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 64.dp)
                .background(Tiles.Bus, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Column {
            Text(bus.destination?.let { "to $it" } ?: "Bus ${bus.line}", style = MaterialTheme.typography.titleMedium)
            Text("${Geo.friendlyDistance(distance)} away$trend", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
