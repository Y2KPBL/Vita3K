package org.vita3k.emulator.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

data class CetusThemeOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val requiredTier: String
)

val CETUS_ANIMATED_THEMES = listOf(
    CetusThemeOption("theme_vip_sharks", "Cavaleiro de Hallownest", "O Cavaleiro solitário cercado por sombras e partículas", "vip"),
    CetusThemeOption("theme_vip_orcas", "Chama da Profecia", "Silhuetas dos heróis diante da fonte azul brilhante", "vip"),
    CetusThemeOption("theme_vip_kraken", "Felino Cósmico", "Gato envolto em névoa roxa estrelada e brilho místico", "vip"),
    CetusThemeOption("theme_vip_sperm_whale", "Matriz Retrô", "Padrão minimalista de pixels dinâmicos em preto e branco", "vip"),
    CetusThemeOption("theme_vip_whaler", "Relíquia Sombria", "Crânio estilizado cercado por mãos e geometria obscura", "vip"),
    CetusThemeOption("theme_supporter_castaway_m", "Lírios do Crepúsculo", "Exclusivo Apoiador • Lírios-aranha iluminados em P&B", "supporter"),
    CetusThemeOption("theme_supporter_castaway_f", "Horizonte Celeste", "Exclusivo Apoiador • Paisagem atmosférica em azul profundo", "supporter")
)

@Composable
fun CetusAnimatedThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier
) {
    org.vita3k.emulator.ui.theme.CetusAnimatedThemeBackground(
        themeId = themeId,
        modifier = modifier
    )
}
