package com.grannyapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.grannyapp.events.CalEvent
import com.grannyapp.events.Diary
import com.grannyapp.events.LeaveBy
import com.grannyapp.events.LeaveByWorker
import com.grannyapp.events.clockLabel
import com.grannyapp.events.timeLabel
import com.grannyapp.garden.GARDEN_JOBS
import com.grannyapp.garden.LawnAdvisor
import com.grannyapp.garden.Light
import com.grannyapp.garden.mowStats
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.Tiles
import com.grannyapp.ui.deg
import com.grannyapp.ui.rememberWeather
import com.grannyapp.weather.WeatherWords
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val now = remember { LocalDateTime.now() }
    val greeting = when (now.hour) {
        in 0..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }

    // Ask once for permission to show the evening-before reminders.
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && !prefs.askedForNotifications &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            prefs.askedForNotifications = true
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(greeting, style = MaterialTheme.typography.displaySmall)
        Text(
            now.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)),
            style = MaterialTheme.typography.titleLarge,
        )
        TodayCard(go)
        HomeTile("🚌", "Buses", "Where is my bus?", Tiles.Bus) { go(Screen.Bus) }
        HomeTile("📅", "What's on", "Groups and meetings", Tiles.WhatsOn) { go(Screen.WhatsOn) }
        HomeTile("🌷", "Garden", "Lawn, jobs and weather", Tiles.Garden) { go(Screen.Garden) }
        HomeTile("🥾", "Walks", "Walks and check-in", Tiles.Walks) { go(Screen.Walks) }
        HomeTile("📞", "Family", "Call or text", Tiles.Family) { go(Screen.Family) }
        HomeTile("🧶", "My crafts", "Photos and row counter", Tiles.Photos) { go(Screen.Photos) }
        Spacer(Modifier.heightIn(min = 24.dp))
        // Tucked away so it isn't pressed by accident: press and hold to open.
        Text(
            "Family settings (press and hold)",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF666666),
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures(onLongPress = { go(Screen.Settings) }) }
                .padding(12.dp),
        )
    }
}

/** The "Today" summary: weather, what's on with leave-by times, the lawn and a garden job. */
@Composable
private fun TodayCard(go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val weather by rememberWeather()
    var events by remember { mutableStateOf<List<CalEvent>?>(null) }
    LaunchedEffect(Unit) {
        val r = Diary.upcoming(ctx, LocalDate.now(), 2)
        events = r.events.filter { it.start.toLocalDate() == LocalDate.now() }
        LeaveByWorker.schedule(ctx, r.events, prefs.travelMinutes)
    }
    val today = LocalDate.now()

    InfoCard {
        Text("Today", style = MaterialTheme.typography.headlineSmall)
        weather?.let { w ->
            val d = w.day(today)
            Text(
                "${WeatherWords.emoji(w.nowCode)} ${w.nowTempC.deg()} ${WeatherWords.words(w.nowCode).lowercase()}" +
                    (d?.let { ", high of ${it.maxC.deg()}" } ?: ""),
                style = MaterialTheme.typography.titleLarge,
            )
            if (d != null && d.rainChance >= 50) Text("☂️ Take a brolly: ${d.rainChance}% chance of rain", style = MaterialTheme.typography.bodyLarge)
        }
        when (val list = events) {
            null -> Unit
            else -> if (list.isEmpty()) {
                Text("📅 Nothing in the diary today.", style = MaterialTheme.typography.bodyLarge)
            } else list.forEach { e ->
                Column(Modifier.clickable { go(Screen.WhatsOn) }) {
                    Text("📅 ${timeLabel(e)}: ${e.title}", style = MaterialTheme.typography.titleMedium)
                    LeaveBy.time(e, prefs.travelMinutes)?.takeIf { it.isAfter(LocalDateTime.now()) }?.let { leave ->
                        Text("Leave by ${clockLabel(leave)}", style = MaterialTheme.typography.bodyLarge)
                        LeaveBy.busPassWarning(leave)?.let { Text("🎫 $it", style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
        }
        weather?.let { w ->
            val v = LawnAdvisor.verdict(w, LocalDateTime.now(), mowStats(prefs.mowDates, today).last)
            val dot = when (v.light) { Light.GREEN -> "🟢"; Light.AMBER -> "🟠"; Light.RED -> "🔴" }
            Text(
                "🌱 Lawn: $dot ${v.headline}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.clickable { go(Screen.Garden) },
            )
        }
        GARDEN_JOBS[today.month].orEmpty().firstOrNull { "${today.year}:${it.id}" !in prefs.gardenJobsDone }?.let { job ->
            Text(
                "🧤 Garden job: ${job.text}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.clickable { go(Screen.Garden) },
            )
        }
    }
}

@Composable
private fun HomeTile(emoji: String, title: String, subtitle: String, color: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = color,
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 48.sp)
            Spacer(Modifier.width(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White)
            }
        }
    }
}
