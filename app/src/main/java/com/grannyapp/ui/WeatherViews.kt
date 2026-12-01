package com.grannyapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grannyapp.garden.Light
import com.grannyapp.garden.MowVerdict
import com.grannyapp.weather.Weather
import com.grannyapp.weather.WeatherRepo
import com.grannyapp.weather.WeatherWords
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** Loads the Longridge weather once per screen (it's cached for half an hour). */
@Composable
fun rememberWeather(): State<Weather?> {
    val ctx = LocalContext.current
    val state = remember { mutableStateOf<Weather?>(null) }
    LaunchedEffect(Unit) {
        try {
            state.value = WeatherRepo.load(ctx)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // No internet and nothing saved: screens just leave the weather out.
        }
    }
    return state
}

fun Double.deg(): String = "${roundToInt()}°"

@Composable
fun VerdictCard(v: MowVerdict, title: String = "🌱 Mow the lawn today?", extra: @Composable () -> Unit = {}) {
    val bg = when (v.light) {
        Light.GREEN -> Tiles.Green
        Light.AMBER -> Tiles.Amber
        Light.RED -> Tiles.Red
    }
    val dot = when (v.light) {
        Light.GREEN -> "🟢"
        Light.AMBER -> "🟠"
        Light.RED -> "🔴"
    }
    Surface(color = bg, contentColor = Color.White, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text("$dot ${v.headline}", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(v.detail, style = MaterialTheme.typography.bodyLarge, color = Color.White)
            extra()
        }
    }
}

/** Today's weather in one line, plus the next few days. */
@Composable
fun WeatherStrip(w: Weather, days: Int = 3) {
    val today = LocalDate.now()
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(WeatherWords.emoji(w.nowCode), fontSize = 44.sp)
            Column(Modifier.padding(start = 14.dp)) {
                Text("${w.nowTempC.deg()} · ${WeatherWords.words(w.nowCode)}", style = MaterialTheme.typography.titleLarge)
                w.day(today)?.let { d ->
                    Text(
                        "High ${d.maxC.deg()}, low ${d.minC.deg()}" + if (d.rainChance >= 30) " · ${d.rainChance}% chance of rain" else "",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            w.days.filter { it.date.isAfter(today) }.take(days).forEach { d ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(d.date.format(DateTimeFormatter.ofPattern("EEE", Locale.UK)), style = MaterialTheme.typography.titleMedium)
                    Text(WeatherWords.emoji(d.code), fontSize = 30.sp)
                    Text("${d.maxC.deg()} / ${d.minC.deg()}", style = MaterialTheme.typography.bodyMedium)
                    if (d.minC <= 1.0) Text("❄️ Frost", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
