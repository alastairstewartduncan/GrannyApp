package com.grannyapp.recipes

import android.app.Activity
import android.content.Intent
import android.provider.AlarmClock
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grannyapp.Prefs
import com.grannyapp.rememberSpeaker
import com.grannyapp.safeStart
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles

/** Recipe box: favourite bakes and jams, with big step-by-step cooking and Read it to me. */
@Composable
fun RecipeBoxScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var own by remember { mutableStateOf(Recipes.fromJson(prefs.recipesJson)) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    val all = own + BUILT_IN_RECIPES

    if (adding) {
        BackHandler { adding = false }
        AddRecipe(onDone = { r ->
            if (r != null) {
                own = own + r
                prefs.recipesJson = Recipes.toJson(own)
            }
            adding = false
        })
        return
    }
    all.firstOrNull { it.id == openId }?.let { r ->
        BackHandler { openId = null }
        RecipeView(r, onBack = { openId = null }, onDelete = if (r.builtIn) null else {
            {
                own = own.filter { it.id != r.id }
                prefs.recipesJson = Recipes.toJson(own)
                openId = null
            }
        })
        return
    }

    ScreenFrame("Recipe box", "🍰", onBack) {
        all.forEach { r ->
            BigButton("${r.emoji} ${r.title}", color = Tiles.Amber) { openId = r.id }
        }
        OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) {
            Text("➕ Add a recipe", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun RecipeView(r: Recipe, onBack: () -> Unit, onDelete: (() -> Unit)?) {
    val ctx = LocalContext.current
    val speaker = rememberSpeaker()
    var step by rememberSaveable(r.id) { mutableStateOf(-1) } // -1 is the ingredients page
    var ticked by rememberSaveable(r.id) { mutableStateOf(setOf<Int>()) }
    var autoRead by rememberSaveable { mutableStateOf(true) }
    var confirmDelete by remember { mutableStateOf(false) }

    // Keep the screen on while she's cooking.
    DisposableEffect(Unit) {
        val w = (ctx as? Activity)?.window
        w?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { w?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    LaunchedEffect(step) {
        if (step >= 0 && autoRead) speaker.speak("Step ${step + 1}. ${r.steps[step]}")
    }

    if (step >= 0) {
        BackHandler { step -= 1 }
        ScreenFrame(r.title, r.emoji, onBack = { speaker.stop(); step = -1 }) {
            Text("Step ${step + 1} of ${r.steps.size}", style = MaterialTheme.typography.titleLarge)
            InfoCard {
                Text(r.steps[step], fontSize = 30.sp, lineHeight = 40.sp)
            }
            BigButton(if (speaker.speaking) "⏹ Stop" else "🔊 Read this step", color = Tiles.Blue) {
                if (speaker.speaking) speaker.stop() else speaker.speak(r.steps[step])
            }
            Recipes.timerMinutes(r.steps[step])?.let { mins ->
                BigButton("⏲ Set a $mins minute timer", color = Tiles.Red) {
                    ctx.safeStart(
                        Intent(AlarmClock.ACTION_SET_TIMER)
                            .putExtra(AlarmClock.EXTRA_LENGTH, mins * 60)
                            .putExtra(AlarmClock.EXTRA_MESSAGE, r.title)
                            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                    )
                    Toast.makeText(ctx, "Timer set for $mins minutes", Toast.LENGTH_LONG).show()
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton("◀ Back", Modifier.weight(1f), color = Tiles.Walks) { step -= 1 }
                if (step < r.steps.size - 1) {
                    BigButton("Next ▶", Modifier.weight(1f), color = Tiles.Green) { step += 1 }
                } else {
                    BigButton("🎉 Done!", Modifier.weight(1f), color = Tiles.Green) {
                        speaker.speak("All done. Enjoy!")
                        step = -1
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { autoRead = !autoRead }) {
                Checkbox(checked = autoRead, onCheckedChange = null)
                Text("Read each step out as I go", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 8.dp))
            }
        }
        return
    }

    ScreenFrame(r.title, r.emoji, onBack) {
        if (r.makes.isNotBlank()) Text("Makes: ${r.makes}", style = MaterialTheme.typography.titleMedium)
        InfoCard {
            Text("You need", style = MaterialTheme.typography.titleLarge)
            Text("Tick each one as you get it out.", style = MaterialTheme.typography.bodyMedium)
            r.ingredients.forEachIndexed { i, ing ->
                val done = i in ticked
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { ticked = if (done) ticked - i else ticked + i }.padding(vertical = 4.dp),
                ) {
                    Checkbox(checked = done, onCheckedChange = null)
                    Text(
                        ing, style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            BigButton(if (speaker.speaking) "⏹ Stop" else "🔊 Read me the ingredients", color = Tiles.Blue) {
                if (speaker.speaking) speaker.stop()
                else speaker.speak("For ${r.title}, you need: " + r.ingredients.joinToString(". ") + ".")
            }
        }
        BigButton("👩‍🍳 Start cooking, one step at a time", color = Tiles.Green) { step = 0 }
        InfoCard {
            Text("Method", style = MaterialTheme.typography.titleLarge)
            r.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", style = MaterialTheme.typography.bodyLarge) }
        }
        BigButton("📤 Send this recipe to someone", color = Tiles.Family) {
            ctx.safeStart(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, Recipes.shareText(r)),
                    "Send the recipe",
                )
            )
        }
        onDelete?.let { del ->
            if (confirmDelete) {
                BigButton("Yes, take it out of the box", color = Tiles.Red, onClick = del)
                TextButton(onClick = { confirmDelete = false }) { Text("No, keep it", style = MaterialTheme.typography.labelLarge) }
            } else {
                TextButton(onClick = { confirmDelete = true }) { Text("Remove this recipe", style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}

@Composable
private fun AddRecipe(onDone: (Recipe?) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var makes by rememberSaveable { mutableStateOf("") }
    var ingredients by rememberSaveable { mutableStateOf("") }
    var steps by rememberSaveable { mutableStateOf("") }
    ScreenFrame("Add a recipe", "📝", onBack = { onDone(null) }) {
        OutlinedTextField(title, { title = it }, label = { Text("Name, e.g. Mum's shortbread") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(makes, { makes = it }, label = { Text("Makes (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            ingredients, { ingredients = it }, label = { Text("Ingredients, one per line") },
            minLines = 4, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            steps, { steps = it }, label = { Text("Steps, one per line") },
            minLines = 6, modifier = Modifier.fillMaxWidth(),
        )
        val ok = title.isNotBlank() && Recipes.linesOf(steps).isNotEmpty()
        BigButton(if (ok) "💾 Save the recipe" else "Add a name and some steps", color = if (ok) Tiles.Green else Tiles.Walks) {
            if (ok) onDone(
                Recipe(
                    "own-${System.currentTimeMillis()}", title.trim(), "📝", makes.trim(),
                    Recipes.linesOf(ingredients), Recipes.linesOf(steps),
                )
            )
        }
    }
}
