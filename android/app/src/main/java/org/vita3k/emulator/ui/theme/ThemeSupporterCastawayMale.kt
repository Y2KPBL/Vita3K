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
fun CastawayMaleThemeLayer(
    @DrawableRes backgroundRes: Int = R.drawable.theme_supporter_castaway_m,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "castaway_male")
    val windCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "windCycle"
    )
    val tideCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tideCycle"
    )
    val fireFlicker by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fireFlicker"
    )
    val windAngle = windCycle * 2f * PI.toFloat()
    val smokePuffs = remember {
        val rng = Random(7204)
        List(22) { idx ->
            SmokePuffParticle(idx / 22f, -0.15f - rng.nextFloat() * 0.14f, 14f + rng.nextFloat() * 18f, 17f + rng.nextFloat() * 19f, rng.nextFloat() * 2f * PI.toFloat())
        }
    }
    val embers = remember {
        val rng = Random(4815)
        List(18) {
            EmberSpark((rng.nextFloat() - 0.5f) * 0.08f, 0.7f + rng.nextFloat() * 0.9f, 1.8f + rng.nextFloat() * 2.5f, rng.nextFloat() * 2f * PI.toFloat())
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
                    scaleX = 1.04f
                    scaleY = 1.04f
                    translationX = sin(windAngle) * 4f
                    translationY = cos(windAngle) * 3f
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.24f), Color.Transparent, Color.Black.copy(alpha = 0.42f))
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val planeFirePos = Offset(w * 0.22f, h * 0.39f)
            val glowAlpha = 0.22f + fireFlicker * 0.15f
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFF97316).copy(alpha = glowAlpha), Color.Transparent), center = planeFirePos, radius = w * 0.15f),
                radius = w * 0.15f,
                center = planeFirePos
            )
            smokePuffs.forEach { puff ->
                val t = (windCycle + puff.progressOffset) % 1f
                val sx = planeFirePos.x + (t * w * puff.driftX) + sin(t * 6f + puff.phase) * puff.wobbleAmp
                val sy = planeFirePos.y - (t * h * 0.46f)
                val r = puff.baseRadius * (0.7f + t * 2.1f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF1F2937).copy(alpha = (sin(t * PI.toFloat()) * 0.26f).coerceIn(0f, 0.28f)), Color.Transparent), center = Offset(sx, sy), radius = r),
                    radius = r,
                    center = Offset(sx, sy)
                )
            }
            embers.forEach { e ->
                val t = (windCycle * e.speed + e.phase) % 1f
                drawCircle(
                    color = Color(0xFFFBBF24).copy(alpha = (1f - t) * 0.75f),
                    radius = e.size,
                    center = Offset(planeFirePos.x + (e.offsetX * w) - (t * w * 0.06f) + sin(t * 9f + e.phase) * 10f, planeFirePos.y - (t * h * 0.21f))
                )
            }
            listOf(Offset(w * 0.91f, h * 0.11f), Offset(w * 0.80f, h * 0.06f), Offset(w * 0.66f, h * 0.14f), Offset(w * 0.56f, h * 0.22f)).forEachIndexed { idx, anchor ->
                val sway = sin(windAngle * 1.5f + idx * 1.15f) * 24f
                val p = Path().apply { moveTo(anchor.x, anchor.y); quadraticTo(anchor.x - w * 0.06f + sway * 0.5f, anchor.y + h * 0.03f, anchor.x - w * 0.11f + sway, anchor.y + h * 0.08f) }
                drawPath(p, Color(0xFF1E3A1E).copy(alpha = 0.34f), style = Stroke(width = 7f, cap = StrokeCap.Round))
            }
            listOf(Offset(w * 0.655f, h * 0.49f), Offset(w * 0.685f, h * 0.50f), Offset(w * 0.715f, h * 0.48f), Offset(w * 0.642f, h * 0.71f), Offset(w * 0.728f, h * 0.72f)).forEachIndexed { idx, origin ->
                val flutter = sin(windAngle * 2.6f + idx * 1.3f) * 14f
                val lift = cos(windAngle * 2.1f + idx) * 6f
                val p = Path().apply { moveTo(origin.x, origin.y); quadraticTo(origin.x - w * 0.015f + flutter * 0.5f, origin.y + h * 0.018f - lift, origin.x - w * 0.028f + flutter, origin.y + h * 0.038f - lift * 1.3f) }
                drawPath(p, if (idx < 3) Color(0xFF8D7B68).copy(alpha = 0.62f) else Color(0xFF4A4E44).copy(alpha = 0.64f), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
            }
            val sx = tideCycle * (w * 0.055f)
            val sy = tideCycle * (h * 0.038f)
            val wave = Path().apply { moveTo(w * 0.14f + sx, h * 0.75f + sy); cubicTo(w * 0.31f + sx, h * 0.69f + sy, w * 0.47f + sx, h * 0.79f + sy, w * 0.60f + sx, h * 0.91f + sy) }
            drawPath(wave, Color.White.copy(alpha = 0.24f + tideCycle * 0.26f), style = Stroke(width = 10f + tideCycle * 6f, cap = StrokeCap.Round))
        }
    }
}

internal data class SmokePuffParticle(val progressOffset: Float, val driftX: Float, val wobbleAmp: Float, val baseRadius: Float, val phase: Float)
internal data class EmberSpark(val offsetX: Float, val speed: Float, val size: Float, val phase: Float)
