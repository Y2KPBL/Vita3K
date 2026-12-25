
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
fun CastawayWindAndFireScene(
    drawableName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)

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
                        translationX = sin(windPhase) * 8f
                    }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF1A1412), Color(0xFF2E1A12), Color(0xFF0B0E14))))
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Brasas e fumaça do avião em chamas ao longe + rajadas de vento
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
