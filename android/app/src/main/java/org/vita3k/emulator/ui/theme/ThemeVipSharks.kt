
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
fun ThemeVipSharks(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resId = context.resources.getIdentifier("theme_whale_pod", "drawable", context.packageName)

    val transition = rememberInfiniteTransition(label = "pod_anim")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(9500, easing = LinearEasing)),
        label = "drift"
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
                        translationX = cos(drift) * 10f
                        translationY = sin(drift) * 5f
                    }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF091826), Color(0xFF132D46)))))
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Raios de luz solar atravessando o oceano
            for (i in 0 until 6) {
                val rx = size.width * (0.15f + i * 0.14f) + sin(drift + i) * 30f
                drawLine(
                    color = Color(0xFF81D4FA).copy(alpha = 0.08f),
                    start = Offset(rx, 0f),
                    end = Offset(rx - 80f, size.height),
                    strokeWidth = 28f
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.34f)))
    }
}
