package org.vita3k.emulator.ui.screens.emulation

import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.vita3k.emulator.Emulator
import org.vita3k.emulator.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.vita3k.emulator.NativeLib
import org.vita3k.emulator.data.RestartRequiredSetting
import org.vita3k.emulator.ui.components.OverlayEditorPalette
import org.vita3k.emulator.ui.rememberConnectedGamepads
import org.vita3k.emulator.ui.screens.settings.ControllerMappingSections
import org.vita3k.emulator.ui.screens.settings.SettingsCategory
import org.vita3k.emulator.ui.screens.settings.SettingsCategoryBody
import org.vita3k.emulator.ui.screens.settings.SettingsCategoryStrip
import org.vita3k.emulator.ui.screens.settings.SettingsHelpEntry
import org.vita3k.emulator.ui.screens.settings.SettingsHelpSheet
import org.vita3k.emulator.ui.screens.settings.SettingsLoadingState
import org.vita3k.emulator.ui.screens.settings.SettingsNote
import org.vita3k.emulator.ui.screens.settings.OverlaySettingsRows
import org.vita3k.emulator.ui.screens.settings.settingsFilterChipColors
import org.vita3k.emulator.ui.screens.settings.settingsCategories
import org.vita3k.emulator.ui.theme.ApplyDialogDim
import org.vita3k.emulator.ui.theme.Vita3KTheme
import org.vita3k.emulator.ui.viewmodel.EmulationSessionViewModel
import org.vita3k.emulator.ui.viewmodel.SettingsViewModel

private enum class PauseSettingsScope {
    Global,
    CustomConfig
}

object EmulationPauseMenuHost {
    @JvmStatic
    fun attach(
        activity: Emulator,
        composeView: ComposeView,
        sessionViewModel: EmulationSessionViewModel,
        settingsViewModel: SettingsViewModel,
        globalSettingsViewModel: SettingsViewModel
    ) {
        composeView.setContent {
            Vita3KTheme {
                EmulationPauseMenu(
                    activity = activity,
                    sessionViewModel = sessionViewModel,
                    settingsViewModel = settingsViewModel,
                    globalSettingsViewModel = globalSettingsViewModel,
                    hostView = composeView
                )
            }
        }
    }
}
private enum class PauseMenuTab(val labelRes: Int, val icon: ImageVector) {
    Session(R.string.emulation_tab_session, Icons.Default.Pause),
    Controls(R.string.emulation_tab_controls, Icons.Default.TouchApp),
    Controller(R.string.emulation_tab_controller, Icons.Default.SportsEsports),
    Settings(R.string.emulation_tab_settings, Icons.Default.Settings)
}

private fun formatRestartRequiredSettings(
    context: android.content.Context,
    settings: List<RestartRequiredSetting>
): String = settings.joinToString(separator = "\n• ", prefix = "• ") { setting ->
    context.getString(setting.labelResId)
}

