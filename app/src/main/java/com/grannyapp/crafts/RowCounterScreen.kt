package com.grannyapp.crafts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grannyapp.Prefs
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import org.json.JSONArray
import org.json.JSONObject

/** A craft project: its row count, a note (pattern, wool, needle size) and whether it's finished. */
data class Counter(val name: String, val count: Int, val note: String = "", val finished: String = "")

private fun load(prefs: Prefs): List<Counter> = try {
    val a = JSONArray(prefs.rowCountersJson)
    (0 until a.length()).map { a.getJSONObject(it).let { o -> Counter(o.optString("name"), o.optInt("count"), o.optString("note"), o.optString("finished")) } }
} catch (e: Exception) {
    emptyList()
}

private fun save(prefs: Prefs, list: List<Counter>) {
    val a = JSONArray()
    list.forEach { a.put(JSONObject().put("name", it.name).put("count", it.count).put("note", it.note).put("finished", it.finished)) }
    prefs.rowCountersJson = a.toString()
}

/** A big row counter for knitting and crochet. The screen stays on while it's open. */
@Composable
fun RowCounterScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var counters by remember { mutableStateOf(load(prefs).ifEmpty { listOf(Counter("My project", 0)) }) }
    var current by remember { mutableIntStateOf(0) }
    var naming by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }


    // Always one project on the go: a fresh one appears when the last is finished.
    val list = if (counters.none { it.finished.isBlank() }) counters + Counter("My project", 0) else counters
    val idx = if (current in list.indices && list[current].finished.isBlank()) current else list.indexOfFirst { it.finished.isBlank() }
    val c = list[idx]
    fun update(changed: Counter) {
        counters = list.toMutableList().also { it[idx] = changed }
        current = idx
        save(prefs, counters)
    }
    var editingNote by remember { mutableStateOf(false) }
    var confirmFinish by remember { mutableStateOf(false) }

    ScreenFrame("My crafts", "🧶", onBack) {
        Text(c.name, style = MaterialTheme.typography.headlineSmall)
        if (c.note.isNotBlank()) Text("📝 ${c.note}", style = MaterialTheme.typography.bodyLarge)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Row", style = MaterialTheme.typography.titleLarge)
            Text("${c.count}", fontSize = 120.sp, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
        }
        BigButton("➕  Add a row", Modifier.heightIn(min = 140.dp), color = Tiles.Photos) { update(c.copy(count = c.count + 1)) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton("➖ Take one off", Modifier.weight(1f)) { if (c.count > 0) update(c.copy(count = c.count - 1)) }
            BigButton("↺ Start again", Modifier.weight(1f), color = Tiles.Red) { confirmReset = true }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { editingNote = true }, modifier = Modifier.weight(1f).heightIn(min = 64.dp)) {
                Text("📝 Notes", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(onClick = { confirmFinish = true }, modifier = Modifier.weight(1f).heightIn(min = 64.dp)) {
                Text("🎉 Finished!", style = MaterialTheme.typography.labelLarge)
            }
        }

        Text("My projects", style = MaterialTheme.typography.headlineSmall)
        list.forEachIndexed { i, k ->
            if (k.finished.isBlank() && i != idx) {
                InfoCard {
                    Text("🧶 ${k.name}", style = MaterialTheme.typography.titleLarge)
                    Text("Row ${k.count}" + if (k.note.isNotBlank()) " · ${k.note}" else "", style = MaterialTheme.typography.bodyLarge)
                    BigButton("Work on this one", color = Tiles.Photos) { current = i }
                }
            }
        }
        BigButton("➕ Start a new project", color = Tiles.Photos) { naming = true }
        val done = list.filter { it.finished.isNotBlank() }
        if (done.isNotEmpty()) {
            Text("Finished 🎉", style = MaterialTheme.typography.headlineSmall)
            done.reversed().forEach { k -> Text("✅ ${k.name} (${k.finished})", style = MaterialTheme.typography.bodyLarge) }
        }
    }

    if (editingNote) {
        var note by remember { mutableStateOf(c.note) }
        AlertDialog(
            onDismissRequest = { editingNote = false },
            title = { Text("Notes for ${c.name}", style = MaterialTheme.typography.headlineSmall) },
            text = { OutlinedTextField(value = note, onValueChange = { note = it }, minLines = 3, label = { Text("Pattern, wool, needle size…") }) },
            confirmButton = { TextButton(onClick = { update(c.copy(note = note.trim())); editingNote = false }) { Text("Save", style = MaterialTheme.typography.labelLarge) } },
            dismissButton = { TextButton(onClick = { editingNote = false }) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
        )
    }

    if (confirmFinish) {
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Is ${c.name} finished?", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("Well done! Why not take a photo of it for your crafts album.", style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = {
                    update(c.copy(finished = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.UK))))
                    confirmFinish = false
                }) { Text("Yes, finished", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Not yet", style = MaterialTheme.typography.labelLarge) } },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Start the count again?", style = MaterialTheme.typography.headlineSmall) },
            confirmButton = { TextButton(onClick = { update(c.copy(count = 0)); confirmReset = false }) { Text("Yes, back to 0", style = MaterialTheme.typography.labelLarge) } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("No", style = MaterialTheme.typography.labelLarge) } },
        )
    }

    if (naming) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { naming = false },
            title = { Text("What are you making?", style = MaterialTheme.typography.headlineSmall) },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("e.g. Blue scarf") }) },
            confirmButton = {
                TextButton(onClick = {
                    counters = list + Counter(name.trim().ifBlank { "Project ${list.size + 1}" }, 0)
                    save(prefs, counters)
                    current = counters.lastIndex
                    naming = false
                }) { Text("Add", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = { TextButton(onClick = { naming = false }) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
        )
    }
}
