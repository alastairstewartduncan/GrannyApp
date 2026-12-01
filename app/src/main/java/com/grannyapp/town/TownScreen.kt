package com.grannyapp.town

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.grannyapp.Net
import com.grannyapp.Prefs
import com.grannyapp.openUrl
import com.grannyapp.rememberSpeaker
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object NewsRepo {
    /** Latest news, saved so it still shows without the internet. */
    suspend fun load(ctx: Context): List<NewsItem> = withContext(Dispatchers.IO) {
        val file = File(ctx.filesDir, "news.xml")
        val fresh = runCatching { Net.getText(News.URL) }.getOrNull()
        if (fresh != null) file.writeText(fresh)
        val text = fresh ?: file.takeIf { it.exists() }?.readText() ?: return@withContext emptyList()
        runCatching { News.parse(text) }.getOrDefault(emptyList())
    }
}

/** Longridge news headlines and the town's regular market days. */
@Composable
fun TownScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val speaker = rememberSpeaker()
    var news by remember { mutableStateOf<List<NewsItem>?>(null) }
    LaunchedEffect(Unit) { news = NewsRepo.load(ctx).take(15) }
    val days = remember { TownDays.parse(prefs.townDaysText) }
    val today = LocalDate.now().dayOfWeek

    ScreenFrame("Longridge news", "📰", onBack) {
        if (days.isNotEmpty()) {
            InfoCard {
                Text("🛒 In town each week", style = MaterialTheme.typography.titleLarge)
                DayOfWeek.values().forEach { d ->
                    TownDays.on(days, d).forEach { t ->
                        val name = d.getDisplayName(TextStyle.FULL, Locale.UK)
                        Text(
                            (if (d == today) "👉 Today, $name" else name) + ": ${t.what}",
                            style = if (d == today) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
        when (val list = news) {
            null -> Text("Getting the news…", style = MaterialTheme.typography.bodyLarge)
            else -> {
                if (list.isEmpty()) Text("Couldn't get the news just now.", style = MaterialTheme.typography.bodyLarge)
                else BigButton(if (speaker.speaking) "⏹ Stop" else "🔊 Read me the headlines", color = Tiles.Blue) {
                    if (speaker.speaking) speaker.stop()
                    else speaker.speak("Here's the Longridge news. " + list.take(6).joinToString(" ") { it.title.trimEnd('.') + "." })
                }
                list.forEach { n ->
                    InfoCard(Modifier.clickable { ctx.openUrl(n.link) }) {
                        Text(n.title, style = MaterialTheme.typography.titleMedium)
                        val when_ = n.published?.withZoneSameInstant(ZoneId.systemDefault())?.format(DateTimeFormatter.ofPattern("d MMMM", Locale.UK))
                        Text(listOfNotNull(n.source.ifBlank { null }, when_).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        Text("Tap a story to read it all.", style = MaterialTheme.typography.bodyMedium)
    }
}

/** For Today and "Read it to me": what's on in town today. */
fun townToday(prefs: Prefs, date: LocalDate = LocalDate.now()): List<String> =
    TownDays.on(TownDays.parse(prefs.townDaysText), date.dayOfWeek).map { it.what }

