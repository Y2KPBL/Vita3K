package org.vita3k.emulator.ui.theme

import android.net.Uri
import android.widget.VideoView
import androidx.annotation.RawRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.vita3k.emulator.R

@Composable
fun CetusAnimatedThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier
) {
    val rawResId = remember(themeId) { getThemeVideoRawRes(themeId) } ?: return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val videoUri = remember(rawResId) {
        Uri.parse("android.resource://${context.packageName}/$rawResId")
    }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    DisposableEffect(lifecycleOwner, videoViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            val vv = videoViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (!vv.isPlaying) vv.start()
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> if (vv.isPlaying) vv.pause()
                Lifecycle.Event.ON_DESTROY -> vv.stopPlayback()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            videoViewRef?.stopPlayback()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                VideoView(ctx).apply {
                    tag = rawResId
                    setZOrderMediaOverlay(true)
                    setVideoURI(videoUri)
                    setOnPreparedListener { mp ->
                        mp.isLooping = true
                        mp.setVolume(0f, 0f)
                        val vw = mp.videoWidth.toFloat()
                        val vh = mp.videoHeight.toFloat()
                        if (vw > 0f && vh > 0f && width > 0 && height > 0) {
                            val screenRatio = width.toFloat() / height.toFloat()
                            val videoRatio = vw / vh
                            val scale = if (videoRatio > screenRatio) videoRatio / screenRatio else screenRatio / videoRatio
                            scaleX = scale
                            scaleY = scale
                        }
                        start()
                    }
                    videoViewRef = this
                }
            },
            update = { vv ->
                if (vv.tag != rawResId) {
                    vv.tag = rawResId
                    vv.stopPlayback()
                    vv.setVideoURI(videoUri)
                    vv.start()
                }
            }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.32f),
                            Color.Black.copy(alpha = 0.14f),
                            Color.Black.copy(alpha = 0.48f)
                        )
                    )
                )
        )
    }
}

@RawRes
private fun getThemeVideoRawRes(themeId: String): Int? = when (themeId) {
    "theme_vip_sharks" -> R.raw.theme_vip_sharks
    "theme_vip_orcas" -> R.raw.theme_vip_orcas
    "theme_vip_kraken" -> R.raw.theme_vip_kraken
    "theme_vip_sperm_whale" -> R.raw.theme_vip_sperm_whale
    "theme_vip_whaler" -> R.raw.theme_vip_whaler
    "theme_supporter_castaway_m" -> R.raw.theme_supporter_castaway_m
    "theme_supporter_castaway_f" -> R.raw.theme_supporter_castaway_f
    else -> null
}
