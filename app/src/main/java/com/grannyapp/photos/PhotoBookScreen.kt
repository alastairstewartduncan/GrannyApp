package com.grannyapp.photos

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.grannyapp.safeStart
import com.grannyapp.ui.BigButton
import com.grannyapp.ui.ScreenFrame
import com.grannyapp.ui.Tiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

private fun photoDir(ctx: Context) = File(ctx.filesDir, "photos").apply { mkdirs() }

private fun listPhotos(dir: File): List<File> =
    dir.listFiles()?.filter { it.isFile && it.length() > 0 }?.sortedByDescending { it.lastModified() } ?: emptyList()

private fun newPhotoFile(dir: File, ext: String = "jpg"): File {
    val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
    return File(dir, "craft_${stamp}_${Random.nextInt(1000, 9999)}.$ext")
}

private fun uriFor(ctx: Context, f: File): Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)

@Composable
fun PhotoBookScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val dir = remember { photoDir(ctx) }
    val scope = rememberCoroutineScope()
    var photos by remember { mutableStateOf(listPhotos(dir)) }
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }
    var viewingPath by rememberSaveable { mutableStateOf<String?>(null) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        pendingPath?.let { File(it) }?.let { f -> if (!ok && f.length() == 0L) f.delete() }
        pendingPath = null
        photos = listPhotos(dir)
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            withContext(Dispatchers.IO) {
                val ext = ctx.contentResolver.getType(uri)
                    ?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) } ?: "jpg"
                val dest = newPhotoFile(dir, ext)
                ctx.contentResolver.openInputStream(uri)?.use { input -> dest.outputStream().use { input.copyTo(it) } }
            }
            photos = listPhotos(dir)
        }
    }

    val viewing = viewingPath?.let { File(it) }?.takeIf { it.exists() }
    if (viewing != null) {
        BackHandler { viewingPath = null }
        PhotoViewer(viewing, onBack = { viewingPath = null }, onDeleted = {
            viewingPath = null
            photos = listPhotos(dir)
        })
        return
    }

    ScreenFrame("My crafts", "🧶", onBack, scrollable = false) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton("📷 Take a photo", Modifier.weight(1f), color = Tiles.Photos) {
                val f = newPhotoFile(dir)
                pendingPath = f.path
                try {
                    takePicture.launch(uriFor(ctx, f))
                } catch (e: Exception) {
                    Toast.makeText(ctx, "Sorry, the camera wouldn't open.", Toast.LENGTH_LONG).show()
                }
            }
            BigButton("🖼 From my photos", Modifier.weight(1f)) {
                pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
        if (photos.isEmpty()) {
            Text(
                "No photos yet. Take a photo of something you've made, then share it with family!",
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(photos, key = { it.path }) { f ->
                    AsyncImage(
                        model = f,
                        contentDescription = "Craft photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewingPath = f.path },
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoViewer(file: File, onBack: () -> Unit, onDeleted: () -> Unit) {
    val ctx = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }

    ScreenFrame("My crafts", "🧶", onBack, scrollable = false) {
        AsyncImage(
            model = file,
            contentDescription = "Craft photo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(16.dp)),
        )
        BigButton("📤 Share with family", color = Tiles.Family) {
            val send = Intent(Intent.ACTION_SEND)
                .setType(ctx.contentResolver.getType(uriFor(ctx, file)) ?: "image/*")
                .putExtra(Intent.EXTRA_STREAM, uriFor(ctx, file))
                .putExtra(Intent.EXTRA_TEXT, "Look what I made!")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            ctx.safeStart(Intent.createChooser(send, "Share with…"))
        }
        BigButton("🗑 Delete this photo", color = Tiles.Bus) { confirmDelete = true }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this photo?", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("It can't be brought back.", style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = { file.delete(); confirmDelete = false; onDeleted() }) {
                    Text("Delete", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Keep it", style = MaterialTheme.typography.labelLarge) }
            },
        )
    }
}
