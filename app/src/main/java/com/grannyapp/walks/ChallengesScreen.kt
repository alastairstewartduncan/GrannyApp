package com.grannyapp.walks

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.grannyapp.Prefs
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Seasonal walk challenges ("find the first bluebells") and a gentle daily step goal. */
@Composable
fun ChallengesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val today = remember { LocalDate.now() }
    var found by remember { mutableStateOf(prefs.challengesFound) }
    val foundThisYear = Challenges.found(found, today.year)

    ScreenFrame("Walk challenges", "🔎", onBack) {
        StepsCard()

        Text("🌿 Things to find this season", style = MaterialTheme.typography.headlineSmall)
        Challenges.open(today).forEach { c ->
            val when_ = foundThisYear[c.id]
            InfoCard {
                Text("${c.emoji} ${c.title}", style = MaterialTheme.typography.titleLarge)
                Text(c.tip, style = MaterialTheme.typography.bodyLarge)
                if (when_ != null) {
                    Text("✅ Found on ${when_.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK))}", style = MaterialTheme.typography.titleMedium)
                    if (when_ == today) {
                        OutlinedButton(onClick = {
                            found = found.filterNot { it == Challenges.line(today, c.id) }
                            prefs.challengesFound = found
                        }) { Text("Oops, not yet", style = MaterialTheme.typography.labelLarge) }
                    }
                } else {
                    BigButton("🎉 Found it!", color = Tiles.Walks) {
                        found = found + Challenges.line(today, c.id)
                        prefs.challengesFound = found
                    }
                }
            }
        }

        val done = SEASONAL_CHALLENGES.filter { it.id in foundThisYear }
        InfoCard {
            Text("🏅 Found so far in ${today.year}: ${done.size} of ${SEASONAL_CHALLENGES.size}", style = MaterialTheme.typography.titleLarge)
            done.sortedBy { foundThisYear[it.id] }.forEach { c ->
                Text("${c.emoji} ${c.title.removePrefix("Find ").removePrefix("See ").removePrefix("Spot ").removePrefix("Hear ")}: " +
                    foundThisYear[c.id]!!.format(DateTimeFormatter.ofPattern("d MMM", Locale.UK)), style = MaterialTheme.typography.bodyLarge)
            }
            val upcoming = SEASONAL_CHALLENGES.firstOrNull { c -> c.id !in foundThisYear && (today.monthValue % 12 + 1) in c.months && today.monthValue !in c.months }
            upcoming?.let { Text("Coming next month: ${it.emoji} ${it.title.lowercase()}", style = MaterialTheme.typography.bodyLarge) }
        }
    }
}

/** Today's steps against her gentle goal, if the phone can count steps. */
@Composable
fun StepsCard() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    if (!remember { Steps.hasSensor(ctx) }) return
    var allowed by remember { mutableStateOf(Steps.allowed(ctx)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    val steps by rememberStepsToday(allowed)
    val goal = prefs.stepGoal
    InfoCard {
        Text("👣 Today's steps", style = MaterialTheme.typography.titleLarge)
        if (!allowed && Build.VERSION.SDK_INT >= 29) {
            Text("The phone can count your steps as you walk.", style = MaterialTheme.typography.bodyLarge)
            BigButton("Count my steps", color = Tiles.Walks) { ask.launch(Manifest.permission.ACTIVITY_RECOGNITION) }
            return@InfoCard
        }
        val n = steps ?: 0
        Text("About ${"%,d".format(n)} of $goal", style = MaterialTheme.typography.headlineSmall)
        LinearProgressIndicator(
            progress = { (n.toFloat() / goal).coerceIn(0f, 1f) },
            color = Tiles.Walks,
            modifier = Modifier.fillMaxWidth().height(16.dp),
        )
        Text(StepMath.cheer(n, goal), style = MaterialTheme.typography.titleMedium)
        val days = StepMath.daysMetGoal(prefs.stepHistory, goal, LocalDate.now())
        if (days > 0) Text("You reached your goal on $days of the last 7 days.", style = MaterialTheme.typography.bodyLarge)
        if (prefs.stepHistory.size <= 1) Text("Counting starts today, so today's number may be a bit low.", style = MaterialTheme.typography.bodyMedium)
    }
}
