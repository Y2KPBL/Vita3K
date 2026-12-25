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
import kotlin.math.sin

@Composable
fun ThemeVipSpermWhale(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "sperm_whale_anim")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing)),
        label = "pulse"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.theme_vip_sperm_whale),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.05f
                    scaleY = 1.05f
                    translationY = sin(pulse) * 9f
                }
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until 15) {
                val progress = ((pulse / (2f * Math.PI.toFloat())) + (i / 15f)) % 1f
                val bx = (size.width * ((i * 0.19f) % 1f)) + sin(pulse + i) * 20f
                val by = size.height * (1f - progress)
                drawCircle(
                    color = Color(0xFF90CAF9).copy(alpha = 0.18f),
                    radius = 2f + (i % 3) * 2f,
                    center = Offset(bx, by)
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)))
    }
}
