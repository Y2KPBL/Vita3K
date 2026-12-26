package org.vita3k.emulator.ui.theme

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.vita3k.emulator.R

@Composable
fun CetusAnimatedThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier
) {
    val videoResId: Int? = remember(themeId) {
        when (themeId) {
            "theme_supporter_castaway_f" -> R.raw.theme_supporter_castaway_f
            "theme_supporter_castaway_m" -> R.raw.theme_supporter_castaway_m
            "theme_vip_kraken" -> R.raw.theme_vip_kraken
            "theme_vip_orcas" -> R.raw.theme_vip_orcas
            "theme_vip_sharks" -> R.raw.theme_vip_sharks
            "theme_vip_sperm_whale" -> R.raw.theme_vip_sperm_whale
            "theme_vip_whaler" -> R.raw.theme_vip_whaler
            else -> null
        }
    }

    if (videoResId == null) return

    val context = LocalContext.current
    var currentFrame by remember(videoResId) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(videoResId) {
        val frames = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            val extracted = mutableListOf<ImageBitmap>()
            try {
                val uri = Uri.parse("android.resource://${context.packageName}/$videoResId")
                retriever.setDataSource(context, uri)
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 3000L
                val maxDuration = durationMs.coerceAtMost(5000L)
                val stepMs = 80L // ~12.5 FPS leves e fluidos para fundo
                var timeMs = 0L
                while (timeMs < maxDuration) {
                    val bmp = retriever.getFrameAtTime(
                        timeMs * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST
                    )
                    if (bmp != null) {
                        val scaled = Bitmap.createScaledBitmap(bmp, 640, 360, true)
                        if (scaled != bmp) bmp.recycle()
                        extracted.add(scaled.asImageBitmap())
                    }
                    timeMs += stepMs
                }
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }
            extracted
        }

        if (frames.isNotEmpty()) {
            var index = 0
            while (isActive) {
                currentFrame = frames[index]
                index = (index + 1) % frames.size
                delay(80L)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        currentFrame?.let { frame ->
            Image(
                bitmap = frame,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
        )
    }
}
