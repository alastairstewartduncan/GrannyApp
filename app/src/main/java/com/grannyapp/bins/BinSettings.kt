package com.grannyapp.bins

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.grannyapp.Prefs
import com.grannyapp.openUrl
import com.grannyapp.ui.InfoCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Family settings section: which bins, and a date each one is collected. Saves as it goes. */
@Composable
fun BinSettings() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var bins by remember { mutableStateOf(Bins.fromJson(prefs.binsJson)) }
    fun save(list: List<Bin>) { bins = list; prefs.binsJson = Bins.toJson(list) }

    Text("Bin days", style = MaterialTheme.typography.headlineSmall)
    Text(
        "Pick a day each bin is collected (look it up on the Ribble Valley council website) and how often. " +
            "She gets a reminder at teatime the evening before. Check around Christmas, when days often change.",
        style = MaterialTheme.typography.bodyMedium,
    )
    TextButton(onClick = { ctx.openUrl("https://www.google.com/search?q=Ribble+Valley+bin+collection+day") }) {
        Text("Find her bin days", style = MaterialTheme.typography.labelLarge)
    }
    bins.forEachIndexed { i, b ->
        InfoCard {
            OutlinedTextField(
                value = b.name,
                onValueChange = { v -> save(bins.toMutableList().also { it[i] = b.copy(name = v) }) },
                label = { Text("Bin name, e.g. Grey bin") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = {
                val d = b.knownDate ?: LocalDate.now()
                DatePickerDialog(ctx, { _, y, m, day ->
                    save(bins.toMutableList().also { it[i] = b.copy(knownDate = LocalDate.of(y, m + 1, day)) })
                }, d.year, d.monthValue - 1, d.dayOfMonth).show()
            }) {
                Text(
                    b.knownDate?.let { "Collected " + it.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)) } ?: "Pick a collection day",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "Every week", 2 to "Every 2 weeks", 0 to "Not used").forEach { (w, label) ->
                    val on = if (w == 0) b.knownDate == null else b.knownDate != null && b.everyWeeks == w
                    OutlinedButton(onClick = {
                        save(bins.toMutableList().also { it[i] = if (w == 0) b.copy(knownDate = null) else b.copy(everyWeeks = w) })
                    }, modifier = Modifier.weight(1f)) { Text((if (on) "✓ " else "") + label, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}
