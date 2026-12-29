package org.vita3k.emulator.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CetusNicknameWithBadges(
    nickname: String,
    isVip: Boolean,
    isSupporter: Boolean,
    isDev: Boolean,
    trophyLevel: Int = 1,
    textColor: Color = Color.White,
    fontSize: TextUnit = 13.sp,
    modifier: Modifier = Modifier
) {
        val effectiveDev = isDev || nickname.removePrefix("@").equals("Y2KPBL", ignoreCase = true)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = if (nickname.startsWith("@")) nickname else "@$nickname",
            color = when {
                effectiveDev -> Color(0xFFE2E8F0)
                isVip && isSupporter -> Color(0xFFFFDF73)
                isVip -> Color(0xFFFFD700)
                isSupporter -> Color(0xFF38BDF8)
                else -> textColor
            },
            fontSize = fontSize,
            fontWeight = if (effectiveDev || isVip || isSupporter) FontWeight.Bold else FontWeight.Medium
        )

        when {
            effectiveDev -> DeveloperKrakenPirateBadge(size = 20.dp)
            isVip && isSupporter -> GoldenPentagonSilverKrakenBadge(size = 19.dp)
            isVip -> VipCrownBadge()
            isSupporter -> SupporterKrakenBadge()
        }

        if (trophyLevel > 1) {
            TrophyLevelPill(level = trophyLevel)
        }
    }
}

