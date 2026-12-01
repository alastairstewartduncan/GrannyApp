package com.grannyapp.care

import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.grannyapp.Speaker
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.GrannyTheme
import com.grannyapp.ui.Tiles
import kotlinx.coroutines.delay
import java.time.LocalTime

/** The alarm page: big words, said out loud, until she presses a button. */
class CareAlarmActivity : ComponentActivity() {
    private lateinit var speaker: Speaker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        speaker = Speaker(this)

        val data = intent
        val fallback = if (data.hasExtra(CareAlarms.EXTRA_TITLE)) null else CareAlarms.next(this)
        val title = data.getStringExtra(CareAlarms.EXTRA_TITLE) ?: fallback?.title ?: "Nothing due"
        val spoken = data.getStringExtra(CareAlarms.EXTRA_SPOKEN) ?: fallback?.let { "Next: ${it.spoken}" } ?: ""
        val isMedicine = data.getStringExtra(CareAlarms.EXTRA_KIND) == CareAlarm.Kind.MEDICINE.name
        val ringing = fallback == null && data.hasExtra(CareAlarms.EXTRA_TITLE)

        setContent {
            GrannyTheme {
                if (ringing) LaunchedEffect(Unit) {
                    // Say it now, then again every 45 seconds, four times at most.
                    repeat(4) {
                        speaker.speak(spoken)
                        delay(45_000)
                    }
                }
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .safeDrawingPadding()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp, androidx.compose.ui.Alignment.CenterVertically),
                ) {
                    Text(title, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text(spoken, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    BigButton("🔊 Say it again", color = Tiles.Blue) { speaker.speak(spoken) }
                    if (ringing && isMedicine) {
                        BigButton("✅ I've taken it", Modifier.heightIn(min = 110.dp), color = Tiles.Green) {
                            val ref = data.getStringExtra(CareAlarms.EXTRA_REF)
                            val time = data.getStringExtra(CareAlarms.EXTRA_TIME)?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
                            if (ref != null && time != null) CareAlarms.markTaken(this@CareAlarmActivity, ref, time)
                            close()
                        }
                        BigButton("⏰ Remind me in 10 minutes", color = Tiles.Amber) {
                            CareAlarms.snooze(this@CareAlarmActivity, data)
                            close()
                        }
                    } else {
                        BigButton("👍 OK", Modifier.heightIn(min = 110.dp), color = Tiles.Green) { close() }
                    }
                }
            }
        }
    }

    private fun close() {
        speaker.stop()
        getSystemService(NotificationManager::class.java).cancel(CareAlarms.NOTIFICATION_ID)
        finish()
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }
}
