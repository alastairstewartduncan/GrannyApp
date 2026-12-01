package com.grannyapp.family

import android.media.MediaPlayer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.grannyapp.Prefs
import com.grannyapp.rememberSpeaker
import com.grannyapp.sendText
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import kotlinx.coroutines.launch
import java.io.File
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The family wall: photos, voice notes and messages family have sent. */
@Composable
fun FeedScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val speaker = rememberSpeaker()
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf(FeedRepo.local(ctx)) }
    var checking by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    val seenBefore = remember { prefs.feedSeen }
    var playing by remember { mutableStateOf<String?>(null) }
    val player = remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopPlaying() {
        player.value?.runCatching { stop(); release() }
        player.value = null
        playing = null
    }
    fun play(file: File) {
        stopPlaying()
        runCatching {
            player.value = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener { stopPlaying() }
                prepare()
                start()
            }
            playing = file.name
        }.onFailure { note = "Sorry, that voice note won't play." }
    }
    fun check() {
        checking = true
        scope.launch {
            note = runCatching { FeedRepo.refresh(ctx) }.fold(
                { if (it.isEmpty()) "Nothing new yet." else "${it.size} new!" },
                { "Couldn't check just now. Showing what's saved." },
            )
            items = FeedRepo.local(ctx)
            checking = false
        }
    }

    LaunchedEffect(Unit) { check() }
    DisposableEffect(Unit) {
        onDispose {
            stopPlaying()
            prefs.feedSeen = FeedRepo.local(ctx).map { it.first.fileName }.toSet()
        }
    }

    ScreenFrame("From the family", "💌", onBack) {
        BigButton(if (checking) "Checking…" else "🔄 Check for new", color = Tiles.Blue) { if (!checking) check() }
        note?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        if (items.isEmpty() && !checking) {
            InfoCard {
                Text("Nothing from family yet.", style = MaterialTheme.typography.titleLarge)
                Text("When family send photos, voice notes or messages, they'll be here.", style = MaterialTheme.typography.bodyLarge)
            }
        }
        items.forEach { (item, file) ->
            InfoCard {
                val isNew = item.fileName !in seenBefore
                val date = item.date?.format(DateTimeFormatter.ofPattern("d MMMM", Locale.UK))
                Text(
                    (if (isNew) "🆕 " else "") + "From ${item.from}" + (date?.let { ", $it" } ?: ""),
                    style = MaterialTheme.typography.titleLarge,
                )
                when (item.kind) {
                    FeedItem.Kind.PHOTO -> {
                        AsyncImage(
                            model = file, contentDescription = item.caption.ifBlank { "Photo from ${item.from}" },
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
                        )
                        if (item.caption.isNotBlank()) Text(item.caption, style = MaterialTheme.typography.bodyLarge)
                    }
                    FeedItem.Kind.VOICE -> {
                        if (item.caption.isNotBlank()) Text(item.caption, style = MaterialTheme.typography.bodyLarge)
                        if (playing == file.name) BigButton("⏹ Stop", Modifier.heightIn(min = 90.dp), color = Tiles.Red) { stopPlaying() }
                        else BigButton("▶️ Play voice note", Modifier.heightIn(min = 90.dp), color = Tiles.Family) { play(file) }
                    }
                    FeedItem.Kind.MESSAGE -> {
                        val text = remember(file) { FeedRepo.messageText(file) }
                        Text(text, style = MaterialTheme.typography.headlineSmall)
                        BigButton("🔊 Read it to me", color = Tiles.Blue) { speaker.speak("${item.from} says: $text") }
                    }
                }
                prefs.contacts.firstOrNull { it.name.equals(item.from, ignoreCase = true) }?.let { c ->
                    BigButton("💬 Reply to ${c.name}", color = Tiles.Family) { ctx.sendText(c.phone, "") }
                }
            }
        }
    }
}

/** Newest family photo, for the Today card. */
fun latestFamilyPhoto(ctx: android.content.Context): Pair<FeedItem, File>? =
    FeedRepo.local(ctx).firstOrNull { it.first.kind == FeedItem.Kind.PHOTO }

/** Family messages and voice notes she hasn't opened yet. */
fun unseenFeed(ctx: android.content.Context): List<Pair<FeedItem, File>> {
    val seen = Prefs(ctx).feedSeen
    return FeedRepo.local(ctx).filter { it.first.fileName !in seen }
}
