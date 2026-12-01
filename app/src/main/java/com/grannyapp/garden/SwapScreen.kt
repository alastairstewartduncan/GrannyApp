package com.grannyapp.garden

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.grannyapp.FamilyContact
import com.grannyapp.Prefs
import com.grannyapp.callNumber
import com.grannyapp.safeStart
import com.grannyapp.sendText
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Garden club swap board: what she has spare, what she's after, her garden friends, and swaps done. */
@Composable
fun SwapScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val today = remember { LocalDate.now() }
    var items by remember { mutableStateOf(Swap.fromJson(prefs.swapJson)) }
    var friends by remember { mutableStateOf(prefs.gardenFriends) }
    var log by remember { mutableStateOf(prefs.swapLog) }
    var adding by remember { mutableStateOf<Boolean?>(null) } // true: giving, false: wanted
    var swapping by remember { mutableStateOf<SwapItem?>(null) }
    var addingFriend by remember { mutableStateOf(false) }
    var texting by remember { mutableStateOf(false) }

    fun saveItems(new: List<SwapItem>) { items = new; prefs.swapJson = Swap.toJson(new) }

    ScreenFrame("Swap board", "🌱", onBack) {
        InfoCard {
            Text("💡 Good to share this month", style = MaterialTheme.typography.titleMedium)
            Text(Swap.IDEAS[today.monthValue].orEmpty(), style = MaterialTheme.typography.bodyLarge)
        }

        listOf(true, false).forEach { giving ->
            InfoCard {
                Text(if (giving) "🎁 I have spare" else "🔍 I'm looking for", style = MaterialTheme.typography.titleLarge)
                val mine = items.filter { it.giving == giving }
                if (mine.isEmpty()) {
                    Text(if (giving) "Cuttings, seeds, seedlings or plants to give away." else "Plants or seeds you'd love to have.", style = MaterialTheme.typography.bodyLarge)
                }
                mine.forEach { item ->
                    Text("• ${item.what}" + (if (item.note.isNotBlank()) " (${item.note})" else ""), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { swapping = item }, modifier = Modifier.weight(1f)) {
                            Text(if (giving) "✅ Gone" else "✅ Got it", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(onClick = { saveItems(items - item) }, modifier = Modifier.weight(1f)) {
                            Text("Remove", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                BigButton(if (giving) "➕ Add something I have" else "➕ Add something I'd like", color = Tiles.Garden) { adding = giving }
            }
        }

        BigButton("📤 Share my list (WhatsApp, text, email)", color = Tiles.Family) {
            ctx.safeStart(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, Swap.shareText(items)),
                    "Share my swap list",
                )
            )
        }

        InfoCard {
            Text("👭 Garden friends", style = MaterialTheme.typography.titleLarge)
            if (friends.isEmpty()) Text("Add friends from the garden club to text them your list.", style = MaterialTheme.typography.bodyLarge)
            friends.forEach { f ->
                Text(f.name, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton("💬 Send my list", Modifier.weight(1f), color = Tiles.Family) { ctx.sendText(f.phone, Swap.shareText(items)) }
                    BigButton("📞 Ring", Modifier.weight(1f), color = Tiles.Green) { ctx.callNumber(f.phone, direct = false) }
                }
                TextButton(onClick = { friends = friends - f; prefs.gardenFriends = friends }) {
                    Text("Take ${f.name} off the list", style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (friends.size > 1) {
                BigButton("💬 Send my list to all of them", color = Tiles.Family) { texting = true }
            }
            OutlinedButton(onClick = { addingFriend = true }) { Text("➕ Add a garden friend", style = MaterialTheme.typography.labelLarge) }
        }

        val done = Swap.parseDone(log)
        if (done.isNotEmpty()) {
            InfoCard {
                Text("🤝 Swaps done", style = MaterialTheme.typography.titleLarge)
                done.take(20).forEach { d ->
                    Text(
                        "${d.date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK))}: ${d.what}" + (if (d.who.isNotBlank()) " (${d.who})" else ""),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }

    adding?.let { giving ->
        var what by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adding = null },
            title = { Text(if (giving) "What have you got spare?" else "What are you looking for?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(what, { what = it }, label = { Text("e.g. Fuchsia cuttings") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text("Note (optional), e.g. 3 pots") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (what.isNotBlank()) saveItems(items + SwapItem("s${System.currentTimeMillis()}", giving, what.trim(), note.trim(), today))
                    adding = null
                }) { Text("Add", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = { TextButton(onClick = { adding = null }) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
        )
    }

    swapping?.let { item ->
        var who by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { swapping = null },
            title = { Text(if (item.giving) "Who did it go to?" else "Who gave it to you?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    friends.forEach { f -> OutlinedButton(onClick = { who = f.name }, modifier = Modifier.fillMaxWidth()) { Text((if (who == f.name) "✓ " else "") + f.name, style = MaterialTheme.typography.labelLarge) } }
                    OutlinedTextField(who, { who = it }, label = { Text("Name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val what = (if (item.giving) "Gave " else "Got ") + item.what
                    log = log + Swap.doneLine(Swap.Done(today, who.trim(), what))
                    prefs.swapLog = log
                    saveItems(items - item)
                    swapping = null
                }) { Text("Done", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = { TextButton(onClick = { swapping = null }) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
        )
    }

    if (addingFriend) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addingFriend = false },
            title = { Text("Add a garden friend", style = MaterialTheme.typography.headlineSmall) },
            text = {
                androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        phone, { phone = it }, label = { Text("Mobile number") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (phone.isNotBlank()) {
                        friends = friends + FamilyContact(name.trim().ifBlank { phone.trim() }, phone.trim())
                        prefs.gardenFriends = friends
                    }
                    addingFriend = false
                }) { Text("Add", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = { TextButton(onClick = { addingFriend = false }) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
        )
    }

    if (texting) {
        AlertDialog(
            onDismissRequest = { texting = false },
            title = { Text("Send your list to all ${friends.size} garden friends?", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("Your messages app opens with it ready. Press Send there.", style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = {
                    com.grannyapp.Sms.openForAll(ctx, friends, Swap.shareText(items))
                    texting = false
                }) { Text("Yes", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = { TextButton(onClick = { texting = false }) { Text("No", style = MaterialTheme.typography.labelLarge) } },
        )
    }
}
