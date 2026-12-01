package com.grannyapp.garden

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grannyapp.Prefs
import com.grannyapp.rememberSpeaker
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Garden visitor tally: tap a bird or animal each time she spots one, and see who came to tea this year. */
@Composable
fun VisitorsScreen(onBack: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val today = remember { LocalDate.now() }
    val speaker = rememberSpeaker()
    var lines by remember { mutableStateOf(prefs.visitorLog) }
    var showYear by remember { mutableStateOf(false) }
    val log = Visitors.parse(lines)
    val todayCounts = Visitors.countOn(log, today)
    val summary = Visitors.summary(log, today.year)

    fun save(new: List<String>) { lines = new; prefs.visitorLog = new }

    ScreenFrame("Garden visitors", "🐦", onBack) {
        Text("Tap who you've seen in the garden today.", style = MaterialTheme.typography.titleMedium)
        val todayTotal = todayCounts.values.sum()
        if (todayTotal > 0) {
            Text(
                "Today: " + todayCounts.entries.sortedByDescending { it.value }
                    .joinToString(", ") { (id, n) -> "${Visitors.byId(id)?.name ?: id}${if (n > 1) " ×$n" else ""}" },
                style = MaterialTheme.typography.bodyLarge,
            )
            OutlinedButton(onClick = {
                val i = lines.indexOfLast { it.startsWith("$today|") }
                if (i >= 0) save(lines.filterIndexed { j, _ -> j != i })
            }) { Text("↩ Undo the last tap", style = MaterialTheme.typography.labelLarge) }
        }

        GARDEN_VISITORS.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { v ->
                    val n = todayCounts[v.id] ?: 0
                    Surface(
                        onClick = { save(lines + Visitors.line(today, v.id)) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (n > 0) Tiles.Green else Tiles.Garden,
                        contentColor = Color.White,
                        modifier = Modifier.weight(1f).heightIn(min = 96.dp),
                    ) {
                        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(v.emoji, fontSize = 34.sp)
                            Text(v.name, style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center)
                            if (n > 0) Text("Seen $n today", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        InfoCard {
            Text("☕ Who came to tea in ${today.year}", style = MaterialTheme.typography.titleLarge)
            if (summary.total == 0) {
                Text("Nobody logged yet this year.", style = MaterialTheme.typography.bodyLarge)
            } else {
                Text("${summary.total} visits from ${summary.ranking.size} kinds of visitor", style = MaterialTheme.typography.titleMedium)
                summary.ranking.take(if (showYear) 100 else 5).forEachIndexed { i, (v, n) ->
                    val medal = when (i) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${v.emoji}" }
                    val first = summary.firstSeen[v.id]?.format(DateTimeFormatter.ofPattern("d MMM", Locale.UK))
                    Text("$medal ${v.name}: $n (first seen $first)", style = MaterialTheme.typography.bodyLarge)
                }
                if (summary.ranking.size > 5) {
                    OutlinedButton(onClick = { showYear = !showYear }) {
                        Text(if (showYear) "Show fewer" else "Show everyone", style = MaterialTheme.typography.labelLarge)
                    }
                }
                summary.busiestMonth?.let {
                    Text("Busiest month: ${it.getDisplayName(TextStyle.FULL, Locale.UK)}", style = MaterialTheme.typography.bodyLarge)
                }
                if (summary.newThisYear.isNotEmpty() && summary.hadEarlierYears) {
                    Text("✨ New this year: " + summary.newThisYear.joinToString(", ") { it.name }, style = MaterialTheme.typography.bodyLarge)
                }
            }
            BigButton(if (speaker.speaking) "⏹ Stop" else "🔊 Read it to me", color = Tiles.Blue) {
                if (speaker.speaking) speaker.stop() else speaker.speak(Visitors.speech(summary))
            }
        }
        if (log.any { it.date.year == today.year - 1 }) {
            val last = Visitors.summary(log, today.year - 1)
            InfoCard {
                Text("Last year (${last.year})", style = MaterialTheme.typography.titleLarge)
                Text("${last.total} visits. Top guest: ${last.ranking.firstOrNull()?.first?.name ?: "nobody"}", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
