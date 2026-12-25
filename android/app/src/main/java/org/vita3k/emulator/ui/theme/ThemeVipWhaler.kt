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
fun ThemeVipWhaler(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resId = context.resources.getIdentifier("theme_whaler_white_whale", "drawable", context.packageName)

    val transition = rememberInfiniteTransition(label = "whaler_anim")
    val swell by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(8500, easing = LinearEasing)),
        label = "swell"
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
                        rotationZ = sin(swell) * 0.6f
                        translationY = cos(swell) * 8f
                    }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0E1318), Color(0xFF1F2833)))))
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Névoa marinha e gotas de tempestade no mar escuro
            for (i in 0 until 14) {
                val sx = ((size.width * (i / 14f)) + sin(swell + i) * 40f + size.width) % size.width
                val sy = (size.height * 0.55f) + cos(swell + i) * 45f
                drawCircle(
                    color = Color(0xFFCFD8DC).copy(alpha = 0.16f),
                    radius = 3f + (i % 4) * 2.5f,
                    center = Offset(sx, sy)
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.36f)))
    }
}

