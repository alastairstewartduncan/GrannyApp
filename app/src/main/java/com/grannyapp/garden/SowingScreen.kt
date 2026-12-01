package com.grannyapp.garden

import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import com.grannyapp.Prefs
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** What to sow and plant this month, and her own list of what she's planted. */
@Composable
fun SowingScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val today = LocalDate.now()
    var month by remember { mutableStateOf(today.month) }
    var log by remember { mutableStateOf(prefs.plantedLog.mapNotNull { Planted.parse(it) }) }
    var planting by remember { mutableStateOf<String?>(null) }

    fun add(p: Planted) {
        log = log + p
        prefs.plantedLog = log.map { it.encode() }
        Toast.makeText(ctx, "Added to your planting list.", Toast.LENGTH_SHORT).show()
    }

    ScreenFrame("Sow and plant", "🌱", onBack) {
        Text("In ${month.getDisplayName(TextStyle.FULL, Locale.UK)}", style = MaterialTheme.typography.headlineSmall)
        SOWING[month].orEmpty().forEach { s ->
            InfoCard {
                Text("${s.emoji} ${s.name}", style = MaterialTheme.typography.titleLarge)
                Text(s.how, style = MaterialTheme.typography.bodyLarge)
                if (month == today.month) BigButton("🌱 I've planted this", color = Tiles.Garden) { planting = s.name }
            }
        }
        if (month == today.month) {
            BigButton("👀 What's next month?", color = Tiles.Blue) { month = month.plus(1) }
        } else {
            BigButton("◀ Back to this month", color = Tiles.Blue) { month = today.month }
        }
        BigButton("➕ I planted something else", color = Tiles.Garden) { planting = "" }

        Text("What I've planted", style = MaterialTheme.typography.headlineSmall)
        if (log.isEmpty()) Text("Nothing yet. Tap \"I've planted this\" to keep a list.", style = MaterialTheme.typography.bodyLarge)
        log.sortedByDescending { it.date }.take(40).forEach { p ->
            InfoCard {
                Text("🌱 ${p.name}", style = MaterialTheme.typography.titleLarge)
                val weeks = java.time.temporal.ChronoUnit.WEEKS.between(p.date, today)
                Text(
                    p.date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)) +
                        if (weeks >= 1) " ($weeks week${if (weeks == 1L) "" else "s"} ago)" else "",
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (p.note.isNotBlank()) Text(p.note, style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = {
                    log = log - p
                    prefs.plantedLog = log.map { it.encode() }
                }) { Text("Remove", style = MaterialTheme.typography.labelLarge) }
            }
        }
    }

    planting?.let { initial ->
        var name by remember(initial) { mutableStateOf(initial) }
        var note by remember(initial) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { planting = null },
            title = { Text("What did you plant?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                androidx.compose.foundation.layout.Column {
                    OutlinedTextField(name, { name = it }, label = { Text("What") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text("Where, e.g. front border") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) add(Planted(today, name.trim(), note.trim()))
                    planting = null
                }) { Text("Save", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = { TextButton(onClick = { planting = null }) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
        )
    }
}
