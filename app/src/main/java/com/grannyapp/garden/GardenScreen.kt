package com.grannyapp.garden

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.grannyapp.Prefs
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import com.grannyapp.ui.VerdictCard
import com.grannyapp.ui.WeatherStrip
import com.grannyapp.ui.rememberWeather
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Mowing history, worked out from the dates she tapped "I mowed today". */
data class MowStats(val last: LocalDate?, val thisYear: Int)

fun mowStats(dates: Set<String>, today: LocalDate): MowStats {
    val parsed = dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
    return MowStats(parsed.maxOrNull(), parsed.count { it.year == today.year })
}

fun daysAgo(d: LocalDate, today: LocalDate): String = when (val n = ChronoUnit.DAYS.between(d, today)) {
    0L -> "today"
    1L -> "yesterday"
    else -> "$n days ago"
}

@Composable
fun GardenScreen(
    onBack: () -> Unit, openPhotos: () -> Unit, openSowing: () -> Unit = {}, openIdentify: () -> Unit = {},
    openLawnHealth: () -> Unit = {}, openVisitors: () -> Unit = {}, openSwap: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val today = remember { LocalDate.now() }
    val month = today.month
    val monthName = month.getDisplayName(TextStyle.FULL, Locale.UK)
    val weather by rememberWeather()
    var mowDates by remember { mutableStateOf(prefs.mowDates) }
    var done by remember { mutableStateOf(prefs.gardenJobsDone) }
    var showYear by remember { mutableStateOf(false) }
    val stats = mowStats(mowDates, today)

    ScreenFrame("Garden", "🌷", onBack) {
        val w = weather
        if (w != null) {
            VerdictCard(LawnAdvisor.verdict(w, LocalDateTime.now(), stats.last)) {
                if (stats.last != today) {
                    BigButton("✅ I mowed today", color = Color(0x33000000)) {
                        mowDates = mowDates + today.toString()
                        prefs.mowDates = mowDates
                    }
                } else {
                    Text("✅ Mowed today. Well done!", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
            }
        } else {
            InfoCard { Text("Getting the weather for the lawn…", style = MaterialTheme.typography.bodyLarge) }
        }
        InfoCard {
            Text(
                stats.last?.let { "Last mowed ${daysAgo(it, today)}" } ?: "No mows recorded yet",
                style = MaterialTheme.typography.titleLarge,
            )
            Text("${stats.thisYear} mows so far this year", style = MaterialTheme.typography.bodyLarge)
            if (stats.last == today) {
                OutlinedButton(onClick = {
                    mowDates = mowDates - today.toString()
                    prefs.mowDates = mowDates
                }) { Text("Oops, I didn't mow today", style = MaterialTheme.typography.labelLarge) }
            }
        }

        w?.let { WeatherStrip(it) }

        BigButton("📷 Lawn health log", color = Tiles.Garden, onClick = openLawnHealth)

        val lawn = LAWN_YEAR.first { it.month == month }
        InfoCard {
            Text("🌱 The lawn in $monthName", style = MaterialTheme.typography.titleLarge)
            Text("Mowing: ${lawn.mowing}", style = MaterialTheme.typography.titleMedium)
            lawn.jobs.forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge) }
        }
        BigButton(if (showYear) "Hide the lawn year" else "📅 The lawn year, month by month", color = Tiles.Garden) { showYear = !showYear }
        if (showYear) {
            LAWN_YEAR.forEach { m ->
                InfoCard {
                    Text(m.month.getDisplayName(TextStyle.FULL, Locale.UK), style = MaterialTheme.typography.titleLarge)
                    Text("Mowing: ${m.mowing}", style = MaterialTheme.typography.titleMedium)
                    m.jobs.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }

        InfoCard {
            Text("🧤 Garden jobs for $monthName", style = MaterialTheme.typography.titleLarge)
            GARDEN_JOBS[month].orEmpty().forEach { job ->
                val key = "${today.year}:${job.id}"
                val ticked = key in done
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            done = if (ticked) done - key else done + key
                            prefs.gardenJobsDone = done
                        }
                        .padding(vertical = 4.dp),
                ) {
                    Checkbox(
                        checked = ticked,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(checkedColor = Tiles.Garden),
                    )
                    Text(
                        job.text,
                        style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (ticked) TextDecoration.LineThrough else null,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            val total = GARDEN_JOBS[month].orEmpty().size
            val count = GARDEN_JOBS[month].orEmpty().count { "${today.year}:${it.id}" in done }
            if (total > 0 && count == total) Text("🎉 All done for $monthName!", style = MaterialTheme.typography.titleMedium)
        }

        BigButton("🌱 What to sow and plant", color = Tiles.Garden, onClick = openSowing)
        BigButton("🐦 Garden visitors: who came to tea?", color = Tiles.Walks, onClick = openVisitors)
        BigButton("🤝 Garden club swap board", color = Tiles.Amber, onClick = openSwap)
        BigButton("🔍 What's this plant or bird?", color = Tiles.Green, onClick = openIdentify)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton("📷 My garden photos", Modifier.weight(1f), color = Tiles.Photos, onClick = openPhotos)
        }
    }
}
