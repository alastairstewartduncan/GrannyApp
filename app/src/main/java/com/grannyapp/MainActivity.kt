package com.grannyapp

import android.content.Intent
import android.net.Uri
import android.os.Build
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
import com.grannyapp.care.CareAlarms
import com.grannyapp.care.CareScreen
import com.grannyapp.family.FeedScreen
import com.grannyapp.garden.SowingScreen
import com.grannyapp.identify.IdentifyScreen
import com.grannyapp.safety.ScamScreen
import com.grannyapp.safety.shareImageToFamily
import com.grannyapp.town.TownScreen
import com.grannyapp.bus.OsmSetup
import com.grannyapp.events.ReminderWorker
import com.grannyapp.events.WhatsOnScreen
import com.grannyapp.family.FamilyScreen
import com.grannyapp.crafts.RowCounterScreen
import com.grannyapp.garden.GardenScreen
import com.grannyapp.photos.Album
import com.grannyapp.photos.PhotoBookScreen
import com.grannyapp.ui.TextSize
import com.grannyapp.settings.SettingsScreen
import com.grannyapp.ui.GrannyTheme
import com.grannyapp.update.NightlyWorker
import com.grannyapp.walks.WalksScreen

enum class Screen(val parent: String = "Home") {
    Home, Bus, WhatsOn, Family, Walks, Photos, Settings, Garden, GardenPhotos("Garden"), RowCounter("Photos"),
    Care, Feed, Identify, Scam, Town, Sowing("Garden"),
    LawnHealth("Garden"), Visitors("Garden"), Swap("Garden"), Challenges("Walks"), Recipes, Teaser,
}

class MainActivity : ComponentActivity() {
    private val openRequest = mutableStateOf<String?>(null)
    private val sharedText = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        OsmSetup.init(this)
        TextSize.scale.floatValue = Prefs(this).textScale
        ReminderWorker.schedule(this)
        NightlyWorker.schedule(this)
        CareAlarms.reschedule(this)
        com.grannyapp.family.FeedWorker.schedule(this)
        com.grannyapp.care.OkToday.schedule(this)
        handle(intent)
        setContent {
            GrannyTheme { App(openRequest, sharedText) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** Opens the right screen for a notification, or for a message she shared to ask "Was this real?". */
    private fun handle(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            val image = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
            if (image != null && text.isNullOrBlank()) {
                shareImageToFamily(this, image)
                return
            }
            sharedText.value = (intent.getStringExtra(Intent.EXTRA_SUBJECT)?.let { "$it\n" } ?: "") + (text ?: "")
            openRequest.value = OPEN_SCAM
            return
        }
        openRequest.value = intent?.getStringExtra(EXTRA_OPEN)
    }

    companion object {
        const val EXTRA_OPEN = "open"
        const val OPEN_WHATS_ON = "whats_on"
        const val OPEN_FEED = "feed"
        const val OPEN_SCAM = "scam"
    }
}

@Composable
fun App(openRequest: MutableState<String?>, sharedText: MutableState<String?>) {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    val home = { screen = Screen.Home }

    LaunchedEffect(openRequest.value) {
        when (openRequest.value) {
            MainActivity.OPEN_WHATS_ON -> screen = Screen.WhatsOn
            MainActivity.OPEN_FEED -> screen = Screen.Feed
            MainActivity.OPEN_SCAM -> screen = Screen.Scam
        }
        openRequest.value = null
    }
    val up = { screen = Screen.valueOf(screen.parent) }
    BackHandler(enabled = screen != Screen.Home) { up() }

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
            Screen.Walks -> WalksScreen(onBack = home, openBuses = { screen = Screen.Bus }, openChallenges = { screen = Screen.Challenges })
            Screen.Photos -> PhotoBookScreen(onBack = home, openRowCounter = { screen = Screen.RowCounter })
            Screen.Garden -> GardenScreen(
                onBack = home, openPhotos = { screen = Screen.GardenPhotos },
                openSowing = { screen = Screen.Sowing }, openIdentify = { screen = Screen.Identify },
                openLawnHealth = { screen = Screen.LawnHealth }, openVisitors = { screen = Screen.Visitors },
                openSwap = { screen = Screen.Swap },
            )
            Screen.LawnHealth -> com.grannyapp.garden.LawnHealthScreen(onBack = up)
            Screen.Visitors -> com.grannyapp.garden.VisitorsScreen(onBack = up)
            Screen.Swap -> com.grannyapp.garden.SwapScreen(onBack = up)
            Screen.Challenges -> com.grannyapp.walks.ChallengesScreen(onBack = up)
            Screen.Recipes -> com.grannyapp.recipes.RecipeBoxScreen(onBack = home)
            Screen.Teaser -> com.grannyapp.puzzles.TeaserScreen(onBack = home)
            Screen.Sowing -> SowingScreen(onBack = up)
            Screen.Care -> CareScreen(onBack = home)
            Screen.Feed -> FeedScreen(onBack = home)
            Screen.Identify -> IdentifyScreen(onBack = home)
            Screen.Town -> TownScreen(onBack = home)
            Screen.Scam -> {
                val shared = sharedText.value
                ScamScreen(onBack = { sharedText.value = null; home() }, shared = shared)
            }
            Screen.GardenPhotos -> PhotoBookScreen(onBack = up, album = Album.GARDEN)
            Screen.RowCounter -> RowCounterScreen(onBack = up)
            Screen.Settings -> SettingsScreen(onBack = home)
        }
    }
}
