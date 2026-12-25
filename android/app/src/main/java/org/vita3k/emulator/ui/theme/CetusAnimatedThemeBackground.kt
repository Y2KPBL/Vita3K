package org.vita3k.emulator.ui.theme

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

    key(videoResId) {
        val lifecycleOwner = LocalLifecycleOwner.current
        var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

        DisposableEffect(lifecycleOwner, mediaPlayerRef) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE,
                    Lifecycle.Event.ON_STOP -> {
                        runCatching {
                            if (mediaPlayerRef?.isPlaying == true) {
                                mediaPlayerRef?.pause()
                            }
                        }
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        runCatching {
                            if (mediaPlayerRef?.isPlaying == false) {
                                mediaPlayerRef?.start()
                            }
                        }
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                runCatching {
                    mediaPlayerRef?.stop()
                    mediaPlayerRef?.release()
                }
                mediaPlayerRef = null
            }
        }

        fun applyCenterCrop(textureView: TextureView, videoWidth: Int, videoHeight: Int) {
            val viewWidth = textureView.width.toFloat()
            val viewHeight = textureView.height.toFloat()
            if (viewWidth <= 0f || viewHeight <= 0f || videoWidth <= 0 || videoHeight <= 0) return

            val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
            val viewRatio = viewWidth / viewHeight

            var scaleX = 1f
            var scaleY = 1f
            if (videoRatio > viewRatio) {
                scaleX = videoRatio / viewRatio
            } else {
                scaleY = viewRatio / videoRatio
            }

            val matrix = Matrix()
            matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
            textureView.setTransform(matrix)
        }

        Box(modifier = modifier.fillMaxSize()) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        val textureView = this
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                                val surface = Surface(surfaceTexture)
                                val mp = MediaPlayer().apply {
                                    setDataSource(ctx, Uri.parse("android.resource://${ctx.packageName}/$videoResId"))
                                    setSurface(surface)
                                    isLooping = true
                                    setVolume(0f, 0f)
                                    setOnPreparedListener { preparedMp ->
                                        applyCenterCrop(textureView, preparedMp.videoWidth, preparedMp.videoHeight)
                                        preparedMp.start()
                                    }
                                    prepareAsync()
                                }
                                mediaPlayerRef = mp
                            }

                            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                                mediaPlayerRef?.let { mp ->
                                    applyCenterCrop(textureView, mp.videoWidth, mp.videoHeight)
                                }
                            }

                            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                runCatching {
                                    mediaPlayerRef?.stop()
                                    mediaPlayerRef?.release()
                                }
                                mediaPlayerRef = null
                                return true
                            }

                            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            )
        }
    }
}
