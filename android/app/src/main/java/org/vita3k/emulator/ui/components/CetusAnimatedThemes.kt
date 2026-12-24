package org.vita3k.emulator.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class CetusThemeOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val requiredTier: String // "vip" ou "supporter"
)

val CETUS_ANIMATED_THEMES = listOf(
    CetusThemeOption("vip_whales_pod", "Cardume de Baleias", "Baleias nadando nas profundezas", "vip"),
    CetusThemeOption("vip_orca_strike", "Ataque da Orca", "Salto rápido da orca no mar escuro", "vip"),
    CetusThemeOption("vip_ps_symbols", "Símbolos PlayStation", "△ ○ × □ flutuando suavemente", "vip"),
    CetusThemeOption("vip_sperm_whale_squid", "Cachalote vs. Lula-Gigante", "Duelo abissal no fundo do oceano", "vip"),
    CetusThemeOption("vip_mobydick_whaler", "O Baleeiro e Cetus", "Barco de madeira e arpão no mar revolto", "vip"),
    CetusThemeOption("supporter_survivor_male", "Náufrago na Ilha", "Exclusivo Apoiador • Avião em chamas no mar", "supporter"),
    CetusThemeOption("supporter_survivor_female", "Náufraga na Ilha", "Exclusivo Apoiador • Avião em chamas no mar", "supporter")
)
@Composable
fun CetusAnimatedThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier
) {
    if (themeId.isBlank() || themeId == "default") return

    val infiniteTransition = rememberInfiniteTransition(label = "cetus_theme_anim")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "themeProgress"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "themePulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        when (themeId) {
            "vip_whales_pod" -> drawWhalesPod(progress)
            "vip_orca_strike" -> drawOrcaStrike(progress)
            "vip_ps_symbols" -> drawPlayStationSymbols(progress)
            "vip_sperm_whale_squid" -> drawSpermWhaleAndSquid(progress, pulse)
            "vip_mobydick_whaler" -> drawMobyDickWhaler(progress)
            "supporter_survivor_male" -> drawShipwreckSurvivor(isFemale = false, progress = progress, firePulse = pulse)
            "supporter_survivor_female" -> drawShipwreckSurvivor(isFemale = true, progress = progress, firePulse = pulse)
        }
    }
}
private fun DrawScope.drawWhalesPod(progress: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF071324), Color(0xFF0B2545), Color(0xFF030712))
        )
    )
    val positions = listOf(0.25f, 0.52f, 0.76f)
    positions.forEachIndexed { idx, yRatio ->
        val speedOffset = (progress + idx * 0.33f) % 1f
        val x = -size.width * 0.2f + (size.width * 1.4f * speedOffset)
        val y = size.height * yRatio + sin(progress * 2 * PI + idx).toFloat() * 14f
        val whaleW = size.width * (0.18f - idx * 0.02f)
        val whaleH = whaleW * 0.36f

        drawOval(
            color = Color(0xFF38BDF8).copy(alpha = 0.28f),
            topLeft = Offset(x, y),
            size = Size(whaleW, whaleH)
        )
        val tail = Path().apply {
            moveTo(x, y + whaleH * 0.5f)
            lineTo(x - whaleW * 0.25f, y - whaleH * 0.2f)
            lineTo(x - whaleW * 0.25f, y + whaleH * 1.1f)
            close()
        }
        drawPath(tail, color = Color(0xFF38BDF8).copy(alpha = 0.28f))
    }
}

