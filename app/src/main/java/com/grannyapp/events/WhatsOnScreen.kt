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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private sealed interface WhatsOnState {
    data object Loading : WhatsOnState
    data object NoCalendar : WhatsOnState
    data object Failed : WhatsOnState
    data class Loaded(val events: List<CalEvent>, val fromSavedCopy: Boolean) : WhatsOnState
}

private val TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.UK)
private val DAY = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)

fun dayLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    else -> date.format(DAY)
}

fun timeLabel(e: CalEvent): String = if (e.allDay) "All day" else e.start.format(TIME).lowercase(Locale.UK)

@Composable
fun WhatsOnScreen(onBack: () -> Unit, openBuses: () -> Unit) {
    val ctx = LocalContext.current
    val url = remember { Prefs(ctx).calendarUrl }
    var state by remember { mutableStateOf<WhatsOnState>(WhatsOnState.Loading) }

    LaunchedEffect(url) {
        state = if (url.isBlank()) {
            WhatsOnState.NoCalendar
        } else {
            try {
                val result = CalendarRepo.load(ctx, url)
                val events = withContext(Dispatchers.Default) { Ical.upcoming(result.text, LocalDate.now(), 14) }
                WhatsOnState.Loaded(events, result.fromSavedCopy)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                WhatsOnState.Failed
            }
        }
    }

    ScreenFrame("What's on", "📅", onBack) {
        when (val s = state) {
            WhatsOnState.Loading -> Text("Looking at the diary…", style = MaterialTheme.typography.bodyLarge)
            WhatsOnState.NoCalendar -> InfoCard {
                Text("No diary set up yet.", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Family can add one: on the home screen, press and hold \"Family settings\".",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            WhatsOnState.Failed -> Text(
                "Couldn't open the diary. Check the internet is on, then try again.",
                style = MaterialTheme.typography.bodyLarge,
            )
            is WhatsOnState.Loaded -> {
                if (s.fromSavedCopy) {
                    Text("No internet, so this is the last saved diary.", style = MaterialTheme.typography.bodyMedium)
                }
                if (s.events.isEmpty()) {
                    Text("Nothing in the diary for the next two weeks.", style = MaterialTheme.typography.bodyLarge)
                }
                s.events.groupBy { it.start.toLocalDate() }.forEach { (date, events) ->
                    Text(dayLabel(date), style = MaterialTheme.typography.headlineSmall)
                    events.forEach { e -> EventCard(e, openBuses) { ctx.openMapSearch(it) } }
                }
            }
        }
    }
}

@Composable
private fun EventCard(e: CalEvent, openBuses: () -> Unit, openMap: (String) -> Unit) {
    InfoCard {
        Text(timeLabel(e), style = MaterialTheme.typography.titleMedium)
        Text(e.title, style = MaterialTheme.typography.titleLarge)
        e.location?.let { Text("📍 $it", style = MaterialTheme.typography.bodyLarge) }
        e.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 4) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton("🚌 Buses", Modifier.weight(1f), color = Tiles.Bus, onClick = openBuses)
            e.location?.let { loc -> BigButton("🗺 Map", Modifier.weight(1f), onClick = { openMap(loc) }) }
        }
    }
}
