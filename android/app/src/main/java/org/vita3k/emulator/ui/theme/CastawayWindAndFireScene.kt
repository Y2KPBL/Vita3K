package org.vita3k.emulator.ui.theme

import androidx.annotation.DrawableRes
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
import kotlin.math.sin

@Composable
fun CastawayWindAndFireScene(
    @DrawableRes drawableResId: Int,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "castaway_anim")
    val windPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "wind"
    )
    val emberProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing)),
        label = "embers"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = drawableResId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.05f
                    scaleY = 1.05f
                    translationX = sin(windPhase) * 8f
                }
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (i in 0 until 18) {
                val factor = i / 18f
                val progress = (emberProgress + factor) % 1f
                val ex = (w * 0.65f) + sin(windPhase + i) * 60f - (progress * w * 0.25f)
                val ey = (h * 0.72f) - (progress * h * 0.45f)
                drawCircle(
                    color = Color(0xFFFF7043).copy(alpha = (1f - progress) * 0.45f),
                    radius = 2.5f + (i % 3) * 1.5f,
                    center = Offset(ex, ey)
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
    }
}
