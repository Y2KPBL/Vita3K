package org.vita3k.emulator.ui.theme

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
    val lifecycleOwner = LocalLifecycleOwner.current
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    DisposableEffect(lifecycleOwner, videoViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> videoViewRef?.pause()
                Lifecycle.Event.ON_RESUME -> videoViewRef?.start()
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
            factory = { ctx ->
                VideoView(ctx).apply {
                    tag = videoResId
                    setVideoURI(Uri.parse("android.resource://${ctx.packageName}/$videoResId"))
                    setOnPreparedListener { mediaPlayer ->
                        mediaPlayer.isLooping = true
                        mediaPlayer.setVolume(0f, 0f)
                        // Ajusta o vídeo para preencher a tela inteira (CenterCrop)
                        val videoRatio = mediaPlayer.videoWidth / mediaPlayer.videoHeight.toFloat()
                        val screenRatio = width / height.toFloat()
                        val scaleX = videoRatio / screenRatio
                        if (scaleX >= 1f) {
                            this.scaleX = scaleX
                        } else {
                            this.scaleY = 1f / scaleX
                        }
                        start()
                    }
                    videoViewRef = this
                }
            },
            update = { view ->
                if (view.tag != videoResId) {
                    view.tag = videoResId
                    view.setVideoURI(Uri.parse("android.resource://${context.packageName}/$videoResId"))
                    view.start()
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Película sutil para garantir leitura nítida dos textos e ícones por cima do vídeo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
        )
    }
}
