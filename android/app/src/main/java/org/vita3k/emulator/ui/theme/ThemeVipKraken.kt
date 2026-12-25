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
fun KrakenGalleonThemeLayer(
    @DrawableRes backgroundRes: Int = R.drawable.theme_vip_kraken,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "kraken_galleon")
    val seaCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "seaCycle"
    )
    val tentacleCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tentacleCycle"
    )
    val angle1 = seaCycle * 2f * PI.toFloat()
    val angle2 = tentacleCycle * 2f * PI.toFloat()
    val tentacles = remember {
        listOf(
            KrakenTentacleSpec(0.24f, 1.04f, 0.45f, 0.56f, 1.0f, 0.2f, 34f, 48f),
            KrakenTentacleSpec(0.42f, 1.05f, 0.57f, 0.44f, 1.45f, 1.7f, 30f, 56f),
            KrakenTentacleSpec(0.16f, 0.82f, 0.41f, 0.22f, 0.85f, 3.1f, 26f, 64f),
            KrakenTentacleSpec(0.88f, 1.02f, 0.72f, 0.52f, 1.25f, 4.4f, 28f, 44f),
            KrakenTentacleSpec(0.66f, 1.05f, 0.64f, 0.60f, 1.7f, 5.3f, 24f, 36f),
            KrakenTentacleSpec(0.31f, 1.03f, 0.52f, 0.70f, 1.15f, 2.5f, 32f, 52f)
        )
    }
    val seaSpray = remember {
        val rng = Random(9182)
        List(38) {
            SeaSprayParticle(
                x = rng.nextFloat(),
                y = 0.68f + rng.nextFloat() * 0.32f,
                speed = 0.7f + rng.nextFloat() * 1.3f,
                size = 2f + rng.nextFloat() * 4.5f,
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
                    scaleX = 1.08f
                    scaleY = 1.08f
                    rotationZ = (sin(angle1) * 1.65f) + (cos(angle2) * 0.65f)
                    translationX = sin(angle1 + 0.8f) * 9f
                    translationY = (cos(angle1) * 12f) + (sin(angle2) * 5f)
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.34f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.52f)
                        )
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val flashAlpha = when {
                seaCycle in 0.14f..0.165f -> 0.24f
                seaCycle in 0.175f..0.19f -> 0.14f
                seaCycle in 0.68f..0.705f -> 0.20f
                else -> 0f
            }
            if (flashAlpha > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFE0F2FE).copy(alpha = flashAlpha), Color.Transparent),
                        center = Offset(w * 0.32f, h * 0.18f),
                        radius = w * 0.65f
                    )
                )
            }
            tentacles.forEachIndexed { index, spec ->
                val tAngle = (tentacleCycle * 2f * PI.toFloat() * spec.freq) + spec.phase
                val climbExtension = 0.72f + 0.28f * sin(tAngle * 0.7f + index)
                val wave1 = sin(tAngle) * spec.swayAmp
                val wave2 = cos(tAngle * 1.35f + spec.phase) * (spec.swayAmp * 1.25f)
                val p0 = Offset(w * spec.baseX, h * spec.baseY)
                val p3 = Offset(w * spec.tipX + wave2, h * spec.tipY + (1f - climbExtension) * (h * 0.18f))
                val p1 = Offset(p0.x + (p3.x - p0.x) * 0.32f + wave1, p0.y + (p3.y - p0.y) * 0.38f)
                val p2 = Offset(p0.x + (p3.x - p0.x) * 0.72f - wave1 * 0.85f, p0.y + (p3.y - p0.y) * 0.70f)
                drawArticulatedTentacle(p0, p1, p2, p3, spec.thickness)
            }
            seaSpray.forEach { s ->
                val progress = (seaCycle * s.speed + s.offset) % 1f
                val sx = ((s.x * w) + cos(progress * 2f * PI.toFloat()) * 22f + w) % w
                val sy = (s.y * h) - sin(progress * PI.toFloat()) * 26f
                drawCircle(
                    color = Color(0xFFE2E8F0).copy(alpha = 0.22f + sin(progress * PI.toFloat()) * 0.32f),
                    radius = s.size,
                    center = Offset(sx, sy)
                )
            }
        }
    }
}

private data class KrakenTentacleSpec(
    val baseX: Float, val baseY: Float, val tipX: Float, val tipY: Float,
    val freq: Float, val phase: Float, val thickness: Float, val swayAmp: Float
)

private data class SeaSprayParticle(
    val x: Float, val y: Float, val speed: Float, val size: Float, val offset: Float
)
private fun DrawScope.drawArticulatedTentacle(p0: Offset, p1: Offset, p2: Offset, p3: Offset, baseThickness: Float) {
    val steps = 20
    val leftPts = ArrayList<Offset>(steps + 1)
    val rightPts = ArrayList<Offset>(steps + 1)
    val centerPts = ArrayList<Offset>(steps + 1)
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val pt = evalKrakenBezier(p0, p1, p2, p3, t)
        val tan = evalKrakenTangent(p0, p1, p2, p3, t)
        val len = kotlin.math.hypot(tan.x, tan.y).coerceAtLeast(0.001f)
        val r = baseThickness * (1f - t * 0.86f)
        centerPts.add(pt)
        leftPts.add(Offset(pt.x + (-tan.y / len) * r, pt.y + (tan.x / len) * r))
        rightPts.add(Offset(pt.x - (-tan.y / len) * r, pt.y - (tan.x / len) * r))
    }
    val path = Path().apply {
        moveTo(leftPts[0].x, leftPts[0].y)
        for (i in 1..steps) lineTo(leftPts[i].x, leftPts[i].y)
        for (i in steps downTo 0) lineTo(rightPts[i].x, rightPts[i].y)
        close()
    }
    drawPath(path, Color.Black.copy(alpha = 0.35f))
    drawPath(path, Brush.linearGradient(listOf(Color(0xFF2B1618).copy(alpha = 0.88f), Color(0xFF7C3F3B).copy(alpha = 0.82f)), p0, p3))
    for (i in 2 until steps step 2) {
        val t = i / steps.toFloat()
        drawCircle(Color(0xFFD6B4A8).copy(alpha = 0.65f), ((baseThickness * 0.22f) * (1f - t * 0.8f)).coerceAtLeast(1.8f), Offset((centerPts[i].x + leftPts[i].x) * 0.5f, (centerPts[i].y + leftPts[i].y) * 0.5f))
    }
}

private fun evalKrakenBezier(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    return Offset(
        uu * u * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + tt * t * p3.x,
        uu * u * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + tt * t * p3.y
    )
}

private fun evalKrakenTangent(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        3f * u * u * (p1.x - p0.x) + 6f * u * t * (p2.x - p1.x) + 3f * t * t * (p3.x - p2.x),
        3f * u * u * (p1.y - p0.y) + 6f * u * t * (p2.y - p1.y) + 3f * t * t * (p3.y - p2.y)
    )
}