private fun DrawScope.drawOrcaStrike(progress: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF1E293B))
        )
    )
    val arcX = size.width * (0.15f + 0.7f * progress)
    val arcY = size.height * (0.72f - sin(progress * PI).toFloat() * 0.45f)

    drawOval(
        color = Color(0xFF090D16),
        topLeft = Offset(arcX - 55f, arcY - 22f),
        size = Size(110f, 44f)
    )
    drawOval(
        color = Color(0xFFF8FAFC).copy(alpha = 0.85f),
        topLeft = Offset(arcX - 25f, arcY - 6f),
        size = Size(48f, 18f)
    )
}
private fun DrawScope.drawPlayStationSymbols(progress: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF090D16), Color(0xFF111827))
        )
    )
    val cols = 6
    for (i in 0 until cols) {
        val x = size.width * ((i + 0.5f) / cols)
        val y = size.height * (1f - ((progress + i * 0.17f) % 1f))
        val r = 16f
        when (i % 4) {
            0 -> { // Triângulo verde
                val p = Path().apply {
                    moveTo(x, y - r)
                    lineTo(x + r, y + r)
                    lineTo(x - r, y + r)
                    close()
                }
                drawPath(p, color = Color(0xFF10B981).copy(alpha = 0.35f), style = Stroke(width = 3f))
            }
            1 -> { // Círculo vermelho
                drawCircle(
                    color = Color(0xFFEF4444).copy(alpha = 0.35f),
                    radius = r,
                    center = Offset(x, y),
                    style = Stroke(width = 3f)
                )
            }
            2 -> { // X azul
                drawLine(Color(0xFF3B82F6).copy(alpha = 0.35f), Offset(x - r, y - r), Offset(x + r, y + r), 3f)
                drawLine(Color(0xFF3B82F6).copy(alpha = 0.35f), Offset(x + r, y - r), Offset(x - r, y + r), 3f)
            }
            3 -> { // Quadrado rosa
                drawRect(
                    color = Color(0xFFEC4899).copy(alpha = 0.35f),
                    topLeft = Offset(x - r, y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(width = 3f)
                )
            }
        }
    }
}
private fun DrawScope.drawSpermWhaleAndSquid(progress: Float, pulse: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF030712), Color(0xFF0A192F), Color(0xFF020617))
        )
    )
    val cx = size.width * 0.5f
    val cy = size.height * 0.52f + sin(progress * 2 * PI).toFloat() * 12f

    // Cachalote gigante mordendo o tentáculo
    drawOval(
        color = Color(0xFF334155).copy(alpha = 0.55f),
        topLeft = Offset(cx - 140f, cy - 34f),
        size = Size(165f, 68f)
    )

    // Lula-gigante vermelha/escura à direita
    drawOval(
        color = Color(0xFF7F1D1D).copy(alpha = 0.50f * pulse),
        topLeft = Offset(cx + 35f, cy - 22f),
        size = Size(95f, 44f)
    )
    for (t in -2..2) {
        drawLine(
            color = Color(0xFF991B1B).copy(alpha = 0.55f),
            start = Offset(cx + 42f, cy + t * 8f),
            end = Offset(cx + 12f, cy + t * 11f),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
    }
}
private fun DrawScope.drawMobyDickWhaler(progress: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF090D16), Color(0xFF1E293B), Color(0xFF0F172A))
        )
    )
    val seaY = size.height * 0.68f
    drawRect(
        color = Color(0xFF020617).copy(alpha = 0.85f),
        topLeft = Offset(0f, seaY),
        size = Size(size.width, size.height - seaY)
    )

    // Baleia branca/prateada Cetus saltando à direita
    val breachOffset = sin(progress * 2 * PI).toFloat() * 24f
    val whaleX = size.width * 0.68f
    val whaleY = seaY - 35f - breachOffset
    drawOval(
        brush = Brush.linearGradient(listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8))),
        topLeft = Offset(whaleX, whaleY),
        size = Size(125f, 52f)
    )

    // Pequeno barco de madeira à esquerda com baleeiro e arpão
    val boatX = size.width * 0.22f
    val boatY = seaY - 12f + cos(progress * 2 * PI).toFloat() * 6f
    val boat = Path().apply {
        moveTo(boatX - 38f, boatY)
        lineTo(boatX + 38f, boatY)
        lineTo(boatX + 24f, boatY + 18f)
        lineTo(boatX - 24f, boatY + 18f)
        close()
    }
    drawPath(boat, color = Color(0xFF78350F))

    // Baleeiro e arpão apontando para Cetus
    drawLine(Color(0xFFE2E8F0), Offset(boatX + 12f, boatY), Offset(boatX + 12f, boatY - 24f), 4f)
    drawLine(Color(0xFFCBD5E1), Offset(boatX + 8f, boatY - 18f), Offset(boatX + 46f, boatY - 30f), 2.5f)
}
private fun DrawScope.drawShipwreckSurvivor(
    isFemale: Boolean,
    progress: Float,
    firePulse: Float
) {
    // Céu dramático de entardecer/fumaça
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF0F172A))
        )
    )
    val horizonY = size.height * 0.64f
    drawRect(
        color = Color(0xFF020617),
        topLeft = Offset(0f, horizonY),
        size = Size(size.width, size.height - horizonY)
    )

    // Avião caído em chamas no horizonte à direita
    val planeX = size.width * 0.74f
    val planeY = horizonY - 8f
    drawOval(
        color = Color(0xFF475569),
        topLeft = Offset(planeX, planeY),
        size = Size(68f, 16f)
    )
    // Chamas e fumaça animadas
    drawCircle(
        color = Color(0xFFF97316).copy(alpha = 0.75f * firePulse),
        radius = 18f * firePulse,
        center = Offset(planeX + 24f, planeY - 6f)
    )
    drawCircle(
        color = Color(0xFFEF4444).copy(alpha = 0.65f * firePulse),
        radius = 12f * firePulse,
        center = Offset(planeX + 38f, planeY - 12f)
    )
    // Ilha ao fundo à esquerda
    val island = Path().apply {
        moveTo(0f, horizonY)
        quadraticTo(size.width * 0.16f, horizonY - 65f, size.width * 0.34f, horizonY)
        close()
    }
    drawPath(island, color = Color(0xFF064E3B).copy(alpha = 0.75f))

    // Rocha em primeiro plano onde o(a) sobrevivente está
    val rock = Path().apply {
        moveTo(size.width * 0.10f, size.height)
        lineTo(size.width * 0.14f, horizonY + 14f)
        lineTo(size.width * 0.28f, horizonY + 18f)
        lineTo(size.width * 0.34f, size.height)
        close()
    }
    drawPath(rock, color = Color(0xFF1E293B))

    // Silhueta do(a) sobrevivente olhando para o avião em chamas
    val sx = size.width * 0.21f
    val sy = horizonY + 14f
    drawCircle(color = Color(0xFFE2E8F0), radius = 7f, center = Offset(sx, sy - 34f))
    drawLine(Color(0xFF94A3B8), Offset(sx, sy - 26f), Offset(sx, sy - 8f), 6f)
    drawLine(Color(0xFF64748B), Offset(sx, sy - 8f), Offset(sx - 4f, sy), 3f)
    drawLine(Color(0xFF64748B), Offset(sx, sy - 8f), Offset(sx + 5f, sy), 3f)
    if (isFemale) {
        // Cabelo longo ao vento
        val hairEnd = sx - 12f - sin(progress * 2 * PI).toFloat() * 4f
        drawLine(Color(0xFFCBD5E1), Offset(sx - 2f, sy - 36f), Offset(hairEnd, sy - 22f), 3.5f)
    }
}
