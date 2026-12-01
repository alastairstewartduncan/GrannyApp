package com.grannyapp.garden

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.grannyapp.Prefs
import com.grannyapp.rememberSpeaker
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Lawn health log: a monthly photo and check, the jobs she's done, and what it needs next. */
@Composable
fun LawnHealthScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val today = remember { LocalDate.now() }
    val speaker = rememberSpeaker()
    var checks by remember { mutableStateOf(LawnLog.checks(prefs.lawnChecks)) }
    var treatments by remember { mutableStateOf(LawnLog.treatments(prefs.lawnTreatments)) }
    var checking by rememberSaveable { mutableStateOf(false) }
    var photo by rememberSaveable { mutableStateOf("") }
    var moss by rememberSaveable { mutableStateOf<Moss?>(null) }
    var bare by rememberSaveable { mutableStateOf<Bare?>(null) }
    var colour by rememberSaveable { mutableStateOf<Colour?>(null) }
    var pendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }

    val dir = remember { File(ctx.filesDir, "lawn_photos").apply { mkdirs() } }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = pendingPhoto?.let { File(it) }
        if (ok && f != null && f.length() > 0) photo = f.path else f?.takeIf { it.length() == 0L }?.delete()
        pendingPhoto = null
    }
    fun snap() {
        val f = File(dir, "lawn_${today}_${System.currentTimeMillis() % 100000}.jpg")
        pendingPhoto = f.path
        try {
            takePicture.launch(FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f))
        } catch (e: Exception) {
            Toast.makeText(ctx, "Sorry, the camera wouldn't open.", Toast.LENGTH_LONG).show()
        }
    }

    val advice = LawnLog.advice(checks, treatments, today)
    val monthName = today.format(DateTimeFormatter.ofPattern("MMMM", Locale.UK))

    ScreenFrame("Lawn health", "🌱", onBack) {
        if (!checking) {
            if (!LawnLog.checkedThisMonth(checks, today)) {
                BigButton("📷 Do this month's lawn check", color = Tiles.Garden) { checking = true; snap() }
            } else {
                BigButton("📷 Check the lawn again", color = Tiles.Garden) { checking = true; snap() }
            }
        } else {
            InfoCard {
                Text("$monthName lawn check", style = MaterialTheme.typography.headlineSmall)
                if (photo.isNotBlank()) {
                    AsyncImage(
                        model = File(photo), contentDescription = "Lawn photo", contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp)),
                    )
                } else {
                    BigButton("📷 Take the lawn photo", color = Tiles.Photos) { snap() }
                }
                Text("Is there moss?", style = MaterialTheme.typography.titleLarge)
                Choices(Moss.entries, moss, { it.label }) { moss = it }
                Text("Any bare patches?", style = MaterialTheme.typography.titleLarge)
                Choices(Bare.entries, bare, { it.label }) { bare = it }
                Text("What colour is it?", style = MaterialTheme.typography.titleLarge)
                Choices(Colour.entries, colour, { it.label }) { colour = it }
                val m = moss
                val b = bare
                val c = colour
                if (m != null && b != null && c != null) {
                    BigButton("💾 Save this check", color = Tiles.Green) {
                        val check = LawnCheck(today, m, b, c, photo)
                        prefs.lawnChecks = prefs.lawnChecks + check.line()
                        checks = LawnLog.checks(prefs.lawnChecks)
                        checking = false
                        photo = ""; moss = null; bare = null; colour = null
                        Toast.makeText(ctx, "Saved. Thank you!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Text("Answer all three, then save.", style = MaterialTheme.typography.bodyLarge)
                }
                OutlinedButton(onClick = { checking = false; photo = ""; moss = null; bare = null; colour = null }) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        InfoCard {
            Text("🌱 What the lawn needs now", style = MaterialTheme.typography.titleLarge)
            LawnLog.trend(checks)?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            if (advice.isEmpty()) Text("Nothing just now. It's looking after itself!", style = MaterialTheme.typography.bodyLarge)
            advice.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            BigButton(if (speaker.speaking) "⏹ Stop" else "🔊 Read it to me", color = Tiles.Blue) {
                if (speaker.speaking) speaker.stop()
                else speaker.speak((listOfNotNull(LawnLog.trend(checks)) + advice.ifEmpty { listOf("The lawn doesn't need anything just now.") }).joinToString(" "))
            }
        }

        InfoCard {
            Text("✅ Lawn jobs done", style = MaterialTheme.typography.titleLarge)
            val lines = LawnLog.lastDoneLines(treatments, today)
            if (lines.isEmpty()) Text("Tap a button below when you've done a job.", style = MaterialTheme.typography.bodyLarge)
            lines.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
        }
        LawnJob.entries.forEach { job ->
            val doneToday = treatments.any { it.job == job && it.date == today }
            BigButton(
                if (doneToday) "✅ ${job.label} today" else "${job.emoji} ${job.label} today",
                color = if (doneToday) Tiles.Green else Tiles.Garden,
            ) {
                if (!doneToday) {
                    prefs.lawnTreatments = prefs.lawnTreatments + LawnTreatment(today, job).line()
                    treatments = LawnLog.treatments(prefs.lawnTreatments)
                }
            }
        }

        if (checks.isNotEmpty()) {
            Text("📖 Lawn diary", style = MaterialTheme.typography.headlineSmall)
            checks.reversed().forEach { c ->
                InfoCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (c.photo.isNotBlank() && File(c.photo).exists()) {
                            AsyncImage(
                                model = File(c.photo), contentDescription = "Lawn photo", contentScale = ContentScale.Crop,
                                modifier = Modifier.size(110.dp).clip(RoundedCornerShape(12.dp)),
                            )
                        }
                        Column {
                            Text(c.date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)), style = MaterialTheme.typography.titleMedium)
                            Text(c.moss.label, style = MaterialTheme.typography.bodyLarge)
                            Text(c.bare.label, style = MaterialTheme.typography.bodyLarge)
                            Text(c.colour.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}

/** A short list of big answer buttons; the chosen one is filled in. */
@Composable
fun <T> Choices(options: List<T>, chosen: T?, label: (T) -> String, onPick: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            BigButton(
                (if (o == chosen) "✓ " else "") + label(o),
                color = if (o == chosen) Tiles.Green else Color(0xFF6D6D6D),
            ) { onPick(o) }
        }
    }
}
