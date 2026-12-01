package com.grannyapp.care

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grannyapp.Prefs
import com.grannyapp.Sms
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.Tiles

/** The big "I'm OK today" button on the home screen. Once tapped, it says when. */
@Composable
fun OkTodayCard() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var tapped by remember { mutableStateOf(OkToday.tappedToday(prefs)) }
    fun send() {
        val n = OkToday.send(ctx)
        tapped = OkToday.tappedToday(prefs)
        if (n > 0) Toast.makeText(ctx, "Thank you. The family know you're OK.", Toast.LENGTH_LONG).show()
    }
    val smsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { send() }

    val t = tapped
    if (t != null) {
        InfoCard {
            Text("✅ The family know you're OK today (${OkPlan.clock(t)})", style = MaterialTheme.typography.titleMedium)
        }
        return
    }
    Surface(
        onClick = {
            when {
                prefs.contacts.isEmpty() -> Toast.makeText(ctx, "Family numbers aren't set up yet.", Toast.LENGTH_LONG).show()
                !Sms.canSend(ctx) -> smsPermission.launch(Manifest.permission.SEND_SMS)
                else -> send()
            }
        },
        shape = RoundedCornerShape(22.dp),
        color = Tiles.Green,
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("👍", fontSize = 48.sp)
            Spacer(Modifier.width(20.dp))
            Column {
                Text("I'm OK today", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("Tap to let the family know you're well", style = MaterialTheme.typography.bodyLarge, color = Color.White)
            }
        }
    }
}
