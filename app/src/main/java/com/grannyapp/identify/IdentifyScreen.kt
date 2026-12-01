package com.grannyapp.identify

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.grannyapp.Prefs
import com.grannyapp.rememberSpeaker
import com.grannyapp.safeStart
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.InfoCard
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import kotlinx.coroutines.launch
import java.io.File

/** "What's this?": photo a bird, flower or plant and the app says what it is. */
@Composable
fun IdentifyScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val speaker = rememberSpeaker()
    val scope = rememberCoroutineScope()
    var photo by remember { mutableStateOf<Uri?>(null) }
    var answer by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val shotFile = remember { File(File(ctx.filesDir, "photos").apply { mkdirs() }, "whats-this.jpg") }
    val shotUri = remember { FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", shotFile) }

    fun ask(uri: Uri) {
        photo = uri
        answer = null
        val key = prefs.claudeApiKey
        if (key.isBlank()) return
        busy = true
        scope.launch {
            answer = runCatching { Identifier.identify(key, Identifier.loadJpeg(ctx, uri)) }
                .getOrElse { "Sorry, I couldn't check that just now. Is the internet on? You can try Google Lens below." }
            busy = false
            answer?.let { speaker.speak(it) }
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        // A new Uri each time so the picture refreshes on screen.
        if (ok) ask(shotUri.buildUpon().appendQueryParameter("t", System.currentTimeMillis().toString()).build())
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { ask(it) } }

    ScreenFrame("What's this?", "🔍", onBack) {
        Text("Take a photo of a bird, flower, plant or bug and I'll tell you what it is.", style = MaterialTheme.typography.bodyLarge)
        BigButton("📷 Take a photo", Modifier.heightIn(min = 100.dp), color = Tiles.Garden) { camera.launch(shotUri) }
        BigButton("🖼 Choose a photo I took", color = Tiles.Blue) {
            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        photo?.let { uri ->
            AsyncImage(
                model = uri, contentDescription = "Your photo", contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)),
            )
            when {
                busy -> Text("Having a look…", style = MaterialTheme.typography.headlineSmall)
                answer != null -> InfoCard {
                    Text(answer!!, style = MaterialTheme.typography.headlineSmall)
                    BigButton(if (speaker.speaking) "⏹ Stop" else "🔊 Read it to me", color = Tiles.Blue) {
                        if (speaker.speaking) speaker.stop() else speaker.speak(answer!!)
                    }
                }
            }
            // Google Lens works without any set-up, and is a handy second opinion.
            BigButton("🔎 Ask Google Lens", color = Tiles.WhatsOn) {
                val send = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val lens = Intent(send).setPackage("com.google.ar.lens")
                val google = Intent(send).setPackage("com.google.android.googlequicksearchbox")
                val pm = ctx.packageManager
                ctx.safeStart(
                    when {
                        lens.resolveActivity(pm) != null -> lens
                        google.resolveActivity(pm) != null -> google
                        else -> Intent.createChooser(send, "Ask what this is")
                    }
                )
            }
        }
        if (prefs.claudeApiKey.isBlank()) {
            Text(
                "Tip for family: add a Claude API key in Family settings and the app will answer here itself.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
