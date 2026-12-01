package com.grannyapp

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/** Reads text aloud in a British voice, a little slower than normal. */
class Speaker(ctx: Context, private val onDone: () -> Unit = {}) {
    private var ready = false
    private var pending: String? = null
    var speaking by mutableStateOf(false)
        private set

    private val tts: TextToSpeech = TextToSpeech(ctx.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            pending?.let { speak(it) }
            pending = null
        }
    }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { speaking = true }
            override fun onDone(utteranceId: String?) { speaking = false; onDone() }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { speaking = false }
        })
    }

    fun speak(text: String) {
        if (!ready) { pending = text; return }
        runCatching { tts.language = Locale.UK }
        tts.setSpeechRate(0.85f)
        // Emoji would be read out as their names, so leave them out.
        val clean = text.replace(Regex("[\\p{So}\\p{Cn}\\uFE0F\\u200D]"), "").replace(Regex("\\s+"), " ").trim()
        speaking = true
        tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "granny")
    }

    fun stop() {
        pending = null
        tts.stop()
        speaking = false
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}

@Composable
fun rememberSpeaker(): Speaker {
    val ctx = LocalContext.current
    val speaker = remember { Speaker(ctx) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    return speaker
}
