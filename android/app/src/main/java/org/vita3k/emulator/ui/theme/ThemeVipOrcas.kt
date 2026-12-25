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
fun OrcasEncirclingWhalesThemeLayer(
    @DrawableRes backgroundRes: Int = R.drawable.theme_vip_orcas,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orcas_encircling")
    val patrolCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "patrolCycle"
    )
    val swimPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swimPulse"
    )
    val podAngle = patrolCycle * 2f * PI.toFloat()
    val particles = remember {
        val rng = Random(3094)
        List(48) { idx ->
            OrcaSceneParticle(
                angle = rng.nextFloat() * 2f * PI.toFloat(),
                orbitFactor = 0.65f + rng.nextFloat() * 0.45f,
                speed = 0.6f + rng.nextFloat() * 0.9f,
                size = 2f + rng.nextFloat() * 4.2f,
                kind = if (idx % 3 == 0) 1 else 0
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
                    val zoom = 1.07f + (swimPulse * 0.018f)
                    scaleX = zoom
                    scaleY = zoom
                    translationX = sin(podAngle) * 14f
                    translationY = cos(podAngle * 2f) * 9f
                    rotationZ = sin(podAngle) * 0.9f
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.28f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.48f)
                        )
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val familyCenter = Offset(w * 0.49f, h * 0.48f)
            for (i in 0 until 5) {
                val sway = sin((patrolCycle * 2f * PI + i * 1.1f).toFloat()) * (w * 0.035f)
                val topX = w * (0.16f + i * 0.17f) + sway
                val rayPath = Path().apply {
                    moveTo(topX - w * 0.025f, 0f)
                    lineTo(topX + w * 0.025f, 0f)
                    lineTo(topX + w * 0.12f, h * 0.88f)
                    lineTo(topX - w * 0.07f, h * 0.88f)
                    close()
                }
                drawPath(
                    path = rayPath,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFBAE6FD).copy(alpha = 0.08f + swimPulse * 0.035f), Color.Transparent)
                    )
                )
            }
            for (ring in 0 until 2) {
                val rx = w * (0.37f + ring * 0.08f)
                val ry = h * (0.29f + ring * 0.07f)
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFFE0F2FE).copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.30f),
                            Color.Transparent
                        ),
                        center = familyCenter
                    ),
                    startAngle = (patrolCycle * 360f) + (ring * 180f),
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(familyCenter.x - rx, familyCenter.y - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 3f, cap = StrokeCap.Round)
                )
            }
            val woundRight = Offset(w * 0.67f, h * 0.45f)
            val woundLeft = Offset(w * 0.34f, h * 0.42f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFF991B1B).copy(alpha = 0.24f + swimPulse * 0.10f),
                        Color(0xFF7F1D1D).copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = woundRight,
                    radius = w * 0.16f
                ),
                radius = w * 0.16f,
                center = woundRight
            )
            particles.forEach { p ->
                if (p.kind == 1) {
                    val flow = (patrolCycle * p.speed + p.angle) % 1f
                    val origin = if (p.size > 3.8f) woundRight else woundLeft
                    drawCircle(
                        color = Color(0xFF881337).copy(alpha = ((1f - flow) * 0.48f).coerceIn(0f, 0.5f)),
                        radius = p.size * (0.9f + flow * 0.7f),
                        center = Offset(
                            origin.x + (flow * w * 0.14f) + sin(flow * 7f + p.angle) * 10f,
                            origin.y - (flow * h * 0.11f) + cos(flow * 5f) * 8f
                        )
                    )
                } else {
                    val orbitAngle = p.angle + (patrolCycle * 2f * PI.toFloat() * p.speed)
                    drawCircle(
                        color = Color(0xFFE0F2FE).copy(alpha = 0.34f),
                        radius = p.size * 0.75f,
                        center = Offset(
                            familyCenter.x + cos(orbitAngle) * (w * 0.41f * p.orbitFactor),
                            familyCenter.y + sin(orbitAngle) * (h * 0.33f * p.orbitFactor)
                        ),
                        style = Stroke(width = 1.2f)
                    )
                }
            }
        }
    }
}

private data class OrcaSceneParticle(
    val angle: Float, val orbitFactor: Float, val speed: Float, val size: Float, val kind: Int
)
