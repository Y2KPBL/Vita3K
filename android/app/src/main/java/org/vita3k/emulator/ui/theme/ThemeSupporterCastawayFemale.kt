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
fun CastawayFemaleThemeLayer(
    @DrawableRes backgroundRes: Int = R.drawable.theme_supporter_castaway_f,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "castaway_female")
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
            animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tideCycle"
    )
    val fireFlicker by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fireFlicker"
    )
    val windAngle = windCycle * 2f * PI.toFloat()
    val smokePuffs = remember {
        val rng = Random(6102)
        List(22) { idx ->
            SmokePuffParticle(idx / 22f, -0.14f - rng.nextFloat() * 0.14f, 14f + rng.nextFloat() * 18f, 18f + rng.nextFloat() * 20f, rng.nextFloat() * 2f * PI.toFloat())
        }
    }
    val embers = remember {
        val rng = Random(3391)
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
            val planeFirePos = Offset(w * 0.21f, h * 0.43f)
            val hairOriginPos = Offset(w * 0.732f, h * 0.235f)
            val glowAlpha = 0.22f + fireFlicker * 0.14f
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFF97316).copy(alpha = glowAlpha), Color.Transparent), center = planeFirePos, radius = w * 0.16f),
                radius = w * 0.16f,
                center = planeFirePos
            )
            smokePuffs.forEach { puff ->
                val t = (windCycle + puff.progressOffset) % 1f
                val sx = planeFirePos.x + (t * w * puff.driftX) + sin(t * 6f + puff.phase) * puff.wobbleAmp
                val sy = planeFirePos.y - (t * h * 0.48f)
                val r = puff.baseRadius * (0.7f + t * 2.2f)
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
                    center = Offset(planeFirePos.x + (e.offsetX * w) - (t * w * 0.06f) + sin(t * 9f + e.phase) * 10f, planeFirePos.y - (t * h * 0.22f))
                )
            }
            listOf(Offset(w * 0.90f, h * 0.12f), Offset(w * 0.81f, h * 0.07f), Offset(w * 0.67f, h * 0.15f), Offset(w * 0.57f, h * 0.23f)).forEachIndexed { idx, anchor ->
                val sway = sin(windAngle * 1.5f + idx * 1.1f) * 24f
                val p = Path().apply { moveTo(anchor.x, anchor.y); quadraticTo(anchor.x - w * 0.06f + sway * 0.5f, anchor.y + h * 0.03f, anchor.x - w * 0.11f + sway, anchor.y + h * 0.08f) }
                drawPath(p, Color(0xFF1E3A1E).copy(alpha = 0.34f), style = Stroke(width = 7f, cap = StrokeCap.Round))
            }
            for (strand in 0 until 5) {
                val gust = sin(windAngle * 2.2f + strand * 0.75f) * 15f
                val lift = cos(windAngle * 1.8f + strand) * 7f
                val start = Offset(hairOriginPos.x, hairOriginPos.y + strand * 3.5f)
                val p = Path().apply { moveTo(start.x, start.y); quadraticTo(start.x - w * 0.022f + gust * 0.5f, start.y + h * 0.025f - lift, start.x - w * 0.042f + gust, start.y + h * 0.065f - lift * 1.4f) }
                drawPath(p, Color(0xFF3E2723).copy(alpha = 0.70f), style = Stroke(width = 2.6f, cap = StrokeCap.Round))
            }
            val sx = tideCycle * (w * 0.055f)
            val sy = tideCycle * (h * 0.038f)
            val wave = Path().apply { moveTo(w * 0.14f + sx, h * 0.76f + sy); cubicTo(w * 0.32f + sx, h * 0.70f + sy, w * 0.48f + sx, h * 0.80f + sy, w * 0.62f + sx, h * 0.92f + sy) }
            drawPath(wave, Color.White.copy(alpha = 0.24f + tideCycle * 0.26f), style = Stroke(width = 10f + tideCycle * 6f, cap = StrokeCap.Round))
        }
    }
}
