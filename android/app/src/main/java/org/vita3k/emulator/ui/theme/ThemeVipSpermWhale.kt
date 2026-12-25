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
fun SpermWhaleVsGiantSquidThemeLayer(
    @DrawableRes backgroundRes: Int = R.drawable.theme_vip_sperm_whale,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sperm_whale_vs_squid")
    val struggleCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "struggleCycle"
    )
    val abyssCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "abyssCycle"
    )
    val biteSnap = remember(struggleCycle) {
        if (struggleCycle in 0.45f..0.72f) {
            sin(((struggleCycle - 0.45f) / 0.27f) * PI.toFloat()).coerceIn(0f, 1f)
        } else 0f
    }
    val swimAngle = struggleCycle * 2f * PI.toFloat()
    val squidTentacles = remember {
        listOf(
            SquidArmSpec(0.62f, 0.44f, 0.21f, 0.27f, 0.9f, 0.3f, 24f, 28f, 44f),
            SquidArmSpec(0.61f, 0.48f, 0.34f, 0.43f, 1.45f, 1.6f, 26f, 22f, 30f),
            SquidArmSpec(0.62f, 0.54f, 0.41f, 0.63f, 1.9f, 2.8f, 22f, 32f, 24f),
            SquidArmSpec(0.63f, 0.59f, 0.42f, 0.94f, 1.15f, 4.1f, 25f, 48f, 26f),
            SquidArmSpec(0.66f, 0.61f, 0.64f, 0.97f, 1.6f, 5.0f, 23f, 52f, 30f),
            SquidArmSpec(0.70f, 0.57f, 0.89f, 0.85f, 0.75f, 3.5f, 21f, 36f, 38f)
        )
    }
    val particles = remember {
        val rng = Random(5529)
        List(54) { idx ->
            AbyssBattleParticle(
                angle = rng.nextFloat() * 2f * PI.toFloat(),
                speed = 0.5f + rng.nextFloat() * 1.1f,
                size = 2f + rng.nextFloat() * 4.5f,
                spread = 0.2f + rng.nextFloat() * 0.8f,
                type = idx % 3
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
                    val zoom = 1.07f + (biteSnap * 0.025f)
                    scaleX = zoom
                    scaleY = zoom
                    translationX = (sin(swimAngle) * 14f) + (biteSnap * 10f)
                    translationY = (cos(swimAngle * 2f) * 8f) - (biteSnap * 7f)
                    rotationZ = sin(struggleCycle * 18f * PI.toFloat()) * (biteSnap * 1.4f)
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.30f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.52f)
                        )
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val whaleMouthPoint = Offset(w * 0.43f, h * 0.62f)
            val whaleBackWound = Offset(w * 0.33f, h * 0.46f)
            val squidHeadWound = Offset(w * 0.61f, h * 0.51f)
            squidTentacles.forEachIndexed { idx, arm ->
                val tAngle = (abyssCycle * 2f * PI.toFloat() * arm.freq) + arm.phase
                val biteJitter = if (idx == 2) biteSnap * 22f * sin(struggleCycle * 24f * PI.toFloat()) else 0f
                val waveX1 = sin(tAngle) * arm.ampX
                val waveY1 = cos(tAngle * 1.3f) * arm.ampY
                val waveX2 = cos(tAngle * 1.6f + arm.phase) * (arm.ampX * 1.2f) + biteJitter
                val waveY2 = sin(tAngle * 1.2f + arm.phase) * (arm.ampY * 1.2f)
                val p0 = Offset(w * arm.originX, h * arm.originY)
                val p3 = Offset(w * arm.tipX + waveX2, h * arm.tipY + waveY2)
                val p1 = Offset(p0.x + (p3.x - p0.x) * 0.35f + waveX1, p0.y + (p3.y - p0.y) * 0.35f + waveY1)
                val p2 = Offset(p0.x + (p3.x - p0.x) * 0.72f - waveX1 * 0.8f, p0.y + (p3.y - p0.y) * 0.72f - waveY1 * 0.8f)
                drawSquidTentacle(p0, p1, p2, p3, arm.thickness)
            }
            val bloodPulse = 0.22f + biteSnap * 0.28f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF991B1B).copy(alpha = bloodPulse), Color.Transparent),
                    center = whaleMouthPoint,
                    radius = w * 0.20f
                ),
                radius = w * 0.20f,
                center = whaleMouthPoint
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF881337).copy(alpha = bloodPulse * 0.9f), Color.Transparent),
                    center = squidHeadWound,
                    radius = w * 0.18f
                ),
                radius = w * 0.18f,
                center = squidHeadWound
            )
            particles.forEach { p ->
                val flow = (abyssCycle * p.speed + p.angle) % 1f
                when (p.type) {
                    0 -> {
                        val origin = if (p.spread > 0.5f) whaleMouthPoint else whaleBackWound
                        drawCircle(
                            color = Color(0xFF991B1B).copy(alpha = ((1f - flow) * (0.38f + biteSnap * 0.30f)).coerceIn(0f, 0.68f)),
                            radius = p.size * (1.0f + flow * 0.75f),
                            center = Offset(
                                origin.x - (flow * w * 0.13f * p.spread) + sin(flow * 8f + p.angle) * 12f,
                                origin.y - (flow * h * 0.10f) + cos(flow * 6f) * 10f
                            )
                        )
                    }
                    1 -> drawCircle(
                        color = Color(0xFF701A75).copy(alpha = ((1f - flow) * (0.36f + biteSnap * 0.28f)).coerceIn(0f, 0.65f)),
                        radius = p.size * (0.95f + flow * 0.7f),
                        center = Offset(
                            squidHeadWound.x + (flow * w * 0.12f * p.spread) + cos(flow * 7f + p.angle) * 14f,
                            squidHeadWound.y + (flow * h * 0.11f) - sin(flow * 5f) * 9f
                        )
                    )
                    else -> drawCircle(
                        color = Color(0xFFBAE6FD).copy(alpha = 0.32f),
                        radius = p.size * 0.75f,
                        center = Offset(((p.angle / (2f * PI.toFloat())) * w + sin(flow * 6f) * 16f + w) % w, (1f - flow) * h),
                        style = Stroke(width = 1.2f)
                    )
                }
            }
        }
    }
}

