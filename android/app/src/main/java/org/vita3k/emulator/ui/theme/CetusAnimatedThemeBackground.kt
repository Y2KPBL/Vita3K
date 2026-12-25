package org.vita3k.emulator.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun CetusAnimatedThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier
) {
    when (themeId) {
        "whale_pod", "sharks" -> ThemeVipSharks(modifier = modifier)
        "orca_strike", "orcas" -> ThemeVipOrcas(modifier = modifier)
        "ps_symbols", "kraken" -> ThemeVipKraken(modifier = modifier)
        "sperm_whale_squid", "sperm_whale" -> ThemeVipSpermWhale(modifier = modifier)
        "whaler_white_whale", "whaler" -> ThemeVipWhaler(modifier = modifier)
        "survivor_male", "castaway_male" -> ThemeSupporterCastawayMale(modifier = modifier)
        "survivor_female", "castaway_female" -> ThemeSupporterCastawayFemale(modifier = modifier)
        else -> Unit
    }
}

