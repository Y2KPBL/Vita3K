package org.vita3k.emulator.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import org.vita3k.emulator.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SharksCombatThemeLayer(
    @DrawableRes backgroundRes: Int = R.drawable.theme_vip_sharks,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sharks_combat")
    val attackCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "attackCycle"
    )
    val waterFlow by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waterFlow"
    )
    val lungeIntensity = remember(attackCycle) {
        when {
            attackCycle < 0.35f -> -0.35f * sin((attackCycle / 0.35f) * PI.toFloat())
            attackCycle < 0.52f -> sin(((attackCycle - 0.35f) / 0.17f) * (PI.toFloat() / 2f))
            else -> cos(((attackCycle - 0.52f) / 0.48f) * (PI.toFloat() / 2f))
        }
    }
    val biteImpact = remember(attackCycle) {
        if (attackCycle in 0.48f..0.85f) {
            sin(((attackCycle - 0.48f) / 0.37f) * PI.toFloat()).coerceIn(0f, 1f)
        } else 0f
    }
    val particles = remember {
        val rng = Random(7741)
        List(44) { idx ->
            SharkParticle(
                angle = rng.nextFloat() * 2f * PI.toFloat(),
                radiusFactor = 0.15f + rng.nextFloat() * 0.75f,
                speed = 0.6f + rng.nextFloat() * 1.1f,
                size = 2f + rng.nextFloat() * 5f,
                isBlood = idx % 3 == 0
            )
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = backgroundRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val zoom = 1.07f + (lungeIntensity * 0.045f)
                    scaleX = zoom
                    scaleY = zoom
                    translationX = lungeIntensity * -18f
                    translationY = lungeIntensity * 10f
                    rotationZ = lungeIntensity * 1.4f
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.32f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.48f)
                        )
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bitePoint = Offset(w * 0.51f, h * 0.44f)
            for (ring in 0 until 3) {
                val ringRadius = w * (0.22f + ring * 0.11f) + (lungeIntensity * 14f)
                val startDeg = (waterFlow * 360f * if (ring % 2 == 0) 1f else -1f) + (ring * 75f)
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFFB3E5FC).copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.32f),
                            Color.Transparent
                        ),
                        center = bitePoint
                    ),
                    startAngle = startDeg,
                    sweepAngle = 145f,
                    useCenter = false,
                    topLeft = Offset(bitePoint.x - ringRadius, bitePoint.y - ringRadius * 0.72f),
                    size = Size(ringRadius * 2f, ringRadius * 1.44f),
                    style = Stroke(width = 3.5f + ring * 1.5f, cap = StrokeCap.Round)
                )
            }
            if (biteImpact > 0.01f) {
                drawCircle(
                    color = Color.White.copy(alpha = biteImpact * 0.28f),
                    radius = (1f - biteImpact * 0.4f) * (w * 0.28f),
                    center = bitePoint,
                    style = Stroke(width = 3f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color(0xFF991B1B).copy(alpha = biteImpact * 0.34f),
                            Color(0xFF7F1D1D).copy(alpha = biteImpact * 0.16f),
                            Color.Transparent
                        ),
                        center = bitePoint,
                        radius = w * 0.32f
                    ),
                    radius = w * 0.32f,
                    center = bitePoint
                )
            }
            particles.forEach { p ->
                val orbitAngle = p.angle + (waterFlow * 2f * PI.toFloat() * p.speed)
                val burstPush = if (p.isBlood) biteImpact * (w * 0.12f) else lungeIntensity * 16f
                val px = bitePoint.x + cos(orbitAngle) * ((w * 0.44f * p.radiusFactor) + burstPush)
                val py = bitePoint.y + sin(orbitAngle) * ((h * 0.36f * p.radiusFactor) + burstPush * 0.7f)
                if (p.isBlood) {
                    drawCircle(
                        color = Color(0xFF881337).copy(alpha = (0.28f + biteImpact * 0.35f).coerceIn(0f, 0.65f)),
                        radius = p.size * (1.2f + biteImpact * 0.6f),
                        center = Offset(px, py)
                    )
                } else {
                    val riseOffset = ((waterFlow * p.speed) % 1f) * 35f
                    drawCircle(
                        color = Color(0xFFE0F2FE).copy(alpha = 0.38f),
                        radius = p.size * 0.85f,
                        center = Offset(px, py - riseOffset),
                        style = Stroke(width = 1.3f)
                    )
                }
            }
        }
    }
}

private data class SharkParticle(
    val angle: Float,
    val radiusFactor: Float,
    val speed: Float,
    val size: Float,
    val isBlood: Boolean
)