private data class SquidArmSpec(
    val originX: Float, val originY: Float, val tipX: Float, val tipY: Float,
    val freq: Float, val phase: Float, val thickness: Float, val ampX: Float, val ampY: Float
)

private data class AbyssBattleParticle(
    val angle: Float, val speed: Float, val size: Float, val spread: Float, val type: Int
)
private fun DrawScope.drawSquidTentacle(p0: Offset, p1: Offset, p2: Offset, p3: Offset, baseThickness: Float) {
    val steps = 18
    val leftPts = ArrayList<Offset>(steps + 1)
    val rightPts = ArrayList<Offset>(steps + 1)
    val centerPts = ArrayList<Offset>(steps + 1)
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val pt = evalSquidBezier(p0, p1, p2, p3, t)
        val tan = evalSquidTangent(p0, p1, p2, p3, t)
        val len = kotlin.math.hypot(tan.x, tan.y).coerceAtLeast(0.001f)
        val r = baseThickness * (1f - t * 0.88f)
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
    drawPath(path, Color.Black.copy(alpha = 0.32f))
    drawPath(path, Brush.linearGradient(listOf(Color(0xFF4A1D18).copy(alpha = 0.85f), Color(0xFFB4533C).copy(alpha = 0.78f)), p0, p3))
    for (i in 2 until steps step 2) {
        val t = i / steps.toFloat()
        drawCircle(Color(0xFFE7C6B8).copy(alpha = 0.62f), ((baseThickness * 0.22f) * (1f - t * 0.82f)).coerceAtLeast(1.6f), Offset((centerPts[i].x + rightPts[i].x) * 0.5f, (centerPts[i].y + rightPts[i].y) * 0.5f))
    }
}

private fun evalSquidBezier(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    return Offset(
        uu * u * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + tt * t * p3.x,
        uu * u * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + tt * t * p3.y
    )
}

private fun evalSquidTangent(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        3f * u * u * (p1.x - p0.x) + 6f * u * t * (p2.x - p1.x) + 3f * t * t * (p3.x - p2.x),
        3f * u * u * (p1.y - p0.y) + 6f * u * t * (p2.y - p1.y) + 3f * t * t * (p3.y - p2.y)
    )
}
