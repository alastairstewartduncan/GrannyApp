package com.grannyapp.walks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grannyapp.openMapAt
import com.grannyapp.rememberSpeaker
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles

/** One direction at a time, in very big words, with Next and Back. */
@Composable
fun RouteScreen(walk: Walk, onBack: () -> Unit, openBuses: () -> Unit) {
    val ctx = LocalContext.current
    val speaker = rememberSpeaker()
    var step by remember { mutableIntStateOf(0) }
    val last = walk.steps.lastIndex

    ScreenFrame(walk.name, walk.emoji, onBack) {
        Text("Step ${step + 1} of ${walk.steps.size}", style = MaterialTheme.typography.titleLarge)
        InfoCard {
            Text(walk.steps[step], fontSize = 32.sp, lineHeight = 42.sp, style = MaterialTheme.typography.headlineSmall)
        }
        BigButton("🔊 Read it to me", color = Tiles.Blue) { speaker.speak(walk.steps[step]) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton("◀ Back a step", Modifier.weight(1f)) { if (step > 0) step-- }
            BigButton(if (step < last) "Next ▶" else "Finished ✓", Modifier.weight(1f).heightIn(min = 90.dp), color = Tiles.Walks) {
                if (step < last) { step++; speaker.speak(walk.steps[step]) } else onBack()
            }
        }
        walk.busHome?.let { home ->
            InfoCard {
                Text("🚌 Getting home", style = MaterialTheme.typography.titleLarge)
                Text(home, style = MaterialTheme.typography.bodyLarge)
                BigButton("🚌 Show me the buses", color = Tiles.Bus, onClick = openBuses)
            }
        }
        BigButton("🗺 Show on the map", color = Tiles.Walks) { ctx.openMapAt(walk.lat, walk.lon, walk.start) }
        Text("These directions are a guide. Paths can change, so take care and turn back if you are unsure.", style = MaterialTheme.typography.bodyMedium)
    }
}
