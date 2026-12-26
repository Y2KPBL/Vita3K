package org.vita3k.emulator.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import org.vita3k.emulator.R

@Composable
fun CetusAnimatedThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier
) {
    val imageResId: Int? = remember(themeId) {
        when (themeId) {
            "theme_supporter_castaway_f" -> R.drawable.theme_supporter_castaway_f
            "theme_supporter_castaway_m" -> R.drawable.theme_supporter_castaway_m
            "theme_vip_kraken" -> R.drawable.theme_vip_kraken
            "theme_vip_orcas" -> R.drawable.theme_vip_orcas
            "theme_vip_sharks" -> R.drawable.theme_vip_sharks
            "theme_vip_sperm_whale" -> R.drawable.theme_vip_sperm_whale
            "theme_vip_whaler" -> R.drawable.theme_vip_whaler
            else -> null
        }
    }

    if (imageResId == null) return

    val infiniteTransition = rememberInfiniteTransition(label = "theme_bg_anim")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "theme_progress"
    )

    val particles = remember(themeId) {
        val random = Random(themeId.hashCode())
        List(30) {
            Triple(
                random.nextFloat(),
                random.nextFloat(),
                2f + random.nextFloat() * 4f
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val zoom = 1.04f + 0.03f * sin(progress * 2f * PI.toFloat())
        Image(
            painter = painterResource(id = imageResId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                }
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val angle = progress * 2f * PI.toFloat()
            particles.forEachIndexed { i, (rx, ry, radius) ->
                val y = ((ry - progress * (0.6f + (i % 3) * 0.3f)) % 1f + 1f) % 1f * h
                val x = rx * w + sin(angle + i) * 14f
                drawCircle(
                    color = Color.White.copy(alpha = 0.30f),
                    radius = radius,
                    center = Offset(x, y)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
        )
    }
}
