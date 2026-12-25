package org.vita3k.emulator.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun CetusAnimatedThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier
) {
    when (themeId) {
        "vip_sharks" -> SharksCombatThemeLayer(modifier = modifier)
        "vip_orcas" -> OrcasEncirclingWhalesThemeLayer(modifier = modifier)
        "vip_kraken" -> KrakenGalleonThemeLayer(modifier = modifier)
        "vip_sperm_whale" -> SpermWhaleVsGiantSquidThemeLayer(modifier = modifier)
        "vip_whaler" -> WhalerHarpoonThemeLayer(modifier = modifier)
        "supporter_castaway_f" -> CastawayFemaleThemeLayer(modifier = modifier)
        "supporter_castaway_m" -> CastawayMaleThemeLayer(modifier = modifier)
    }
}
