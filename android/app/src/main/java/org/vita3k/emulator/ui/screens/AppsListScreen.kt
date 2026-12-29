package org.vita3k.emulator.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.vita3k.emulator.R
import org.vita3k.emulator.data.AppInfo
import org.vita3k.emulator.data.FirmwareInstallState
import org.vita3k.emulator.data.SortOption
import org.vita3k.emulator.data.UpdateCheckResult
import org.vita3k.emulator.data.ViewMode
import org.vita3k.emulator.ui.viewmodel.AppAction
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.AddAPhoto
import org.vita3k.emulator.ui.CetusProfileManager
import org.vita3k.emulator.ui.CetusHardwareTuner
import androidx.compose.material.icons.filled.Language
import org.vita3k.emulator.ui.CetusPatchHubScreen
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
data class CetusGameItem(
    val titleId: String,
    val title: String,
    val iconBitmap: ImageBitmap?
)

@Composable
fun AppsListScreen(
    apps: List<AppInfo>,
    initialized: Boolean,
    loading: Boolean,
    appVersion: String,
    searchQuery: String,
    sortOption: SortOption,
    viewMode: ViewMode,
    updateCheckInProgress: Boolean,
    updateCheckResult: UpdateCheckResult?,
    firmwareInstallState: FirmwareInstallState,
    actionInProgress: Boolean,
    actionResultMessage: String?,
    selectionMode: Boolean = false,
    selectedAppIds: Set<String> = emptySet(),
    resolveAvailableActions: (AppInfo) -> Set<AppAction> = { emptySet() },
    onAppSelected: (AppInfo) -> Unit,
    onRunAppAction: (AppInfo, AppAction) -> Unit = { _, _ -> },
    onPrepareAppActions: (AppInfo) -> Unit = {},
    onShowAppInfo: (AppInfo) -> Unit = {},
    onToggleAppSelection: (AppInfo) -> Unit = {},
    onSetSelectionMode: (Boolean) -> Unit = {},
    onSelectAllVisible: () -> Unit = {},
    onRunBatchDeleteSelected: () -> Unit = {},
    onDismissActionResult: () -> Unit = {},
    onSearchChanged: (String) -> Unit = {},
    onSortChanged: (SortOption) -> Unit = {},
    onViewModeToggle: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onDismissUpdateCheckResult: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onInstallClick: () -> Unit = {},
    onDownloadMainFirmware: () -> Unit = {},
    onDownloadFontPackage: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenVip: () -> Unit = {},
    onOpenTrophyManager: () -> Unit = {},
    onOpenUserManagement: () -> Unit = {},
    onOpenWelcomeScreen: () -> Unit = {},
    onOpenCustomConfig: (AppInfo) -> Unit = {},
    onCreateAppShortcut: (AppInfo) -> Unit = {},
        onInstallVpkPath: (String) -> Unit = {}
) {
            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                onRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

        LaunchedEffect(initialized, apps.size) {
        if (apps.isEmpty()) {
            repeat(8) {
                onRefresh()
                kotlinx.coroutines.delay(500L)
            }
        }
        }


        val cetusGames = apps.map { app ->
        CetusGameItem(
            titleId = app.titleId,
            title = app.title,
            iconBitmap = app.iconPath?.let { path ->
                try {
                    BitmapFactory.decodeFile(path)?.asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
        )
        }

    CetusHomeScreen(
        games = cetusGames,
        performanceModeLabel = "Desempenho Máximo",
        onLaunchGame = { item ->
            apps.firstOrNull { it.titleId == item.titleId }?.let { onAppSelected(it) }
        },
        onInstallGame = onInstallClick,
        onOpenPerformanceMenu = onOpenSettings,
        onOpenChat = onOpenUserManagement,
        onOpenSettings = onOpenSettings,
        onOpenVip = onOpenVip,
                onOpenProfile = onOpenUserManagement,
        onOpenAbout = onOpenWelcomeScreen,
        onInstallVpkPath = onInstallVpkPath
    )
}

@Composable
private fun CetusHomeScreen(
    games: List<CetusGameItem>,
    performanceModeLabel: String,
    onLaunchGame: (CetusGameItem) -> Unit,
    onInstallGame: () -> Unit,
    onOpenPerformanceMenu: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAbout: () -> Unit,
    onInstallVpkPath: (String) -> Unit
) {
    val context = LocalContext.current
    var customWallpaperUri by remember { mutableStateOf(CetusWallpaperManager.getWallpaperUri(context)) }
    var customBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showVitaDbStore by remember { mutableStateOf(false) }
        var showPatchHub by remember { mutableStateOf(false) }

    LaunchedEffect(customWallpaperUri) {
        customBitmap = withContext(Dispatchers.IO) {
            customWallpaperUri?.let { uri ->
                try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            CetusWallpaperManager.saveWallpaperUri(context, uri)
            customWallpaperUri = uri
        }
    }
        val avatarRev by CetusProfileManager.avatarRevision
    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            CetusProfileManager.saveAvatarFromUri(context, uri)
        }
    }
        val vipPrefs = remember { context.getSharedPreferences("aphoros_vip", android.content.Context.MODE_PRIVATE) }
    val levelInfo = remember(avatarRev) {
        val bronze = vipPrefs.getInt("trophies_bronze", 0)
        val silver = vipPrefs.getInt("trophies_silver", 0)
        val gold = vipPrefs.getInt("trophies_gold", 0)
        val platinum = vipPrefs.getInt("trophies_plat", 0)
        CetusProfileManager.calculateLevelFromTrophies(
            bronze = bronze,
            silver = silver,
            gold = gold,
            platinum = platinum
        )
    }
        val tunerPrefs = remember { context.getSharedPreferences("cetus_hardware_tuner", android.content.Context.MODE_PRIVATE) }
    var activePerfLabel by remember {
        mutableStateOf(
            tunerPrefs.getString("saved_perf_label", null) ?: run {
                val rec = CetusHardwareTuner.detectAndRecommend(context)
                val autoLabel = when (rec.recommendedMode) {
                    "LEVE" -> "Auto: Modo Leve"
                    "MEDIO" -> "Auto: Modo Médio"
                    else -> "Auto: Máximo"
                }
                tunerPrefs.edit()
                    .putString("saved_perf_label", autoLabel)
                    .putString("active_mode", rec.recommendedMode)
                    .putFloat("resolution_scale", rec.resolutionScale)
                    .putInt("target_fps", rec.targetFps)
                    .putBoolean("smart_frame_skip", rec.smartFrameSkip)
                    .putBoolean("heavy_pass_skip", rec.heavyPassSkip)
                    .apply()
                autoLabel
            }
        )
    }
    var perfMenuExpanded by remember { mutableStateOf(false) }



        if (showVitaDbStore) {
        VitaDbStoreScreen(
            onClose = { showVitaDbStore = false },
            onInstallVpkPath = onInstallVpkPath
        )
        return
    }

    if (showPatchHub) {
        CetusPatchHubScreen(
            onClose = { showPatchHub = false }
        )
        return
    }

        Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E131B))
    ) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap!!,
                contentDescription = "Tema de fundo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (customWallpaperUri == null) {
            Image(
                painter = painterResource(id = R.drawable.theme_vip_kraken),
                contentDescription = "Fundo padrão CetusX",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.65f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "CetusX",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CetusX",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(12.dp))

                // Pílula de Perfil Auto-Ajustável (GPU / RAM)
                Box {
                    Surface(
                        onClick = { perfMenuExpanded = true },
                        shape = CircleShape,
                        color = Color(0xFF1E293B).copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Text(
                            text = activePerfLabel,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = perfMenuExpanded,
                        onDismissRequest = { perfMenuExpanded = false },
                        modifier = Modifier.background(Color(0xFF111827))
                    ) {
                        DropdownMenuItem(
                            text = {
                                val gpuInfo = remember { CetusHardwareTuner.detectAndRecommend(context) }
                                Column {
                                    Text(
                                        text = "Auto-Ajustar (${gpuInfo.gpuName})",
                                        color = Color(0xFF4FC3F7),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Recomendado: ${gpuInfo.recommendedMode} (${String.format("%.1f", gpuInfo.totalRamGb)} GB RAM)",
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontSize = 11.sp
                                    )
                                }
                            },
                                                    onClick = {
                            val rec = CetusHardwareTuner.detectAndRecommend(context)
                            val label = when (rec.recommendedMode) {
                                "LEVE" -> "Auto: Modo Leve"
                                "MEDIO" -> "Auto: Modo Médio"
                                else -> "Auto: Máximo"
                            }
                            tunerPrefs.edit()
                                .putString("saved_perf_label", label)
                                .putString("active_mode", rec.recommendedMode)
                                .putFloat("resolution_scale", rec.resolutionScale)
                                .putInt("target_fps", rec.targetFps)
                                .putBoolean("smart_frame_skip", rec.smartFrameSkip)
                                .putBoolean("heavy_pass_skip", rec.heavyPassSkip)
                                .apply()
                            CetusHardwareTuner.applyProfileToConfigYml(
                                context = context,
                                mode = rec.recommendedMode,
                                resolutionScale = rec.resolutionScale,
                                targetFps = rec.targetFps,
                                smartFrameSkip = rec.smartFrameSkip,
                                heavyPassSkip = rec.heavyPassSkip
                            )
                            activePerfLabel = label
                            perfMenuExpanded = false
                            Toast.makeText(context, "Calibrado para ${rec.gpuName}: ${rec.recommendedMode}", Toast.LENGTH_SHORT).show()
                        }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    DropdownMenuItem(
                        text = { Text("Modo Leve (0.50x • 65 FPS)", color = Color.White) },
                        onClick = {
                            tunerPrefs.edit()
                                .putString("saved_perf_label", "Modo Leve")
                                .putString("active_mode", "LEVE")
                                .putFloat("resolution_scale", 0.50f)
                                .putInt("target_fps", 65)
                                .putBoolean("smart_frame_skip", true)
                                .putBoolean("heavy_pass_skip", true)
                                .apply()
                            CetusHardwareTuner.applyProfileToConfigYml(
                                context = context,
                                mode = "LEVE",
                                resolutionScale = 0.50f,
                                targetFps = 65,
                                smartFrameSkip = true,
                                heavyPassSkip = true
                            )
                            activePerfLabel = "Modo Leve"
                            perfMenuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Modo Médio (0.75x • 65 FPS)", color = Color.White) },
                        onClick = {
                            tunerPrefs.edit()
                                .putString("saved_perf_label", "Modo Médio")
                                .putString("active_mode", "MEDIO")
                                .putFloat("resolution_scale", 0.75f)
                                .putInt("target_fps", 65)
                                .putBoolean("smart_frame_skip", false)
                                .putBoolean("heavy_pass_skip", true)
                                .apply()
                            CetusHardwareTuner.applyProfileToConfigYml(
                                context = context,
                                mode = "MEDIO",
                                resolutionScale = 0.75f,
                                targetFps = 65,
                                smartFrameSkip = false,
                                heavyPassSkip = true
                            )
                            activePerfLabel = "Modo Médio"
                            perfMenuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Desempenho Máximo (1.0x • 95 FPS)", color = Color(0xFFFFD700)) },
                        onClick = {
                            tunerPrefs.edit()
                                .putString("saved_perf_label", "Desempenho Máximo")
                                .putString("active_mode", "PESADO")
                                .putFloat("resolution_scale", 1.00f)
                                .putInt("target_fps", 95)
                                .putBoolean("smart_frame_skip", false)
                                .putBoolean("heavy_pass_skip", false)
                                .apply()
                            CetusHardwareTuner.applyProfileToConfigYml(
                                context = context,
                                mode = "PESADO",
                                resolutionScale = 1.00f,
                                targetFps = 95,
                                smartFrameSkip = false,
                                heavyPassSkip = false
                            )
                            activePerfLabel = "Desempenho Máximo"
                            perfMenuExpanded = false
                        }
                    )

                }
            }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Cápsula de Perfil (Foto + Nível + Barra de XP) ao lado do Chat
                Row(
                    
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF1E293B).copy(alpha = 0.72f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .clickable { avatarPickerLauncher.launch(arrayOf("image/*")) }
                    .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0E131B))
                        .border(1.5.dp, Color(0xFFFFD700), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val avatarBitmap = remember(avatarRev) {
                        CetusProfileManager.loadAvatarBitmap(context)
                    }

                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap,
                            contentDescription = "Foto de Perfil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = "Escolher Foto",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = "Nv. ${levelInfo.level} • ${levelInfo.totalXp} XP",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(70.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(levelInfo.progressFraction)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF4FC3F7), Color(0xFFFFD700))
                                    )
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    onClick = onOpenChat,
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E293B).copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = "Chat",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Chat",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Mais opções",
                            tint = Color.White
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(Color(0xFF1A222B))
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Adicionar Tema",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Color(0xFF4FC3F7)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                wallpaperPickerLauncher.launch(arrayOf("image/*"))
                            }
                        )

                        if (customWallpaperUri != null) {
                            DropdownMenuItem(
                                text = { Text("Restaurar Tema Padrão", color = Color.LightGray) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = Color.LightGray
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    CetusWallpaperManager.saveWallpaperUri(context, null)
                                    customWallpaperUri = null
                                }
                            )
                        }

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "VitaDB (VIP)",
                                    color = Color(0xFFFFD700),
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD700)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                showVitaDbStore = true
                            }
                        )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Hub PT-BR & Texturas",
                                color = Color(0xFF4FC3F7),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = Color(0xFF4FC3F7)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            showPatchHub = true
                        }
                    )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Adicionar Jogo",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Color(0xFF4FC3F7)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onInstallGame()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Configurações", color = Color.White) },
                            leadingIcon = {
                                Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenSettings()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("VIP", color = Color(0xFFFFD700)) },
                            leadingIcon = {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFD700))
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenVip()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Perfil de Usuário", color = Color.White) },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color.White)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenProfile()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Sobre o App", color = Color.White) },
                            leadingIcon = {
                                Icon(Icons.Default.Info, contentDescription = null, tint = Color.White)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenAbout()
                            }
                        )
                    }
                }
            }
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            contentPadding = PaddingValues(horizontal = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)
        ) {
            items(games, key = { it.titleId }) { game ->
                CetusGameCard(
                    game = game,
                    onClick = { onLaunchGame(game) }
                )
            }
        }
    }
}
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun VitaDbStoreScreen(
    onClose: () -> Unit,
    onInstallVpkPath: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vitaDbUrl = remember {
        listOf("https://www.rinnegatamante", ".eu/vitadb/#/").joinToString("")
    }

    var pageProgress by remember { mutableIntStateOf(0) }
    var downloadingFileName by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

        fun downloadAndInstallVpk(
        fileUrl: String,
        userAgent: String,
        contentDisposition: String?,
        mimeType: String?
    ) {
        val cookies = CookieManager.getInstance().getCookie(fileUrl)
        downloadingFileName = "Preparando download..."
        downloadProgress = 0f

        scope.launch(Dispatchers.IO) {
            var activeConn: HttpURLConnection? = null
            try {
                                val downloadDir = File(context.cacheDir, "vitadb_downloads").apply { mkdirs() }
                downloadDir.listFiles()?.forEach { it.delete() }

                var currentUrl = fileUrl
                var redirects = 0
                while (redirects in 0..8) {
                    val c = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        instanceFollowRedirects = false
                        connectTimeout = 30000
                        readTimeout = 120000
                        setRequestProperty("User-Agent", userAgent)
                        setRequestProperty("Referer", "https://rinnegatamante.eu")
                        setRequestProperty("Accept", "*/*")
                        setRequestProperty("Accept-Encoding", "identity")
                        if (!cookies.isNullOrEmpty()) {
                            setRequestProperty("Cookie", cookies)
                        }
                    }
                    val code = c.responseCode
                    if (code in 300..399) {
                        val location = c.getHeaderField("Location")
                        c.disconnect()
                        if (location.isNullOrEmpty()) {
                            throw Exception("Redirecionamento inválido")
                        }
                        currentUrl = URL(URL(currentUrl), location).toString()
                        redirects++
                    } else {
                        activeConn = c
                        break
                    }
                }

                val conn = activeConn ?: throw Exception("Muitos redirecionamentos")
                if (conn.responseCode !in 200..299) {
                    val errCode = conn.responseCode
                    conn.disconnect()
                    throw Exception("Servidor retornou erro HTTP $errCode")
                }

                val realDisposition = conn.getHeaderField("Content-Disposition") ?: contentDisposition
                val displayName = URLUtil.guessFileName(currentUrl, realDisposition, mimeType)

                withContext(Dispatchers.Main) {
                    downloadingFileName = displayName
                }

                // Usa nome ASCII simples sem espaços/símbolos para o fopen() do C++ nunca falhar
                val rawOutFile = File(downloadDir, "download_temp.vpk")
                if (rawOutFile.exists()) rawOutFile.delete()

                val totalBytes = conn.contentLength.toLong()
                conn.inputStream.use { input ->
                    FileOutputStream(rawOutFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val prog = (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f)
                                withContext(Dispatchers.Main) { downloadProgress = prog }
                            }
                        }
                        output.flush()
                    }
                }
                conn.disconnect()

                val isValidZip = rawOutFile.length() > 100 && rawOutFile.inputStream().use { ins ->
                    val sig = ByteArray(2)
                    ins.read(sig) == 2 && sig[0] == 0x50.toByte() && sig[1] == 0x4B.toByte()
                }
                if (!isValidZip) {
                    rawOutFile.delete()
                    throw Exception("Arquivo baixado inválido ou corrompido")
                }

                // Se dentro do arquivo vier outro .vpk empacotado, extrai ele; senão usa o próprio
                var fileToInstall = rawOutFile
                java.util.zip.ZipInputStream(rawOutFile.inputStream().buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && entry.name.endsWith(".vpk", ignoreCase = true)) {
                            val extractedVpk = File(downloadDir, "extracted_homebrew.vpk")
                            FileOutputStream(extractedVpk).use { fos ->
                                zis.copyTo(fos)
                            }
                            if (extractedVpk.length() > 100) {
                                fileToInstall = extractedVpk
                                break
                            }
                        }
                        entry = zis.nextEntry
                    }
                }

                                                withContext(Dispatchers.Main) {
                    downloadingFileName = "Instalando jogo..."
                }

                val installedTitleId = installVpkDirectlyInKotlin(context, fileToInstall)
                rawOutFile.delete()
                if (fileToInstall != rawOutFile) fileToInstall.delete()

                withContext(Dispatchers.Main) {
                    downloadingFileName = null
                    Toast.makeText(
                        context,
                        "Jogo instalado com sucesso! ($installedTitleId)",
                        Toast.LENGTH_LONG
                    ).show()
                    onClose()
                }

            } catch (e: Exception) {
                activeConn?.disconnect()
                withContext(Dispatchers.Main) {
                    downloadingFileName = null
                    Toast.makeText(
                        context,
                        "Erro ao baixar: ${e.message ?: "falha na rede"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1318))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141C26))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White
                    )
                }
                Text(
                    text = "VitaDB — Homebrews & Fan-Ports (VIP)",
                    color = Color(0xFFFFD700),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Toque no jogo para baixar e instalar",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier.padding(end = 12.dp)
            )
        }

        if (pageProgress in 1..99) {
            LinearProgressIndicator(
                progress = { pageProgress / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFFFD700)
            )
        }

        if (downloadingFileName != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Baixando $downloadingFileName (${(downloadProgress * 100).toInt()}%)...",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF4FC3F7)
                )
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val clickedUrl = request?.url?.toString() ?: return false
                            if (clickedUrl.contains("get_hb_url.php") ||
                                clickedUrl.endsWith(".vpk", ignoreCase = true) ||
                                clickedUrl.endsWith(".zip", ignoreCase = true)
                            ) {
                                val ua = view?.settings?.userAgentString ?: "Mozilla/5.0 (Android; CetusX)"
                                downloadAndInstallVpk(clickedUrl, ua, null, "application/octet-stream")
                                return true
                            }
                            return false
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            pageProgress = newProgress
                        }
                    }
                    setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                        downloadAndInstallVpk(url, userAgent, contentDisposition, mimeType)
                    }
                    loadUrl(vitaDbUrl)
                }
            }
        )
    }
}
@Composable
private fun CetusGameCard(
    game: CetusGameItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF182026).copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0E1419)),
                contentAlignment = Alignment.Center
            ) {
                if (game.iconBitmap != null) {
                    Image(
                        bitmap = game.iconBitmap,
                        contentDescription = game.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = game.title.take(2).uppercase(),
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = game.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

object CetusWallpaperManager {
    private const val PREFS_NAME = "cetusx_wallpaper_prefs"
    private const val KEY_WALLPAPER_URI = "custom_wallpaper_uri"

    fun saveWallpaperUri(context: Context, uri: Uri?) {
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            if (uri != null) {
                putString(KEY_WALLPAPER_URI, uri.toString())
            } else {
                remove(KEY_WALLPAPER_URI)
            }
        }
    }

    fun getWallpaperUri(context: Context): Uri? {
        val uriString = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_WALLPAPER_URI, null)
        return uriString?.let { Uri.parse(it) }
    }
}

@Composable
fun AppIcon(
    app: AppInfo,
    modifier: Modifier = Modifier,
    size: Int = 56
) {
    val bitmap = remember(app.iconPath) {
        app.iconPath?.let { path ->
            try {
                BitmapFactory.decodeFile(path)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }

    Box(
        modifier = modifier
            .size(size.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0E1419)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = app.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = app.title.take(2).uppercase(),
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CompatBadge(
    app: AppInfo,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = Color(0xFF4CAF50).copy(alpha = 0.2f),
        border = BorderStroke(1.dp, Color(0xFF4CAF50).copy(alpha = 0.6f))
    ) {
        Text(
            text = "PS Vita",
            color = Color(0xFF4CAF50),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
private fun installVpkDirectlyInKotlin(context: android.content.Context, vpkFile: File): String {
    var paramSfoBytes: ByteArray? = null

    // 1. Localiza o sce_sys/param.sfo dentro do VPK para descobrir o TITLE_ID oficial
    java.util.zip.ZipInputStream(vpkFile.inputStream().buffered()).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            if (!entry.isDirectory && entry.name.endsWith("sce_sys/param.sfo", ignoreCase = true)) {
                paramSfoBytes = zis.readBytes()
                break
            }
            entry = zis.nextEntry
        }
    }

    val sfo = paramSfoBytes ?: throw Exception("VPK inválido: sce_sys/param.sfo não encontrado")
    val titleId = extractTitleIdFromSfo(sfo) ?: throw Exception("TITLE_ID não encontrado no param.sfo")

    // 2. Extrai o conteúdo direto para ux0/app/<TITLE_ID>/
    val rootPath = org.vita3k.emulator.data.AppStorage.storageRootPath(context)
        val vitaBase = File(rootPath, "vita").let { if (it.exists()) it else File(rootPath) }
    val appInstallDir = File(vitaBase, "ux0/app/$titleId").apply {
        if (exists()) deleteRecursively()
        mkdirs()
    }

    java.util.zip.ZipInputStream(vpkFile.inputStream().buffered()).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            val cleanName = entry.name.removePrefix("./").removePrefix("/")
            if (cleanName.isNotEmpty() && !cleanName.contains("..")) {
                val targetFile = File(appInstallDir, cleanName)
                if (entry.isDirectory) {
                    targetFile.mkdirs()
                } else {
                    targetFile.parentFile?.mkdirs()
                    FileOutputStream(targetFile).use { fos ->
                        zis.copyTo(fos)
                    }
                }
            }
            entry = zis.nextEntry
        }
    }

    return titleId
}

private fun extractTitleIdFromSfo(sfo: ByteArray): String? {
    if (sfo.size < 20) return null
    val buf = java.nio.ByteBuffer.wrap(sfo).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    val keyTableStart = buf.getInt(8)
    val dataTableStart = buf.getInt(12)
    val entryCount = buf.getInt(16)

    for (i in 0 until entryCount) {
        val entryOffset = 20 + (i * 16)
        if (entryOffset + 16 > sfo.size) break
        val keyOffset = buf.getShort(entryOffset).toInt() and 0xFFFF
        val dataLen = buf.getInt(entryOffset + 8)
        val dataOffset = buf.getInt(entryOffset + 12)

        val keyStart = keyTableStart + keyOffset
        var keyEnd = keyStart
        while (keyEnd < sfo.size && sfo[keyEnd] != 0.toByte()) keyEnd++
        val key = String(sfo, keyStart, keyEnd - keyStart, Charsets.UTF_8)

        if (key == "TITLE_ID") {
            val valStart = dataTableStart + dataOffset
            val safeLen = dataLen.coerceAtMost(sfo.size - valStart)
            return String(sfo, valStart, safeLen, Charsets.UTF_8).trim('\u0000', ' ')
        }
    }
    return null
}
