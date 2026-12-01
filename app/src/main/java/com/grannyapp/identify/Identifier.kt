package com.grannyapp.identify

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.models.messages.Base64ImageSource
import com.anthropic.models.messages.ContentBlockParam
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.StopReason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** Asks Claude what bird, plant, flower or bug is in a photo, in plain words for Granny. */
object Identifier {
    private const val MODEL = "claude-opus-5-5"

    private const val PROMPT =
        "This photo was taken by a keen gardener and walker in her 80s in Longridge, Lancashire. " +
            "Tell her what it is: a bird, plant, flower, tree, mushroom, insect or whatever it shows. " +
            "Write for large print, in plain friendly British English, no more than 90 words, no markdown or bullet points. " +
            "Start with its common name on its own line. Then say how sure you are in a few words, " +
            "then one or two useful sentences: for a plant, how to look after it or whether it's a weed; " +
            "for a bird, what it eats or how to attract it; for mushrooms or berries, always say not to eat them. " +
            "If you can't tell, say so kindly and suggest taking a closer, clearer photo."

    /** Shrinks the photo so it uploads quickly over a weak signal. */
    fun loadJpeg(ctx: Context, uri: Uri, maxSide: Int = 1280): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
        val bmp = ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: throw IllegalStateException("Couldn't open the photo")
        val scale = maxSide.toFloat() / maxOf(bmp.width, bmp.height)
        val sized = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
        return ByteArrayOutputStream().use { out ->
            sized.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
    }

    suspend fun identify(apiKey: String, jpeg: ByteArray): String = withContext(Dispatchers.IO) {
        val client = AnthropicOkHttpClient.builder().apiKey(apiKey).build()
        try {
            val image = Base64ImageSource.builder()
                .data(Base64.encodeToString(jpeg, Base64.NO_WRAP))
                .mediaType(Base64ImageSource.MediaType.IMAGE_JPEG)
                .build()
            val params = MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(4000L)
                .addUserMessageOfContentBlockParams(
                    listOf(
                        ContentBlockParam.ofImage(image),
                        ContentBlockParam.ofText(PROMPT),
                    )
                )
                .build()
            val msg = client.messages().create(params)
            if (msg.stopReason().orElse(null) == StopReason.REFUSAL) {
                return@withContext "Sorry, I can't help with that photo."
            }
            msg.content().mapNotNull { block -> block.text().orElse(null)?.text() }.joinToString("\n").trim()
                .ifBlank { "Sorry, I couldn't work that one out. Try a closer photo." }
        } finally {
            client.close()
        }
    }
}
