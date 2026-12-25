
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
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ThemeVipOrcas(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resId = context.resources.getIdentifier("theme_orca_strike", "drawable", context.packageName)

    val transition = rememberInfiniteTransition(label = "orcas_anim")
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "wave"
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
                        scaleX = 1.06f
                        scaleY = 1.06f
                        translationX = sin(wave) * 12f
                        translationY = cos(wave) * 7f
                    }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0A141D), Color(0xFF15293B)))))
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Espuma e respingos d'água do salto das orcas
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
