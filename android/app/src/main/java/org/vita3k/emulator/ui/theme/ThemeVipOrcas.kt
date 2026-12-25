package org.vita3k.emulator.ui.theme

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import org.vita3k.emulator.R
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ThemeVipOrcas(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "orcas_anim")
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "wave"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.theme_vip_orcas),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.06f
                    scaleY = 1.06f
                    translationX = sin(wave) * 12f
                    translationY = cos(wave) * 7f
                }
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until 16) {
                val fx = (size.width * ((i * 0.13f) % 1f)) + sin(wave + i) * 28f
                val fy = (size.height * 0.65f) + cos(wave * 1.5f + i) * 35f
                drawCircle(
                    color = Color.White.copy(alpha = 0.22f),
                    radius = 2f + (i % 4) * 1.8f,
                    center = Offset(fx, fy)
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
    }
}
