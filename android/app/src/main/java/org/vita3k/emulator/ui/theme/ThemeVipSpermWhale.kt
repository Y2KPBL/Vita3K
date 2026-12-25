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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import kotlin.math.sin

@Composable
fun ThemeVipSpermWhale(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resId = context.resources.getIdentifier("theme_sperm_whale_squid", "drawable", context.packageName)

    val transition = rememberInfiniteTransition(label = "sperm_whale_anim")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing)),
        label = "pulse"
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (resId != 0) {
            Image(
                painter = painterResource(id = resId),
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
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF070D14), Color(0xFF141E2B)))))
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Bolhas abissais subindo nas profundezas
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

