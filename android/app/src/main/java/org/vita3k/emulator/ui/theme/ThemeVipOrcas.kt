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
fun ThemeVipKraken(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resId = context.resources.getIdentifier("theme_ps_symbols", "drawable", context.packageName)

    val transition = rememberInfiniteTransition(label = "ps_kraken_anim")
    val glow by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "glow"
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
                        scaleX = 1.04f
                        scaleY = 1.04f
                        translationX = sin(glow) * 8f
                    }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0A1124), Color(0xFF14244B)))))
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until 12) {
                val px = (size.width * ((i + 0.5f) / 12f)) + sin(glow + i) * 25f
                val py = (size.height * ((i * 0.23f) % 1f))
                drawCircle(
                    color = Color(0xFF4FC3F7).copy(alpha = 0.20f),
                    radius = 4f + (i % 3) * 2f,
                    center = Offset(px, py)
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)))
    }
}

