package org.vita3k.emulator.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun CetusAnimatedThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier
) {
    when (themeId) {
        "theme_vip_sharks" -> SharksCombatThemeLayer(modifier = modifier)
        "theme_vip_orcas" -> OrcasEncirclingWhalesThemeLayer(modifier = modifier)
        "theme_vip_kraken" -> KrakenGalleonThemeLayer(modifier = modifier)
        "theme_vip_sperm_whale" -> SpermWhaleVsGiantSquidThemeLayer(modifier = modifier)
        "theme_vip_whaler" -> WhalerHarpoonThemeLayer(modifier = modifier)
        "theme_supporter_castaway_m" -> CastawayMaleThemeLayer(modifier = modifier)
        "theme_supporter_castaway_f" -> CastawayFemaleThemeLayer(modifier = modifier)
    }
}
