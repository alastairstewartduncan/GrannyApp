package com.grannyapp.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.grannyapp.Prefs
import com.grannyapp.openMapSearch
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.UK)
private val DAY = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)

fun dayLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    else -> date.format(DAY)
}

fun timeLabel(e: CalEvent): String = if (e.allDay) "All day" else e.start.format(TIME).lowercase(Locale.UK)

fun clockLabel(t: java.time.LocalDateTime): String = t.format(TIME).lowercase(Locale.UK)

@Composable
fun WhatsOnScreen(onBack: () -> Unit, openBuses: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var result by remember { mutableStateOf<Diary.Result?>(null) }

    LaunchedEffect(Unit) {
        val r = Diary.upcoming(ctx, LocalDate.now(), 14)
        result = r
        LeaveByWorker.schedule(ctx, r.events, prefs.travelMinutes)
    }

    ScreenFrame("What's on", "📅", onBack) {
        val r = result
        when {
            r == null -> Text("Looking at the diary…", style = MaterialTheme.typography.bodyLarge)
            prefs.calendarUrl.isBlank() && prefs.u3aGroups.isEmpty() -> InfoCard {
                Text("No diary set up yet.", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Family can add one: on the home screen, press and hold \"Family settings\".",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            else -> {
                if (r.calendarProblem) {
                    Text("Couldn't open the family calendar. Check the internet is on.", style = MaterialTheme.typography.bodyMedium)
                } else if (r.fromSavedCopy) {
                    Text("No internet, so this is the last saved diary.", style = MaterialTheme.typography.bodyMedium)
                }
                if (r.events.isEmpty()) {
                    Text("Nothing in the diary for the next two weeks.", style = MaterialTheme.typography.bodyLarge)
                }
                r.events.groupBy { it.start.toLocalDate() }.forEach { (date, events) ->
                    Text(dayLabel(date), style = MaterialTheme.typography.headlineSmall)
                    events.forEach { e -> EventCard(e, prefs.travelMinutes, openBuses) { ctx.openMapSearch(it) } }
                }
            }
        }
    }
}

@Composable
fun EventCard(e: CalEvent, travelMinutes: Int, openBuses: () -> Unit, openMap: (String) -> Unit) {
    InfoCard {
        Text(timeLabel(e), style = MaterialTheme.typography.titleMedium)
        Text(e.title, style = MaterialTheme.typography.titleLarge)
        e.location?.let { Text("📍 $it", style = MaterialTheme.typography.bodyLarge) }
        LeaveBy.time(e, travelMinutes)?.let { leave ->
            Text("🚶 Leave by ${clockLabel(leave)}", style = MaterialTheme.typography.titleMedium)
            LeaveBy.busPassWarning(leave)?.let { Text("🎫 $it", style = MaterialTheme.typography.bodyMedium) }
        }
        e.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 4) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton("🚌 Buses", Modifier.weight(1f), color = Tiles.Bus, onClick = openBuses)
            e.location?.let { loc -> BigButton("🗺 Map", Modifier.weight(1f), onClick = { openMap(loc) }) }
        }
    }
}
