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
fun WhalerHarpoonThemeLayer(
    @DrawableRes backgroundRes: Int = R.drawable.theme_vip_whaler,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "whaler_harpoon")
    val cycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "whalerCycle"
    )
    val seaWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "seaWave"
    )
    val harpoonFlight = remember(cycle) {
        when {
            cycle < 0.22f -> 0f
            cycle < 0.38f -> ((cycle - 0.22f) / 0.16f).coerceIn(0f, 1f)
            else -> 1f
        }
    }
    val strikeBloodIntensity = remember(cycle) {
        if (cycle in 0.38f..0.78f) sin(((cycle - 0.38f) / 0.40f) * PI.toFloat()).coerceIn(0f, 1f) else 0f
    }
    val diveProgress = remember(cycle) {
        when {
            cycle in 0.38f..0.85f -> sin(((cycle - 0.38f) / 0.47f) * (PI.toFloat() / 2f))
            cycle > 0.85f -> cos(((cycle - 0.85f) / 0.15f) * (PI.toFloat() / 2f))
            else -> 0f
        }
    }
    val waveAngle = seaWave * 2f * PI.toFloat()
    val bloodDroplets = remember {
        val rng = Random(8812)
        List(32) {
            HarpoonBloodDrop(
                vx = -0.3f + rng.nextFloat() * 0.9f,
                vy = 0.6f + rng.nextFloat() * 0.8f,
                size = 2.2f + rng.nextFloat() * 3.8f,
                delay = rng.nextFloat() * 0.25f
            )
        }
    }
    val waterSplashes = remember {
        val rng = Random(4419)
        List(30) {
            SeaSplashDrop(
                x = 0.08f + rng.nextFloat() * 0.48f,
                speed = 0.7f + rng.nextFloat() * 1.2f,
                size = 2.5f + rng.nextFloat() * 5f,
                offset = rng.nextFloat() * 2f * PI.toFloat()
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
                    scaleX = 1.08f + (diveProgress * 0.02f)
                    scaleY = 1.08f + (diveProgress * 0.02f)
                    translationX = -diveProgress * 18f + sin(waveAngle) * 6f
                    translationY = diveProgress * 22f + cos(waveAngle) * 7f
                    rotationZ = sin(waveAngle) * 1.1f - (diveProgress * 1.5f)
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.26f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.48f)
                        )
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val handPos = Offset(w * 0.65f, h * 0.43f)
            val whaleTarget = Offset(w * 0.31f - (diveProgress * 16f), h * 0.42f + (diveProgress * 22f))
            if (cycle in 0.20f..0.94f) {
                val fadeOut = if (cycle > 0.86f) (1f - (cycle - 0.86f) / 0.08f).coerceIn(0f, 1f) else 1f
                val arcLift = sin(harpoonFlight * PI.toFloat()) * (h * 0.07f)
                val tipX = handPos.x + (whaleTarget.x - handPos.x) * harpoonFlight
                val tipY = handPos.y + (whaleTarget.y - handPos.y) * harpoonFlight - arcLift
                val embeddedDepth = if (harpoonFlight >= 1f) 16f else 0f
                val shaftVibration = if (harpoonFlight >= 1f) sin(cycle * 40f * PI.toFloat()) * (strikeBloodIntensity * 4f) else 0f
                val dist = kotlin.math.hypot(whaleTarget.x - handPos.x, whaleTarget.y - handPos.y).coerceAtLeast(1f)
                val ux = (whaleTarget.x - handPos.x) / dist
                val uy = (whaleTarget.y - handPos.y) / dist
                val tipPos = Offset(tipX + ux * embeddedDepth, tipY + uy * embeddedDepth)
                val tailPos = Offset(tipPos.x - ux * (w * 0.14f), tipPos.y - uy * (w * 0.14f) + shaftVibration)
                val ropePath = Path().apply {
                    moveTo(w * 0.67f, h * 0.56f)
                    quadraticTo((w * 0.67f + tailPos.x) * 0.5f, maxOf(h * 0.56f, tailPos.y) + 38f * (1f - harpoonFlight * 0.5f), tailPos.x, tailPos.y)
                }
                drawPath(ropePath, Color(0xFFD6C7B2).copy(alpha = 0.72f * fadeOut), style = Stroke(width = 2.2f))
                drawLine(Color(0xFF4A3525).copy(alpha = 0.95f * fadeOut), tailPos, tipPos, strokeWidth = 4.5f, cap = StrokeCap.Round)
                if (harpoonFlight < 1f) {
                    drawCircle(Color(0xFFCBD5E1).copy(alpha = 0.95f * fadeOut), radius = 5.5f, center = tipPos)
                }
            }
            if (strikeBloodIntensity > 0.01f) {
                val impactTime = ((cycle - 0.38f) / 0.40f).coerceIn(0f, 1f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFDC2626).copy(alpha = strikeBloodIntensity * 0.65f), Color.Transparent), center = whaleTarget, radius = 38f),
                    radius = 38f,
                    center = whaleTarget
                )
                bloodDroplets.forEach { drop ->
                    val localT = ((impactTime - drop.delay) / (1f - drop.delay)).coerceIn(0f, 1f)
                    if (localT > 0f) {
                        val sprayX = whaleTarget.x + (drop.vx * w * 0.11f * localT)
                        val sprayY = whaleTarget.y - (drop.vy * h * 0.16f * localT) + (0.5f * h * 0.34f * localT * localT)
                        drawCircle(Color(0xFFB91C1C).copy(alpha = ((1f - localT) * 0.85f).coerceIn(0f, 0.9f)), radius = drop.size, center = Offset(sprayX, sprayY))
                    }
                }
            }
            waterSplashes.forEach { sp ->
                val progress = (seaWave * sp.speed + sp.offset) % 1f
                drawCircle(
                    color = Color.White.copy(alpha = (0.30f + diveProgress * 0.30f) * sin(progress * PI.toFloat())),
                    radius = sp.size,
                    center = Offset((sp.x * w) + cos(progress * 2f * PI.toFloat()) * 14f, (h * 0.64f) - sin(progress * PI.toFloat()) * (28f + diveProgress * 26f))
                )
            }
        }
    }
}

private data class HarpoonBloodDrop(val vx: Float, val vy: Float, val size: Float, val delay: Float)
private data class SeaSplashDrop(val x: Float, val speed: Float, val size: Float, val offset: Float)
