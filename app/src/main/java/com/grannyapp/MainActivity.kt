package com.grannyapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.grannyapp.bus.BusScreen
import com.grannyapp.bus.OsmSetup
import com.grannyapp.events.ReminderWorker
import com.grannyapp.events.WhatsOnScreen
import com.grannyapp.family.FamilyScreen
import com.grannyapp.photos.PhotoBookScreen
import com.grannyapp.settings.SettingsScreen
import com.grannyapp.ui.GrannyTheme
import com.grannyapp.update.NightlyWorker
import com.grannyapp.walks.WalksScreen

enum class Screen { Home, Bus, WhatsOn, Family, Walks, Photos, Settings }

class MainActivity : ComponentActivity() {
    private val openRequest = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        OsmSetup.init(this)
        ReminderWorker.schedule(this)
        NightlyWorker.schedule(this)
        openRequest.value = intent?.getStringExtra(EXTRA_OPEN)
        setContent {
            GrannyTheme { App(openRequest) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequest.value = intent.getStringExtra(EXTRA_OPEN)
    }

    companion object {
        const val EXTRA_OPEN = "open"
        const val OPEN_WHATS_ON = "whats_on"
    }
}

@Composable
fun App(openRequest: MutableState<String?>) {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    val home = { screen = Screen.Home }

    LaunchedEffect(openRequest.value) {
        if (openRequest.value == MainActivity.OPEN_WHATS_ON) screen = Screen.WhatsOn
        openRequest.value = null
    }
    BackHandler(enabled = screen != Screen.Home) { home() }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        when (screen) {
            Screen.Home -> HomeScreen { screen = it }
            Screen.Bus -> BusScreen(onBack = home)
            Screen.WhatsOn -> WhatsOnScreen(onBack = home, openBuses = { screen = Screen.Bus })
            Screen.Family -> FamilyScreen(onBack = home)
            Screen.Walks -> WalksScreen(onBack = home, openBuses = { screen = Screen.Bus })
            Screen.Photos -> PhotoBookScreen(onBack = home)
            Screen.Settings -> SettingsScreen(onBack = home)
        }
    }
}