@Composable
fun DeveloperKrakenPirateBadge(size: Dp = 20.dp) {
    val infiniteTransition = rememberInfiniteTransition(label = "dev_badge_glint")
    val shimmer by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer"
    )

    Box(
        modifier = Modifier
            .size(size)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF334155), Color(0xFF0F172A))
                ),
                shape = CircleShape
            )
            .border(1.2.dp, Color(0xFF94A3B8).copy(alpha = shimmer), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
            val w = this.size.width
            val h = this.size.height

            val steelBrush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFF8FAFC),
                    Color(0xFF94A3B8),
                    Color(0xFF475569)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )

            // Chapéu pirata (tricórnio metálico)
            val hatPath = Path().apply {
                moveTo(w * 0.14f, h * 0.34f)
                quadraticTo(w * 0.50f, h * 0.06f, w * 0.86f, h * 0.34f)
                lineTo(w * 0.72f, h * 0.40f)
                lineTo(w * 0.28f, h * 0.40f)
                close()
            }
            drawPath(hatPath, brush = steelBrush)

            // Cabeça do Kraken
            drawCircle(
                brush = steelBrush,
                radius = w * 0.20f,
                center = Offset(w * 0.48f, h * 0.54f)
            )

            // Tentáculos inferiores
            for (i in -2..2) {
                val startX = w * (0.48f + i * 0.08f)
                val tentacle = Path().apply {
                    moveTo(startX, h * 0.68f)
                    quadraticTo(
                        startX + (i * w * 0.06f),
                        h * 0.82f,
                        startX + (i * w * 0.03f),
                        h * 0.94f
                    )
                }
                drawPath(
                    path = tentacle,
                    brush = steelBrush,
                    style = Stroke(width = w * 0.07f, cap = StrokeCap.Round)
                )
            }

            // Espada pirata cruzada na lateral direita
            drawLine(
                color = Color(0xFFE2E8F0),
                start = Offset(w * 0.68f, h * 0.82f),
                end = Offset(w * 0.92f, h * 0.24f),
                strokeWidth = w * 0.07f,
                cap = StrokeCap.Round
            )
            // Guarda da espada
            drawLine(
                color = Color(0xFFFFD700),
                start = Offset(w * 0.64f, h * 0.66f),
                end = Offset(w * 0.80f, h * 0.72f),
                strokeWidth = w * 0.07f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun GoldenPentagonSilverKrakenBadge(size: Dp = 19.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val radius = w * 0.48f

        // Pentágono Dourado
        val pentagon = Path()
        for (i in 0 until 5) {
            val angle = Math.toRadians((i * 72.0) - 90.0)
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            if (i == 0) pentagon.moveTo(x, y) else pentagon.lineTo(x, y)
        }
        pentagon.close()

        drawPath(
            path = pentagon,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF099), Color(0xFFFFD700), Color(0xFFB45309))
            )
        )
        drawPath(
            path = pentagon,
            color = Color(0xFFFFFBEB),
            style = Stroke(width = w * 0.06f)
        )

        // Kraken Prateado no centro
        val silver = Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFCBD5E1), Color(0xFF64748B))
        )
        drawCircle(
            brush = silver,
            radius = w * 0.17f,
            center = Offset(cx, cy * 0.88f)
        )
        for (i in -1..1) {
            val sx = cx + (i * w * 0.10f)
            drawLine(
                brush = silver,
                start = Offset(sx, cy * 1.05f),
                end = Offset(sx + (i * w * 0.05f), cy * 1.45f),
                strokeWidth = w * 0.07f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun VipCrownBadge() {
    Box(
        modifier = Modifier
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFFFD700), Color(0xFFF59E0B))
                ),
                shape = RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "VIP",
            color = Color(0xFF1E1B4B),
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun SupporterKrakenBadge() {
    Box(
        modifier = Modifier
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF0284C7), Color(0xFF38BDF8))
                ),
                shape = RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "APOIADOR",
            color = Color.White,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun TrophyLevelPill(level: Int) {
    val isMax = level >= 100
    Box(
        modifier = Modifier
            .background(
                color = if (isMax) Color(0xFF78350F) else Color(0xFF1E293B),
                shape = RoundedCornerShape(50)
            )
            .border(
                width = 1.dp,
                color = if (isMax) Color(0xFFFFD700) else Color(0xFF475569),
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 6.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isMax) "★ LV.100" else "LV.$level",
            color = if (isMax) Color(0xFFFFDF73) else Color(0xFFCBD5E1),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun DeveloperEdgeTentaclesOverlay(
    isDev: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isDev) return

    val infiniteTransition = rememberInfiniteTransition(label = "dev_tentacles_wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val metallicSilver = Brush.linearGradient(
            colors = listOf(
                Color(0xFF94A3B8).copy(alpha = 0.55f),
                Color(0xFFE2E8F0).copy(alpha = 0.80f),
                Color(0xFF334155).copy(alpha = 0.45f)
            )
        )

        // Tentáculo canto inferior esquerdo
        val swayLeft = sin(wavePhase) * 14f
        val leftTentacle = Path().apply {
            moveTo(0f, h)
            cubicTo(
                w * 0.04f, h * 0.84f + swayLeft,
                w * 0.09f, h * 0.72f - swayLeft,
                w * 0.03f, h * 0.56f + swayLeft
            )
            cubicTo(
                w * 0.01f, h * 0.72f,
                w * 0.01f, h * 0.88f,
                0f, h
            )
            close()
        }
        drawPath(leftTentacle, brush = metallicSilver)

        // Tentáculo secundário esquerdo
        val leftSub = Path().apply {
            moveTo(0f, h * 0.92f)
            quadraticTo(
                w * 0.08f + swayLeft,
                h * 0.88f,
                w * 0.13f,
                h * 0.79f - swayLeft
            )
        }
        drawPath(
            path = leftSub,
            brush = metallicSilver,
            style = Stroke(width = 7f, cap = StrokeCap.Round)
        )

        // Tentáculo canto inferior direito
        val swayRight = cos(wavePhase) * 14f
        val rightTentacle = Path().apply {
            moveTo(w, h)
            cubicTo(
                w * 0.96f, h * 0.84f + swayRight,
                w * 0.91f, h * 0.72f - swayRight,
                w * 0.97f, h * 0.56f + swayRight
            )
            cubicTo(
                w * 0.99f, h * 0.72f,
                w * 0.99f, h * 0.88f,
                w, h
            )
            close()
        }
        drawPath(rightTentacle, brush = metallicSilver)

        // Tentáculo secundário direito
        val rightSub = Path().apply {
            moveTo(w, h * 0.92f)
            quadraticTo(
                w * 0.92f + swayRight,
                h * 0.88f,
                w * 0.87f,
                h * 0.79f - swayRight
            )
        }
        drawPath(
            path = rightSub,
            brush = metallicSilver,
            style = Stroke(width = 7f, cap = StrokeCap.Round)
        )
    }
}

