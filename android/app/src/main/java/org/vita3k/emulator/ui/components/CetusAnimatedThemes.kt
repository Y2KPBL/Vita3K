package org.vita3k.emulator.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

data class CetusThemeOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val requiredTier: String // "vip" ou "supporter"
)

val CETUS_ANIMATED_THEMES = listOf(
    CetusThemeOption("theme_vip_sharks", "Cardume nas Profundezas", "Tubarões deslizando sob raios de luz no oceano", "vip"),
    CetusThemeOption("theme_vip_orcas", "Ataque da Orca", "Salto rápido da orca no mar escuro", "vip"),
    CetusThemeOption("theme_vip_kraken", "O Kraken Abissal", "Tentáculos colossais emergindo nas profundezas", "vip"),
    CetusThemeOption("theme_vip_sperm_whale", "Cachalote vs. Lula-Gigante", "Duelo abissal no fundo do oceano", "vip"),
    CetusThemeOption("theme_vip_whaler", "O Baleeiro e Cetus", "Barco de madeira e arpão no mar revolto", "vip"),
    CetusThemeOption("theme_supporter_castaway_m", "Náufrago na Ilha", "Exclusivo Apoiador • Avião em chamas no mar", "supporter"),
    CetusThemeOption("theme_supporter_castaway_f", "Náufraga na Ilha", "Exclusivo Apoiador • Avião em chamas no mar", "supporter")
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