@Composable
private fun EmulationPauseMenu(
    activity: Emulator,
    sessionViewModel: EmulationSessionViewModel,
    settingsViewModel: SettingsViewModel,
    globalSettingsViewModel: SettingsViewModel,
    hostView: ComposeView
) {
    val uiState = sessionViewModel.uiState
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(PauseMenuTab.Session) }
    var pendingHelp by remember { mutableStateOf<SettingsHelpEntry?>(null) }
    var pendingRestartSettings by remember { mutableStateOf<List<RestartRequiredSetting>?>(null) }
    var requestedSettingsScope by remember { mutableStateOf<PauseSettingsScope?>(null) }
    val connectedGamepads = rememberConnectedGamepads(context)
    val menuVisibilityState = remember { MutableTransitionState(false) }
    val controlsVisibilityState = remember { MutableTransitionState(false) }

    LaunchedEffect(uiState.titleId) {
        if (uiState.titleId.isNotBlank()) {
            settingsViewModel.load(uiState.titleId)
        }
    }

    LaunchedEffect(uiState.showMenu) {
        if (uiState.showMenu && !globalSettingsViewModel.isLoaded(titleId = null)) {
            globalSettingsViewModel.load(titleId = null)
        }
    }

        LaunchedEffect(uiState.showMenu) {
        if (uiState.showMenu) {
            selectedTab = PauseMenuTab.Session
        }
        menuVisibilityState.targetState = uiState.showMenu
    }

    LaunchedEffect(uiState.isEditingControls) {
        controlsVisibilityState.targetState = uiState.isEditingControls
    }

        LaunchedEffect(uiState.titleId) {
        if (uiState.titleId.isBlank()) return@LaunchedEffect
        var lastAggressiveCleanupMs = 0L
        while (true) {
            delay(2500L)
            val rssMb = withContext(Dispatchers.IO) {
                NativeLib.getProcessRssMb()
            }
            if (rssMb >= 1100) {
                val now = System.currentTimeMillis()
                val aggressive = rssMb >= 1350 && (now - lastAggressiveCleanupMs) >= 10000L
                if (aggressive) {
                    lastAggressiveCleanupMs = now
                }
                withContext(Dispatchers.IO) {
                    System.gc()
                    Runtime.getRuntime().gc()
                    NativeLib.performRamCleanup(aggressive)
                }
            }
        }
    }

    val hostVisible = menuVisibilityState.currentState ||
        menuVisibilityState.targetState ||
        controlsVisibilityState.currentState ||
        controlsVisibilityState.targetState ||
        uiState.showExitConfirmation ||
        settingsViewModel.operationResult != null ||
        globalSettingsViewModel.operationResult != null ||
        pendingRestartSettings != null ||
        pendingHelp != null

    SideEffect {
        hostView.visibility = if (hostVisible) View.VISIBLE else View.GONE
    }

    Box(Modifier.fillMaxSize()) {
        ControlsEditorBar(
            visibleState = controlsVisibilityState,
            onDone = { sessionViewModel.finishControlsEditor(activity) },
            onReset = { sessionViewModel.resetControlsLayout(activity) },
            modifier = Modifier.fillMaxSize()
        )

        AnimatedVisibility(
            visibleState = menuVisibilityState,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { sessionViewModel.closeMenu(activity) }
                    )
            )
        }

        AnimatedVisibility(
            visibleState = menuVisibilityState,
            enter = slideInHorizontally(initialOffsetX = { it / 8 }) + fadeIn(tween(240)),
            exit = slideOutHorizontally(targetOffsetX = { it / 8 }) + fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(WindowInsets.displayCutout.asPaddingValues())
                    .padding(WindowInsets.statusBars.asPaddingValues())
                    .padding(WindowInsets.navigationBars.asPaddingValues())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.Top
            ) {
                PauseDrawer(
                    activity = activity,
                    sessionViewModel = sessionViewModel,
                    settingsViewModel = settingsViewModel,
                    globalSettingsViewModel = globalSettingsViewModel,
                    connectedGamepads = connectedGamepads,
                    selectedTab = selectedTab,
                    onSelectedTabChange = {
                        if (it != PauseMenuTab.Settings) {
                            requestedSettingsScope = null
                        }
                        selectedTab = it
                    },
                    onOpenSettingsTab = {
                        requestedSettingsScope = PauseSettingsScope.CustomConfig
                        selectedTab = PauseMenuTab.Settings
                    },
                    requestedSettingsScope = requestedSettingsScope,
                    onSettingsScopeRequestConsumed = { requestedSettingsScope = null },
                    onNeedsRestart = { pendingRestartSettings = it },
                    onShowHelp = { pendingHelp = it }
                )
            }
        }
        if (uiState.showExitConfirmation) {
            AlertDialog(
                onDismissRequest = { sessionViewModel.dismissExitConfirmation() },
                title = { Text(stringResource(R.string.emulation_exit_title)) },
                text = {
                    ApplyDialogDim()
                    Text(stringResource(R.string.emulation_exit_message))
                },
                confirmButton = {
                    TextButton(onClick = { sessionViewModel.confirmExit(activity) }) {
                        Text(
                            text = stringResource(R.string.emulation_exit),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { sessionViewModel.dismissExitConfirmation() }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }

        pendingRestartSettings?.let { settings ->
            AlertDialog(
                onDismissRequest = {},
                title = { Text(stringResource(R.string.settings_restart_required_title)) },
                text = {
                    ApplyDialogDim()
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.settings_restart_required_summary))
                        Text(
                            stringResource(
                                R.string.settings_restart_required_message,
                                formatRestartRequiredSettings(context, settings)
                            )
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingRestartSettings = null
                            activity.restartApp(uiState.titleId, "", "")
                        }
                    ) {
                        Text(stringResource(R.string.settings_restart_app))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            pendingRestartSettings = null
                        }
                    ) {
                        Text(stringResource(R.string.settings_restart_later))
                    }
                }
            )
        }

        settingsViewModel.operationResult?.let { result ->
            AlertDialog(
                onDismissRequest = { settingsViewModel.dismissOperationResult() },
                title = {
                    Text(
                        if (result.isError) {
                            stringResource(R.string.settings_opt_error)
                        } else {
                            stringResource(R.string.settings_success_title)
                        }
                    )
                },
                text = {
                    ApplyDialogDim()
                    Text(result.message)
                },
                confirmButton = {
                    TextButton(onClick = { settingsViewModel.dismissOperationResult() }) {
                        Text(stringResource(R.string.action_ok))
                    }
                }
            )
        }

        globalSettingsViewModel.operationResult?.let { result ->
            AlertDialog(
                onDismissRequest = { globalSettingsViewModel.dismissOperationResult() },
                title = {
                    Text(
                        if (result.isError) {
                            stringResource(R.string.settings_opt_error)
                        } else {
                            stringResource(R.string.settings_success_title)
                        }
                    )
                },
                text = {
                    ApplyDialogDim()
                    Text(result.message)
                },
                confirmButton = {
                    TextButton(onClick = { globalSettingsViewModel.dismissOperationResult() }) {
                        Text(stringResource(R.string.action_ok))
                    }
                }
            )
        }

        pendingHelp?.let { help ->
            SettingsHelpSheet(help = help, onDismiss = { pendingHelp = null })
        }
    }
}
@Composable
private fun PauseDrawer(
    activity: Emulator,
    sessionViewModel: EmulationSessionViewModel,
    settingsViewModel: SettingsViewModel,
    globalSettingsViewModel: SettingsViewModel,
    connectedGamepads: List<org.vita3k.emulator.ConnectedGamepad>,
    selectedTab: PauseMenuTab,
    onSelectedTabChange: (PauseMenuTab) -> Unit,
    onOpenSettingsTab: () -> Unit,
    requestedSettingsScope: PauseSettingsScope?,
    onSettingsScopeRequestConsumed: () -> Unit,
    onNeedsRestart: (List<RestartRequiredSetting>) -> Unit,
    onShowHelp: (SettingsHelpEntry) -> Unit
) {
    val uiState = sessionViewModel.uiState
    val scrollState = rememberScrollState()

    LaunchedEffect(uiState.statusMessage) {
        if (!uiState.statusMessage.isNullOrBlank()) {
            scrollState.animateScrollTo(0)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PauseHeader(
                title = uiState.gameTitle.ifBlank { uiState.titleId.ifBlank { stringResource(R.string.emulation_menu_title) } },
                subtitle = uiState.titleId.ifBlank { stringResource(R.string.emulation_menu_subtitle) },
                onClose = { sessionViewModel.closeMenu(activity) }
            )
            // === BANNER CETUS SMART ENGINE + HUD PRO VIP ===
            val smartProfile = remember(uiState.titleId) {
                org.vita3k.emulator.CetusSmartEngine.buildOptimalProfile(activity, uiState.titleId)
            }
            val gameWeightLabel = remember(uiState.titleId) {
                when (org.vita3k.emulator.CetusSmartEngine.detectGameWeight(uiState.titleId)) {
                    org.vita3k.emulator.CetusSmartEngine.GameWeight.LEVE -> "Jogo Leve (60–80 FPS)"
                    org.vita3k.emulator.CetusSmartEngine.GameWeight.MEDIO -> "Jogo Médio (50–67 FPS)"
                    org.vita3k.emulator.CetusSmartEngine.GameWeight.PESADO -> "Jogo Pesado • CetusFlow Ativo"
                    org.vita3k.emulator.CetusSmartEngine.GameWeight.SUPER_PESADO -> "Super Pesado • Escudo Máximo"
                }
            }
            val vipPrefsBanner = remember {
                activity.getSharedPreferences("aphoros_vip", android.content.Context.MODE_PRIVATE)
            }
            val isVipOrDev = vipPrefsBanner.getBoolean("is_vip", false) || vipPrefsBanner.getBoolean("is_dev_mode", false)
            val vipHudEnabled = isVipOrDev && vipPrefsBanner.getBoolean("vip_hud_pro", false)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "⚡ CetusSmart Engine • $gameWeightLabel",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Backend: ${smartProfile.backend} • Escala: ${(smartProfile.resolutionMultiplier * 100).toInt()}% • CetusGuard Ativo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                    if (vipHudEnabled) {
                        val tempIntent = remember {
                            activity.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
                        }
                        val tempC = (tempIntent?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 350) ?: 350) / 10f
                        val ramMb = remember { org.vita3k.emulator.NativeLib.getProcessRssMb() }
                        Text(
                            text = "👑 HUD Pro VIP • Temp: ${tempC}°C • RAM: ${ramMb} MB",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFD700)
                        )
                    }
                }
            }

            uiState.statusMessage?.let { message ->
                PauseStatusBanner(message = message)
            }

            PauseTabRow(
                selected = selectedTab,
                onSelected = onSelectedTabChange
            )

            when (selectedTab) {
                PauseMenuTab.Session -> SessionTab(
                    activity = activity,
                    sessionViewModel = sessionViewModel,
                    settingsViewModel = settingsViewModel,
                    onOpenSettingsTab = onOpenSettingsTab,
                    onNeedsRestart = onNeedsRestart
                )
                PauseMenuTab.Controls -> ControlsTab(
                    activity = activity,
                    sessionViewModel = sessionViewModel,
                    onShowHelp = onShowHelp
                )
                PauseMenuTab.Controller -> ControllerTab(
                    activity = activity,
                    sessionViewModel = sessionViewModel,
                    globalSettingsViewModel = globalSettingsViewModel,
                    connectedGamepads = connectedGamepads,
                    onShowHelp = onShowHelp
                )
                PauseMenuTab.Settings -> EmbeddedSettingsTab(
                    activity = activity,
                    sessionViewModel = sessionViewModel,
                    settingsViewModel = settingsViewModel,
                    globalSettingsViewModel = globalSettingsViewModel,
                    titleId = uiState.titleId,
                    requestedScope = requestedSettingsScope,
                    onScopeRequestConsumed = onSettingsScopeRequestConsumed,
                    onSaved = { restartRequired ->
                        if (restartRequired.isEmpty()) {
                            sessionViewModel.showStatusMessage(activity.getString(R.string.emulation_settings_saved))
                        } else {
                            onNeedsRestart(restartRequired)
                        }
                    },
                    onShowHelp = onShowHelp
                )
            }
        }
    }
}

