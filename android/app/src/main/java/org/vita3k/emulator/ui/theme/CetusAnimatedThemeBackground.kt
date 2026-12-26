package org.vita3k.emulator.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun CetusAnimatedThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier
) {
    val validThemes = setOf(
        "theme_supporter_castaway_f",
        "theme_supporter_castaway_m",
        "theme_vip_kraken",
        "theme_vip_orcas",
        "theme_vip_sharks",
        "theme_vip_sperm_whale",
        "theme_vip_whaler"
    )

    if (themeId !in validThemes) return

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (themeId) {
                "theme_vip_sharks" -> drawSharksBiome()
                "theme_vip_orcas" -> drawOrcasBiome()
                "theme_vip_kraken" -> drawKrakenBiome()
                "theme_vip_sperm_whale" -> drawSpermWhaleBiome()
                "theme_vip_whaler" -> drawWhalerBiome()
                "theme_supporter_castaway_m",
                "theme_supporter_castaway_f" -> drawCastawayBiome()
            }
        }

        // Pelicula sutil para leitura nitida dos jogos e icones
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.22f))
        )
    }
}

private fun DrawScope.drawSharksBiome() {
    // Fundo oceano profundo azul-turquesa
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0A4D68), Color(0xFF05263B), Color(0xFF02131E))
        )
    )
    // Feixes de luz solar atravessando o topo
    drawPath(
        path = Path().apply {
            moveTo(size.width * 0.15f, 0f)
            lineTo(size.width * 0.35f, 0f)
            lineTo(size.width * 0.55f, size.height * 0.65f)
            lineTo(size.width * 0.25f, size.height * 0.65f)
            close()
        },
        color = Color(0x1F80DEEA)
    )
    // Ondas e recifes nas bordas inferiores
    drawPath(
        path = Path().apply {
            moveTo(0f, size.height)
            lineTo(0f, size.height - 45f)
            quadraticTo(size.width * 0.25f, size.height - 75f, size.width * 0.5f, size.height - 35f)
            quadraticTo(size.width * 0.75f, size.height - 10f, size.width, size.height - 50f)
            lineTo(size.width, size.height)
            close()
        },
        color = Color(0xCC004D40)
    )
}

private fun DrawScope.drawOrcasBiome() {
    // Fundo mar artico gelado
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1B3B5A), Color(0xFF0F2234), Color(0xFF08121C))
        )
    )
    // Icebergs e blocos de gelo nas bordas laterais e inferiores
    drawPath(
        path = Path().apply {
            moveTo(0f, size.height)
            lineTo(0f, size.height - 110f)
            lineTo(75f, size.height - 65f)
            lineTo(135f, size.height - 80f)
            lineTo(185f, size.height)
            close()
        },
        color = Color(0xCCE0F7FA)
    )
    drawPath(
        path = Path().apply {
            moveTo(size.width, size.height)
            lineTo(size.width, size.height - 120f)
            lineTo(size.width - 80f, size.height - 60f)
            lineTo(size.width - 140f, size.height - 75f)
            lineTo(size.width - 195f, size.height)
            close()
        },
        color = Color(0xCCB2EBF2)
    )
}

private fun DrawScope.drawKrakenBiome() {
    // Fundo abissal escuro esverdeado
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF08262E), Color(0xFF04151A), Color(0xFF020A0D))
        )
    )
    val tentacleColor = Color(0xFF0F4C5C)
    val glowColor = Color(0xFF00E5FF)

    // Tentaculos nas bordas esquerdas e direitas com ventosas bioluminescentes
    val leftTentacle = Path().apply {
        moveTo(0f, size.height * 0.35f)
        quadraticTo(65f, size.height * 0.50f, 25f, size.height * 0.68f)
        quadraticTo(-5f, size.height * 0.85f, 85f, size.height)
    }
    drawPath(leftTentacle, color = tentacleColor, style = Stroke(width = 24f, cap = StrokeCap.Round))
    drawCircle(glowColor, radius = 5f, center = Offset(34f, size.height * 0.49f))
    drawCircle(glowColor, radius = 4.5f, center = Offset(24f, size.height * 0.67f))
    drawCircle(glowColor, radius = 4f, center = Offset(38f, size.height * 0.88f))

    val rightTentacle = Path().apply {
        moveTo(size.width, size.height * 0.32f)
        quadraticTo(size.width - 68f, size.height * 0.48f, size.width - 25f, size.height * 0.66f)
        quadraticTo(size.width + 5f, size.height * 0.84f, size.width - 90f, size.height)
    }
    drawPath(rightTentacle, color = tentacleColor, style = Stroke(width = 24f, cap = StrokeCap.Round))
    drawCircle(glowColor, radius = 5f, center = Offset(size.width - 36f, size.height * 0.48f))
    drawCircle(glowColor, radius = 4.5f, center = Offset(size.width - 24f, size.height * 0.65f))
    drawCircle(glowColor, radius = 4f, center = Offset(size.width - 40f, size.height * 0.87f))
}

private fun DrawScope.drawSpermWhaleBiome() {
    // Fundo abissal purpura/escuro
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1F1124), Color(0xFF110914), Color(0xFF070409))
        )
    )
    // Brilho vermelho sutil nos cantos inferiores
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x66B71C1C), Color.Transparent),
            center = Offset(0f, size.height),
            radius = 220f
        ),
        radius = 220f,
        center = Offset(0f, size.height)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x66B71C1C), Color.Transparent),
            center = Offset(size.width, size.height),
            radius = 220f
        ),
        radius = 220f,
        center = Offset(size.width, size.height)
    )
}

private fun DrawScope.drawWhalerBiome() {
    // Fundo ceu de tempestade maritima
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF263238), Color(0xFF172024), Color(0xFF0B1012))
        )
    )
    // Moldura de madeira de navio + corda nautica nas bordas
    drawRect(color = Color(0xFF3E2723), style = Stroke(width = 22f))
    drawRect(
        color = Color(0xFFD7CCC8).copy(alpha = 0.7f),
        topLeft = Offset(14f, 14f),
        size = size.copy(width = size.width - 28f, height = size.height - 28f),
        style = Stroke(width = 4f)
    )
}

private fun DrawScope.drawCastawayBiome() {
    // Fundo crepusculo tropical na ilha
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF3E2723), Color(0xFF1F140E), Color(0xFF0E0906))
        )
    )
    val palmColor = Color(0xFF1B5E20)
    // Folhas de palmeira nos cantos superiores
    drawPath(
        path = Path().apply {
            moveTo(0f, 0f)
            quadraticTo(110f, 18f, 165f, 85f)
            quadraticTo(80f, 65f, 0f, 105f)
            close()
        },
        color = palmColor
    )
    drawPath(
        path = Path().apply {
            moveTo(size.width, 0f)
            quadraticTo(size.width - 110f, 18f, size.width - 165f, 85f)
            quadraticTo(size.width - 80f, 65f, size.width, 105f)
            close()
        },
        color = palmColor
    )
    // Brilho quente da fogueira na borda inferior
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0x77FF6D00)),
            startY = size.height - 80f,
            endY = size.height
        ),
        topLeft = Offset(0f, size.height - 80f),
        size = size.copy(height = 80f)
    )
}
