package org.vita3k.emulator.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun CetusAnimatedThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier
) {
    val id = themeId.lowercase().trim()
    when {
        id.contains("shark") || id.contains("whales_pod") || id.contains("pod") ->
            ThemeVipSharks(modifier = modifier)

        id.contains("orca") ->
            ThemeVipOrcas(modifier = modifier)

        id.contains("kraken") || id.contains("ps_symbols") ->
            ThemeVipKraken(modifier = modifier)

        id.contains("sperm") || id.contains("squid") ->
            ThemeVipSpermWhale(modifier = modifier)

        id.contains("whaler") || id.contains("moby") ->
            ThemeVipWhaler(modifier = modifier)

        id.contains("castaway_f") || id.contains("survivor_female") || id.contains("female") ->
            ThemeSupporterCastawayFemale(modifier = modifier)

        id.contains("castaway_m") || id.contains("survivor_male") || id.contains("male") ->
            ThemeSupporterCastawayMale(modifier = modifier)

        else -> Unit
    }
}
