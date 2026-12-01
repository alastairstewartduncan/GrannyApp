package com.grannyapp.care

import android.app.DatePickerDialog
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import com.grannyapp.Prefs
import com.grannyapp.rememberSpeaker
import com.grannyapp.safeStart
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/** "My tablets": today's doses to tick off, appointments, and setting up the alarms. */
@Composable
fun CareScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val speaker = rememberSpeaker()
    var meds by remember { mutableStateOf(CareAlarms.medicines(prefs)) }
    var appts by remember { mutableStateOf(CareAlarms.appointments(prefs)) }
    var taken by remember { mutableStateOf(prefs.medsTaken) }
    var addingMed by remember { mutableStateOf(false) }
    var addingAppt by remember { mutableStateOf(false) }
    val today = LocalDate.now()

    fun saveMeds(list: List<Medicine>) {
        meds = list
        prefs.medicinesJson = Care.medicinesToJson(list)
        CareAlarms.reschedule(ctx)
    }
    fun saveAppts(list: List<Appointment>) {
        appts = list.sortedBy { it.at }
        prefs.appointmentsJson = Care.appointmentsToJson(appts)
        CareAlarms.reschedule(ctx)
    }

    ScreenFrame("Tablets and appointments", "💊", onBack) {
        if (Build.VERSION.SDK_INT >= 34 && !ctx.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()) {
            InfoCard {
                Text("For alarms to show on a locked phone, allow this:", style = MaterialTheme.typography.bodyLarge)
                OutlinedButton(onClick = {
                    ctx.safeStart(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${ctx.packageName}")))
                }) { Text("Allow full-screen alarms", style = MaterialTheme.typography.labelLarge) }
            }
        }

        Text("Today's tablets", style = MaterialTheme.typography.headlineSmall)
        val doses = Care.todaysDoses(meds, today, taken)
        if (doses.isEmpty()) Text("No tablets set up. Press \"Add a tablet\" below.", style = MaterialTheme.typography.bodyLarge)
        doses.forEach { (m, t, done) ->
            InfoCard {
                Text("${if (done) "✅" else "💊"} ${Care.clock(t)}: ${m.name}", style = MaterialTheme.typography.titleLarge)
                if (m.note.isNotBlank()) Text(m.note, style = MaterialTheme.typography.bodyLarge)
                if (!done) BigButton("✅ I've taken it", color = Tiles.Green) {
                    CareAlarms.markTaken(ctx, m.id, t)
                    taken = prefs.medsTaken
                } else Text("Taken. Well done.", style = MaterialTheme.typography.bodyLarge)
            }
        }
        CareAlarms.next(ctx)?.let { next ->
            BigButton("🔊 What's next?", color = Tiles.Blue) {
                speaker.speak("Next, at ${Care.clock(next.at.toLocalTime())}: ${next.spoken}")
            }
        }

        Text("Appointments", style = MaterialTheme.typography.headlineSmall)
        val upcoming = appts.filter { it.at.isAfter(LocalDateTime.now().minusHours(2)) }
        if (upcoming.isEmpty()) Text("No appointments coming up.", style = MaterialTheme.typography.bodyLarge)
        upcoming.forEach { a ->
            InfoCard {
                Text("📅 ${a.title}", style = MaterialTheme.typography.titleLarge)
                Text(
                    a.at.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)) + " at " + Care.clock(a.at.toLocalTime()),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (a.place.isNotBlank()) Text(a.place, style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = { saveAppts(appts - a) }) { Text("Remove", style = MaterialTheme.typography.labelLarge) }
            }
        }
        BigButton("➕ Add an appointment", color = Tiles.WhatsOn) { addingAppt = true }

        Text("Tablet alarms", style = MaterialTheme.typography.headlineSmall)
        Text("The phone rings and says out loud which tablet to take.", style = MaterialTheme.typography.bodyMedium)
        meds.forEach { m ->
            InfoCard {
                Text(m.name, style = MaterialTheme.typography.titleLarge)
                Text(m.times.joinToString(", ") { Care.clock(it) }, style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = { saveMeds(meds - m) }) { Text("Remove ${m.name}", style = MaterialTheme.typography.labelLarge) }
            }
        }
        BigButton("➕ Add a tablet", color = Tiles.Blue) { addingMed = true }
    }

    if (addingMed) AddMedicineDialog(onDone = { m -> addingMed = false; if (m != null) saveMeds(meds + m) })
    if (addingAppt) AddAppointmentDialog(onDone = { a -> addingAppt = false; if (a != null) saveAppts(appts + a) })
}

@Composable
private fun AddMedicineDialog(onDone: (Medicine?) -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var times by remember { mutableStateOf(listOf<LocalTime>()) }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        title = { Text("Add a tablet", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name, e.g. blood pressure tablet") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Note, e.g. with food") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("When?", style = MaterialTheme.typography.titleMedium)
                listOf(listOf(8 to "8am", 12 to "Noon"), listOf(18 to "6pm", 21 to "9pm")).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (h, label) ->
                            val t = LocalTime.of(h, 0)
                            val on = t in times
                            OutlinedButton(onClick = { times = if (on) times - t else (times + t).sorted() }, modifier = Modifier.weight(1f)) {
                                Text((if (on) "✓ " else "") + label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
                OutlinedButton(onClick = {
                    TimePickerDialog(ctx, { _, h, m -> times = (times + LocalTime.of(h, m)).distinct().sorted() }, 9, 0, false).show()
                }) { Text("Another time…", style = MaterialTheme.typography.labelLarge) }
                if (times.isNotEmpty()) Text("Alarms at " + times.joinToString(", ") { Care.clock(it) }, style = MaterialTheme.typography.bodyLarge)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank() || times.isEmpty()) {
                    Toast.makeText(ctx, "Please give it a name and at least one time.", Toast.LENGTH_LONG).show()
                } else onDone(Medicine(UUID.randomUUID().toString().take(8), name.trim(), times, note.trim()))
            }) { Text("Save", style = MaterialTheme.typography.labelLarge) }
        },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
    )
}

@Composable
private fun AddAppointmentDialog(onDone: (Appointment?) -> Unit) {
    val ctx = LocalContext.current
    var title by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var time by remember { mutableStateOf<LocalTime?>(null) }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        title = { Text("Add an appointment", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("What, e.g. Doctor") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(place, { place = it }, label = { Text("Where (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = {
                    val d = date ?: LocalDate.now()
                    DatePickerDialog(ctx, { _, y, m, day -> date = LocalDate.of(y, m + 1, day) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
                }) {
                    Text(date?.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)) ?: "Pick the day", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(onClick = {
                    val t = time ?: LocalTime.of(10, 0)
                    TimePickerDialog(ctx, { _, h, m -> time = LocalTime.of(h, m) }, t.hour, t.minute, false).show()
                }) { Text(time?.let { Care.clock(it) } ?: "Pick the time", style = MaterialTheme.typography.labelLarge) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val d = date
                val t = time
                if (title.isBlank() || d == null || t == null) {
                    Toast.makeText(ctx, "Please fill in what, the day and the time.", Toast.LENGTH_LONG).show()
                } else onDone(Appointment(UUID.randomUUID().toString().take(8), title.trim(), d.atTime(t), place.trim()))
            }) { Text("Save", style = MaterialTheme.typography.labelLarge) }
        },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } },
    )
}
