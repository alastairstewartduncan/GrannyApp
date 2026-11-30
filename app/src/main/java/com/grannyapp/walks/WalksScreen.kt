package com.grannyapp.walks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.grannyapp.family.PickFamilyDialog
import com.grannyapp.family.rememberSendLocation
import com.grannyapp.openMapAt
import com.grannyapp.openUrl
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles

@Composable
fun WalksScreen(onBack: () -> Unit, openBuses: () -> Unit) {
    val ctx = LocalContext.current
    val sendLocation = rememberSendLocation()
    var picking by remember { mutableStateOf(false) }

    ScreenFrame("Walks", "🥾", onBack) {
        BigButton("📍 Send my location to family", color = Tiles.Family) { picking = true }
        LOCAL_WALKS.forEach { w ->
            InfoCard {
                Text("${w.emoji} ${w.name}", style = MaterialTheme.typography.titleLarge)
                Text("${w.distance} · ${w.terrain}", style = MaterialTheme.typography.titleMedium)
                Text(w.about, style = MaterialTheme.typography.bodyLarge)
                Text("Getting there: ${w.gettingThere}", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigButton("🗺 Map", Modifier.weight(1f), color = Tiles.Walks) { ctx.openMapAt(w.lat, w.lon, w.start) }
                    BigButton("🚌 Buses", Modifier.weight(1f), color = Tiles.Bus, onClick = openBuses)
                }
            }
        }
        BigButton("Group walks near Longridge (Ramblers)") {
            ctx.openUrl("https://www.ramblers.org.uk/go-walking/group-walks/longridge")
        }
    }

    if (picking) {
        PickFamilyDialog(
            onPick = { picking = false; sendLocation(it) },
            onDismiss = { picking = false },
        )
    }
}
