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
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import org.json.JSONArray
import org.json.JSONObject

data class Counter(val name: String, val count: Int)

private fun load(prefs: Prefs): List<Counter> = try {
    val a = JSONArray(prefs.rowCountersJson)
    (0 until a.length()).map { a.getJSONObject(it).let { o -> Counter(o.optString("name"), o.optInt("count")) } }
} catch (e: Exception) {
    emptyList()
}

private fun save(prefs: Prefs, list: List<Counter>) {
    val a = JSONArray()
    list.forEach { a.put(JSONObject().put("name", it.name).put("count", it.count)) }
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

    fun update(c: Counter) {
        counters = counters.toMutableList().also { it[current] = c }
        save(prefs, counters)
    }

    val c = counters[current.coerceIn(0, counters.lastIndex)]

    ScreenFrame("Row counter", "🔢", onBack) {
        if (counters.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                counters.forEachIndexed { i, k ->
                    if (i == current) BigButton(k.name, Modifier.weight(1f), color = Tiles.Photos) {}
                    else OutlinedButton(onClick = { current = i }, modifier = Modifier.weight(1f).heightIn(min = 64.dp)) {
                        Text(k.name, style = MaterialTheme.typography.labelLarge, maxLines = 2)
                    }
                }
            }
        } else {
            Text(c.name, style = MaterialTheme.typography.headlineSmall)
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Row", style = MaterialTheme.typography.titleLarge)
            Text("${c.count}", fontSize = 120.sp, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
        }
        BigButton("➕  Add a row", Modifier.heightIn(min = 140.dp), color = Tiles.Photos) { update(c.copy(count = c.count + 1)) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton("➖ Take one off", Modifier.weight(1f)) { if (c.count > 0) update(c.copy(count = c.count - 1)) }
            BigButton("↺ Start again", Modifier.weight(1f), color = Tiles.Red) { confirmReset = true }
        }
        if (counters.size < 3) {
            OutlinedButton(onClick = { naming = true }) { Text("➕ New project", style = MaterialTheme.typography.labelLarge) }
        }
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
                    counters = counters + Counter(name.trim().ifBlank { "Project ${counters.size + 1}" }, 0)
                    save(prefs, counters)
                    current = counters.lastIndex
                    naming = false
                }) { Text("Add", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = { TextButton(onClick = { naming = false }) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
        )
    }
}
