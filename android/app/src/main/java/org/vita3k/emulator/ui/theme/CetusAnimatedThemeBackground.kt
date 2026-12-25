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
        id.contains("whale_pod") || id.contains("pod") || id.contains("sharks") || id.contains("cardume") ->
            ThemeVipSharks(modifier = modifier)

        id.contains("orca") ->
            ThemeVipOrcas(modifier = modifier)

        id.contains("ps_symbols") || id.contains("playstation") || id.contains("symbols") || id.contains("kraken") ->
            ThemeVipKraken(modifier = modifier)

        id.contains("sperm") || id.contains("squid") || id.contains("cachalote") ->
            ThemeVipSpermWhale(modifier = modifier)

        id.contains("whaler") || id.contains("moby") || id.contains("baleeiro") ->
            ThemeVipWhaler(modifier = modifier)

        id.contains("female") || id.contains("feminina") ->
            ThemeSupporterCastawayFemale(modifier = modifier)

        id.contains("male") || id.contains("masculino") || id.contains("castaway") || id.contains("survivor") ->
            ThemeSupporterCastawayMale(modifier = modifier)

        else -> Unit
    }
}
