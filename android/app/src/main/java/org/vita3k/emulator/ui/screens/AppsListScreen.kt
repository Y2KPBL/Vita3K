    var activeUserProfile by remember { mutableStateOf<UserProfileData?>(null) }
    var activeThemeId by remember { mutableStateOf("default") }
    var isScreenActive by remember { mutableStateOf(true) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    fun refreshProfileAndTheme() {
        val vipPrefs = context.getSharedPreferences("aphoros_vip", Context.MODE_PRIVATE)
        activeThemeId = vipPrefs.getString("selected_theme_id", "default") ?: "default"
    }

    val prefListener = remember {
        android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == "selected_theme_id") {
                activeThemeId = prefs.getString("selected_theme_id", "default") ?: "default"
            }
        }
    }

    DisposableEffect(lifecycleOwner, prefListener) {
        val vipPrefs = context.getSharedPreferences("aphoros_vip", Context.MODE_PRIVATE)
        activeThemeId = vipPrefs.getString("selected_theme_id", "default") ?: "default"
        vipPrefs.registerOnSharedPreferenceChangeListener(prefListener)

        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    isScreenActive = true
                    activeThemeId = vipPrefs.getString("selected_theme_id", "default") ?: "default"
                }
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE,
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    isScreenActive = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            vipPrefs.unregisterOnSharedPreferenceChangeListener(prefListener)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val hasAnimatedTheme = activeThemeId != "default" && activeThemeId != "none" && activeThemeId.isNotBlank()

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasAnimatedTheme && isScreenActive) {
            CetusAnimatedThemeBackground(
                themeId = activeThemeId,
                modifier = Modifier.fillMaxSize()
            )
        }

        Scaffold(
            containerColor = if (hasAnimatedTheme) Color.Transparent else MaterialTheme.colorScheme.background,
                    } else -> {
            when (viewMode) {
                ViewMode.LIST -> AppsListView(
                    apps = apps,
                    onAppSelected = {
                        isScreenActive = false
                        onAppSelected(it)
                    },
                    selectedAppIds = selectedAppIds,
                    selectionMode = selectionMode,
                    onSelectionClick = { onToggleAppSelection(it) },
                    onActionLongPress = {
                        selectedAppForActions = it
                        onPrepareAppActions(it)
                    },
                    hasAnimatedTheme = hasAnimatedTheme,
                    modifier = Modifier.padding(padding)
                )
                ViewMode.GRID -> AppsGridView(
                    apps = apps,
                    onAppSelected = {
                        isScreenActive = false
                        onAppSelected(it)
                    },
                    selectedAppIds = selectedAppIds,
                    selectionMode = selectionMode,
                    onSelectionClick = { onToggleAppSelection(it) },
                    onActionLongPress = {
                        selectedAppForActions = it
                        onPrepareAppActions(it)
                    },
                    hasAnimatedTheme = hasAnimatedTheme,
                    modifier = Modifier.padding(padding)
                )
            }
        }
@Composable
private fun AppsEmptyState(
    title: String,
    body: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .widthIn(max = 442.dp),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF1A1D24).copy(alpha = 0.52f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            body?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
            if (actionLabel != null && onAction != null) {
                FilledTonalButton(
                    onClick = onAction,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White
                    )
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .widthIn(max = 442.dp),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF1A1D24).copy(alpha = 0.52f)
    ) {
        