@Composable
private fun PauseHeader(
    title: String,
    subtitle: String,
    onClose: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.emulation_menu_close),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun PauseTabRow(
    selected: PauseMenuTab,
    onSelected: (PauseMenuTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PauseMenuTab.entries.forEach { tab ->
            FilterChip(
                selected = selected == tab,
                onClick = { onSelected(tab) },
                colors = settingsFilterChipColors(),
                leadingIcon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@Composable
private fun PauseStatusBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}
@Composable
private fun SessionTab(
    activity: Emulator,
    sessionViewModel: EmulationSessionViewModel,
    settingsViewModel: SettingsViewModel,
    onOpenSettingsTab: () -> Unit,
    onNeedsRestart: (List<RestartRequiredSetting>) -> Unit
) {
    val uiState = sessionViewModel.uiState
    val settingsLoaded = uiState.titleId.isNotBlank() && settingsViewModel.isLoaded(uiState.titleId)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilledTonalButton(
                onClick = { sessionViewModel.togglePause(activity) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (uiState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = null
                )
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(stringResource(if (uiState.isPaused) R.string.emulation_resume else R.string.emulation_pause))
            }
            FilledTonalButton(
                onClick = { sessionViewModel.requestExit() },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(
                    text = stringResource(R.string.emulation_exit),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Perfil de Desempenho - CetusX",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {                    val applyInGameProfile: (Int, String) -> Unit = { mode, label ->
                        val sensitiveGpuGames = setOf(
                            "PCSA00014", "PCSD00021", "PCSF00024", // Unit 13
                            "PCSA00029", "PCSF00001",              // Uncharted: Golden Abyss
                            "PCSA00011", "PCSF00024"               // Gravity Rush
                        )
                        val isSensitiveGame = uiState.titleId.uppercase() in sensitiveGpuGames

                        settingsViewModel.update {
                            when (mode) {
                                0 -> {
                                    resolutionMultiplier = if (isSensitiveGame) 0.75f else 0.50f
                                    highAccuracy = isSensitiveGame
                                    disableSurfaceSync = !isSensitiveGame
                                    anisotropicFiltering = 1
                                    screenFilter = if (isSensitiveGame) "Bilinear" else "Nearest"
                                    vSync = false
                                    vblankRate = 60
                                    turboMode = true
                                    cpuOpt = true
                                    shaderCache = true
                                    textureCache = true
                                    validationLayer = false
                                    ngsEnable = true
                                }
                                1 -> {
                                    resolutionMultiplier = 0.75f
                                    highAccuracy = isSensitiveGame
                                    disableSurfaceSync = !isSensitiveGame
                                    anisotropicFiltering = 1
                                    screenFilter = "Bilinear"
                                    vSync = false
                                    vblankRate = 90
                                    turboMode = true
                                    cpuOpt = true
                                    shaderCache = true
                                    textureCache = true
                                    validationLayer = false
                                    ngsEnable = true
                                }
                                2 -> {
                                    resolutionMultiplier = 1.0f
                                    highAccuracy = true
                                    disableSurfaceSync = false
                                    anisotropicFiltering = 4
                                    screenFilter = "Bilinear"
                                    vSync = true
                                    vblankRate = 60
                                    turboMode = false
                                    validationLayer = false
                                    ngsEnable = true
                                }
                            }
                        }

                        if (mode == 1) {
                            org.vita3k.emulator.NativeLib.setTargetFps(90)
                        } else if (mode == 2) {
                            org.vita3k.emulator.NativeLib.setTargetFps(60)
                        }

                        settingsViewModel.save(forceCustomConfig = true) { restartRequired ->
                            sessionViewModel.promoteOverlayToGameOverride(activity)
                            val suffix = if (isSensitiveGame) " (Proteção Gráfica Mali ativa)" else ""
                            if (restartRequired.isEmpty()) {
                                sessionViewModel.showStatusMessage("Modo $label ativado!$suffix")
                            } else {
                                onNeedsRestart(restartRequired)
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = { applyInGameProfile(0, "Leve") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Leve", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { applyInGameProfile(1, "Médio") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Médio", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { applyInGameProfile(2, "Pesado") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Pesado", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                                                                    val gameBoostPrefs = remember {
                activity.getSharedPreferences("cetusx_game_fps_boost", android.content.Context.MODE_PRIVATE)
            }
            val currentTitleId = uiState.titleId
            var activeFpsBoost by remember(currentTitleId) {
                mutableStateOf(
                    if (currentTitleId.isNotBlank()) gameBoostPrefs.getInt("boost_$currentTitleId", 0) else 0
                )
            }

                    LaunchedEffect(currentTitleId, activeFpsBoost) {
                        val boostActive = activeFpsBoost > 0
                        org.vita3k.emulator.NativeLib.setTargetFps(activeFpsBoost)
                        org.vita3k.emulator.NativeLib.setSmartFrameSkip(boostActive)
                        org.vita3k.emulator.NativeLib.setVulkanHeavyPassSkip(boostActive)
                    }

                    val applyFpsBoost: (Int) -> Unit = { selectedFps ->
                        val targetFps = if (activeFpsBoost == selectedFps) 0 else selectedFps
                        activeFpsBoost = targetFps

                        if (currentTitleId.isNotBlank()) {
                            gameBoostPrefs.edit().putInt("boost_$currentTitleId", targetFps).apply()
                        }

                        val boostActive = targetFps > 0
                        val sensitiveGpuGames = setOf(
                            "PCSA00014", "PCSD00021", "PCSF00024",
                            "PCSA00029", "PCSF00001",
                            "PCSA00011"
                        )
                        val isSensitiveGame = currentTitleId.uppercase() in sensitiveGpuGames

                        if (boostActive) {
                            settingsViewModel.update {
                                disableSurfaceSync = !isSensitiveGame
                                vSync = false
                                asyncPipelineCompilation = true
                                shaderCache = true
                                textureCache = true
                                turboMode = true
                                cpuOpt = true
                                highAccuracy = isSensitiveGame
                                validationLayer = false
                            }
                        }

                        org.vita3k.emulator.NativeLib.setTargetFps(targetFps)
                        org.vita3k.emulator.NativeLib.setSmartFrameSkip(boostActive)
                        org.vita3k.emulator.NativeLib.setVulkanHeavyPassSkip(boostActive)

                        settingsViewModel.save(forceCustomConfig = true) { restartRequired ->
                            sessionViewModel.promoteOverlayToGameOverride(activity)
                            if (restartRequired.isEmpty()) {
                                val msg = if (boostActive) "FPS-Boost ($targetFps FPS) ativo neste jogo!" else "FPS-Boost desligado"
                                sessionViewModel.showStatusMessage(msg)
                            } else {
                                onNeedsRestart(restartRequired)
                            }
                        }
                    }
                    Text(
                        text = if (activeFpsBoost > 0) "⚡ FPS-Boost Ativo: ${activeFpsBoost} FPS (toque p/ desligar)" else "⚡ FPS-Boost (Por Jogo):",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (activeFpsBoost > 0) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(65, 95, 125).forEach { fpsOption ->
                            if (activeFpsBoost == fpsOption) {
                                FilledTonalButton(
                                    onClick = { applyFpsBoost(fpsOption) },
                                    modifier = Modifier.weight(1f)
                                ) {

                            Text("$fpsOption FPS", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { applyFpsBoost(fpsOption) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("$fpsOption FPS", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

          val vipPrefs = remember {
    activity.getSharedPreferences("aphoros_vip", android.content.Context.MODE_PRIVATE)
          }
        val isVipUser = vipPrefs.getBoolean("is_vip", false) || vipPrefs.getBoolean("is_dev_mode", false)
        val applyVipFpsPreset: (Int) -> Unit = { targetFps ->
            if (!isVipUser) {
                sessionViewModel.showStatusMessage("Recurso exclusivo VIP! Ative o VIP no menu principal.")
            } else {
                settingsViewModel.update {
                    when (targetFps) {
                        40 -> {
                            vblankRate = 40
                            turboMode = false
                        }
                        60 -> {
                            vblankRate = 60
                            turboMode = true
                        }
                        90 -> {
                            vblankRate = 90
                            turboMode = true
                        }
                    }
                }
                org.vita3k.emulator.NativeLib.setTargetFps(targetFps)
                settingsViewModel.save(forceCustomConfig = true) { restartRequired ->
                    sessionViewModel.promoteOverlayToGameOverride(activity)
                    sessionViewModel.showStatusMessage("Preset VIP $targetFps FPS ativado!")
                }
            }
        }


        Text(
            text = if (isVipUser) "⭐ Presets de FPS VIP (Por Jogo)" else "🔒 Presets de FPS (Exclusivo VIP)",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (isVipUser) Color(0xFFFFD700) else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { applyVipFpsPreset(40) },
                modifier = Modifier.weight(1f)
            ) {
                Text("40 FPS", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { applyVipFpsPreset(60) },
                modifier = Modifier.weight(1f)
            ) {
                Text("60 FPS", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
                                OutlinedButton(
                        onClick = { applyVipFpsPreset(90) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("90 FPS", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                val ramScope = rememberCoroutineScope()
                var currentRamMb by remember { mutableStateOf(0) }
                LaunchedEffect(Unit) {
                    while (true) {
                        currentRamMb = withContext(Dispatchers.IO) {
                            NativeLib.getProcessRssMb()
                        }
                        delay(2000L)
                    }
                }

                val ramWarning = currentRamMb >= 1100
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        text = if (ramWarning) "⚠️ RAM: ${currentRamMb} MB (Auto-Limpeza Ativa)" else "🧠 RAM em uso: ${currentRamMb} MB / 1100 MB",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (ramWarning) Color(0xFFFFB74D) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            ramScope.launch {
                                val freed = withContext(Dispatchers.IO) {
                                    System.gc()
                                    Runtime.getRuntime().gc()
                                    NativeLib.performRamCleanup(true)
                                }
                                currentRamMb = withContext(Dispatchers.IO) {
                                    NativeLib.getProcessRssMb()
                                }
                                sessionViewModel.showStatusMessage("RAM otimizada! (${freed} MB liberados • Atual: ${currentRamMb} MB)")
                            }
                        }
                    ) {
                        Text("Limpar RAM", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        
        CustomConfigSection(
            settingsLoaded = settingsLoaded,
            hasCustomConfig = settingsViewModel.hasCustomConfig,
            saving = settingsViewModel.saving,
            onSave = {
                settingsViewModel.save(forceCustomConfig = true) { restartRequired ->
                    sessionViewModel.promoteOverlayToGameOverride(activity)
                    if (restartRequired.isEmpty()) {
                        sessionViewModel.showStatusMessage(activity.getString(R.string.emulation_settings_saved))
                    } else {
                        onNeedsRestart(restartRequired)
                    }
                }
            },
            onReset = {
                settingsViewModel.deleteCustomConfig { restartRequired ->
                    sessionViewModel.clearGameOverlayOverride(activity)
                    if (restartRequired.isEmpty()) {
                        sessionViewModel.showStatusMessage(activity.getString(R.string.emulation_settings_saved))
                    } else {
                        onNeedsRestart(restartRequired)
                    }
                }
            },
            onOpenSettings = onOpenSettingsTab
        )

        if (!settingsLoaded) {
            SettingsLoadingState(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun CustomConfigSection(
    settingsLoaded: Boolean,
    hasCustomConfig: Boolean,
    saving: Boolean,
    onSave: () -> Unit,
    onReset: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.emulation_custom_config),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(
                    if (hasCustomConfig) {
                        R.string.emulation_custom_config_active
                    } else {
                        R.string.emulation_custom_config_inactive
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onSave,
                    enabled = settingsLoaded && !saving,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text(
                        text = stringResource(
                            if (hasCustomConfig) {
                                R.string.emulation_save_config_short
                            } else {
                                R.string.emulation_create_config_short
                            }
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onReset,
                    enabled = settingsLoaded && hasCustomConfig && !saving,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text(
                        text = stringResource(R.string.emulation_reset_config_short),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                enabled = settingsLoaded
            ) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(stringResource(R.string.emulation_open_settings_short))
            }
        }
    }
}

@Composable
private fun ControlsTab(
    activity: Emulator,
    sessionViewModel: EmulationSessionViewModel,
    onShowHelp: (SettingsHelpEntry) -> Unit
) {
    val uiState = sessionViewModel.uiState

    OverlaySettingsRows(
        overlayConfig = sessionViewModel.currentOverlayConfig(),
        onOverlayConfigChange = { updated ->
            sessionViewModel.updateOverlayConfig(activity) { updated }
        },
        onShowHelp = onShowHelp,
        controllerConnected = uiState.controllerConnected,
        onStartControlsEditor = { sessionViewModel.startControlsEditor(activity) },
        onResetControlsLayout = { sessionViewModel.resetControlsLayout(activity) }
    )

            val vipPrefsControls = remember {
            activity.getSharedPreferences("aphorosv_vip", android.content.Context.MODE_PRIVATE)
        }
        val isVipControls = vipPrefsControls.getBoolean("is_vip", false) || vipPrefsControls.getBoolean("is_dev_mode", false)
        
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isVipControls) "⭐ Presets Extras de Controle VIP" else "🔒 Presets Extras de Controle (VIP)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isVipControls) Color(0xFFFFD700) else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (!isVipControls) {
                            sessionViewModel.showStatusMessage("Preset exclusivo VIP!")
                        } else {
                            val current = sessionViewModel.currentOverlayConfig()
                            sessionViewModel.updateOverlayConfig(activity) { current.copy(overlayOpacity = 42) }
                            sessionViewModel.showStatusMessage("Preset VIP: Visão Limpa (42% opacidade)")
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Visão Limpa", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        if (!isVipControls) {
                            sessionViewModel.showStatusMessage("Preset exclusivo VIP!")
                        } else {
                            val current = sessionViewModel.currentOverlayConfig()
                            sessionViewModel.updateOverlayConfig(activity) { current.copy(overlayOpacity = 85, overlayScale = 112) }
                            sessionViewModel.showStatusMessage("Preset VIP: Ação / Rayman Pro")
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Ação Pro", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
@Composable
private fun ControllerTab(
    activity: Emulator,
    sessionViewModel: EmulationSessionViewModel,
    globalSettingsViewModel: SettingsViewModel,
    connectedGamepads: List<org.vita3k.emulator.ConnectedGamepad>,
    onShowHelp: (SettingsHelpEntry) -> Unit
) {
    if (!globalSettingsViewModel.isLoaded(titleId = null)) {
        SettingsLoadingState(modifier = Modifier.fillMaxWidth())
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { globalSettingsViewModel.discardChanges() },
                enabled = globalSettingsViewModel.isDirty && !globalSettingsViewModel.saving,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.settings_discard))
            }
            FilledTonalButton(
                onClick = {
                    globalSettingsViewModel.save {
                        globalSettingsViewModel.load(titleId = null, force = true)
                        sessionViewModel.showStatusMessage(activity.getString(R.string.emulation_settings_saved))
                    }
                },
                enabled = globalSettingsViewModel.isDirty && !globalSettingsViewModel.saving,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(stringResource(R.string.settings_save_cd))
            }
        }

        ControllerMappingSections(
            cfg = globalSettingsViewModel.config,
            connectedGamepads = connectedGamepads,
            onUpdate = globalSettingsViewModel::update,
            onShowHelp = onShowHelp
        )
    }
}

@Composable
private fun EmbeddedSettingsTab(
    activity: Emulator,
    sessionViewModel: EmulationSessionViewModel,
    settingsViewModel: SettingsViewModel,
    globalSettingsViewModel: SettingsViewModel,
    titleId: String,
    requestedScope: PauseSettingsScope?,
    onScopeRequestConsumed: () -> Unit,
    onSaved: (List<RestartRequiredSetting>) -> Unit,
    onShowHelp: (SettingsHelpEntry) -> Unit
) {
    val customSettingsLoaded = titleId.isNotBlank() && settingsViewModel.isLoaded(titleId)
    val globalSettingsLoaded = globalSettingsViewModel.isLoaded(titleId = null)
    val customCategories = remember {
        settingsCategories(isPerApp = true).filter { it != SettingsCategory.Controls }
    }
    val globalCategories = remember {
        settingsCategories(isPerApp = false).filter { it != SettingsCategory.Controls }
    }
    var activeScope by remember { mutableStateOf(PauseSettingsScope.Global) }
    var selectedCustomCategory by remember { mutableStateOf(SettingsCategory.Gpu) }
    var selectedGlobalCategory by remember { mutableStateOf(SettingsCategory.Gpu) }

    LaunchedEffect(requestedScope) {
        if (requestedScope != null) {
            activeScope = requestedScope
            onScopeRequestConsumed()
        }
    }

    LaunchedEffect(customCategories, selectedCustomCategory) {
        if (selectedCustomCategory !in customCategories) {
            selectedCustomCategory = customCategories.firstOrNull() ?: SettingsCategory.Core
        }
    }

    LaunchedEffect(globalCategories, selectedGlobalCategory) {
        if (selectedGlobalCategory !in globalCategories) {
            selectedGlobalCategory = globalCategories.firstOrNull() ?: SettingsCategory.Core
        }
    }

    val activeViewModel = if (activeScope == PauseSettingsScope.Global) {
        globalSettingsViewModel
    } else {
        settingsViewModel
    }
    val categories = if (activeScope == PauseSettingsScope.Global) {
        globalCategories
    } else {
        customCategories
    }
    val selectedCategory = if (activeScope == PauseSettingsScope.Global) {
        selectedGlobalCategory
    } else {
        selectedCustomCategory
    }
    val settingsLoaded = if (activeScope == PauseSettingsScope.Global) {
        globalSettingsLoaded
    } else {
        customSettingsLoaded
    }

    fun saveActiveSettings() {
        if (activeScope == PauseSettingsScope.Global) {
            globalSettingsViewModel.save { restartRequired ->
                if (!settingsViewModel.hasCustomConfig && !settingsViewModel.isDirty) {
                    settingsViewModel.load(titleId, force = true)
                }
                onSaved(restartRequired)
            }
        } else {
            settingsViewModel.save(forceCustomConfig = true, onSaved = onSaved)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!settingsLoaded) {
            SettingsLoadingState(modifier = Modifier.fillMaxWidth())
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeScope == PauseSettingsScope.Global,
                onClick = { activeScope = PauseSettingsScope.Global },
                colors = settingsFilterChipColors(),
                label = { Text(stringResource(R.string.settings_title)) }
            )
            FilterChip(
                selected = activeScope == PauseSettingsScope.CustomConfig,
                onClick = { activeScope = PauseSettingsScope.CustomConfig },
                colors = settingsFilterChipColors(),
                label = { Text(stringResource(R.string.emulation_custom_config)) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { activeViewModel.discardChanges() },
                enabled = activeViewModel.isDirty && !activeViewModel.saving,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.settings_discard))
            }
            FilledTonalButton(
                onClick = ::saveActiveSettings,
                enabled = activeViewModel.isDirty && !activeViewModel.saving,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(stringResource(R.string.settings_save_cd))
            }
        }
        if (activeScope == PauseSettingsScope.CustomConfig) {
            SettingsNote(
                text = stringResource(
                    if (settingsViewModel.hasCustomConfig) {
                        R.string.settings_custom_config_banner
                    } else {
                        R.string.emulation_custom_config_inactive
                    }
                ),
                color = if (settingsViewModel.hasCustomConfig) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        SettingsCategoryStrip(
            categories = categories,
            selectedCategory = selectedCategory,
            onCategorySelected = {
                if (activeScope == PauseSettingsScope.Global) {
                    selectedGlobalCategory = it
                } else {
                    selectedCustomCategory = it
                }
            }
        )

        SettingsCategoryBody(
            category = selectedCategory,
            cfg = activeViewModel.config,
            overlayConfig = sessionViewModel.currentOverlayConfig(),
            modulesList = emptyList(),
            modulesSearch = "",
            onModulesSearchChange = {},
            onToggleModule = {},
            supportedMemoryMappingMask = activeViewModel.supportedMemoryMappingMask,
            customDriverLoadStatus = activeViewModel.customDriverLoadStatus,
            availableCameras = activeViewModel.availableCameras,
            availableAdhocAddresses = emptyList(),
            currentStoragePath = activeViewModel.currentStoragePath,
            defaultStoragePath = activeViewModel.defaultStoragePath,
            onChangeStorageFolder = {},
            onResetStorageFolder = {},
            installedCustomDrivers = activeViewModel.installedCustomDrivers,
            customDriverBusy = activeViewModel.customDriverBusy,
            onInstallCustomDriver = {},
            onDownloadCustomDriver = {},
            onRequestRemoveCustomDriver = { activeViewModel.removeCustomDriver(it) },
            isPerApp = activeScope == PauseSettingsScope.CustomConfig,
            showCustomDriverManagement = false,
            allowClearAllCustomConfigs = false,
            allowStorageFolderManagement = false,
            allowCameraImagePicker = false,
            onPickCameraImage = {},
            onClearAllCustomConfigs = {},
            onSelectCustomDriver = { activeViewModel.selectCustomDriver(it) },
            onUpdate = { block -> activeViewModel.update(block) },
            onOverlayConfigChange = { updated ->
                sessionViewModel.updateOverlayConfig(activity) { updated }
            },
            onStartControlsEditor = {
                sessionViewModel.closeMenu(activity)
                sessionViewModel.startControlsEditor(activity)
            },
            onResetControlsLayout = { sessionViewModel.resetControlsLayout(activity) },
            controllerConnected = sessionViewModel.uiState.controllerConnected,
            onShowHelp = onShowHelp
        )
    }
}

@Composable
private fun ControlsEditorBar(
    visibleState: MutableTransitionState<Boolean>,
    onDone: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(180)),
        modifier = modifier
    ) {
        OverlayEditorPalette(
            onDone = onDone,
            onReset = onReset,
            modifier = modifier
        )
    }
}
