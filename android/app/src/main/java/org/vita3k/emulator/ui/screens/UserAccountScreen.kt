package org.vita3k.emulator.ui.screens

import android.content.Context
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.vita3k.emulator.ui.AphorosApiClient
import org.vita3k.emulator.ui.ChatGroupData
import org.vita3k.emulator.ui.ChatMessageData
import org.vita3k.emulator.ui.UserProfileData
import org.vita3k.emulator.ui.components.CetusNicknameWithBadges
import androidx.compose.material3.ButtonDefaults
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import org.vita3k.emulator.ui.CetusProfileManager
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserAccountScreen(
    onBack: () -> Unit,
    onOpenVip: () -> Unit = {}
) {
    val context = LocalContext.current
        val avatarRev by CetusProfileManager.avatarRevision
    val profileAvatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            CetusProfileManager.saveAvatarFromUri(context, uri)
        }
    }
    
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("aphoros_vip", Context.MODE_PRIVATE) }
    val profilePrefs = remember { context.getSharedPreferences("cetusx_profile", Context.MODE_PRIVATE) }
    val deviceId = remember {
        val saved = profilePrefs.getString("userId", "") ?: ""
        if (saved.isNotBlank()) saved else {
            val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "cetus_user"
            profilePrefs.edit().putString("userId", androidId).apply()
            androidId
        }
    }

    var savedNickname by remember { mutableStateOf(prefs.getString("profile_name", "") ?: "") }
    var nicknameInput by remember { mutableStateOf(savedNickname.removePrefix("@")) }
    var isVip by remember { mutableStateOf(prefs.getBoolean("is_vip", false)) }
    var isSupporter by remember { mutableStateOf(prefs.getBoolean("is_supporter", false)) }
        var isDev by remember { mutableStateOf(prefs.getBoolean("is_dev", false) || savedNickname.equals("Y2KPBL", ignoreCase = true)) }
    var isChecking by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    var platinumCount by remember { mutableIntStateOf(prefs.getInt("trophies_plat", 0)) }
    var goldCount by remember { mutableIntStateOf(prefs.getInt("trophies_gold", 0)) }
    var silverCount by remember { mutableIntStateOf(prefs.getInt("trophies_silver", 0)) }
    var bronzeCount by remember { mutableIntStateOf(prefs.getInt("trophies_bronze", 0)) }
    val currentXp = AphorosApiClient.calculateTrophyXp(bronzeCount, silverCount, goldCount, platinumCount)
    val currentLevel = AphorosApiClient.calculateTrophyLevel(currentXp)

    var selectedTab by remember { mutableIntStateOf(0) }
    var friendInput by remember { mutableStateOf("") }
    var friendStatus by remember { mutableStateOf("") }
    var rankingList by remember { mutableStateOf<List<UserProfileData>>(emptyList()) }
    var friendsList by remember { mutableStateOf<List<UserProfileData>>(emptyList()) }
    var myGroupsList by remember { mutableStateOf<List<ChatGroupData>>(emptyList()) }
    var publicGroupsList by remember { mutableStateOf<List<ChatGroupData>>(emptyList()) }

    var activeTargetId by remember { mutableStateOf("") }
    var activeTargetTitle by remember { mutableStateOf("Chat") }
    var activeIsGroup by remember { mutableStateOf(false) }
    var chatMessages by remember { mutableStateOf<List<ChatMessageData>>(emptyList()) }
    var chatInput by remember { mutableStateOf("") }
    var isSendingMsg by remember { mutableStateOf(false) }

    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var joinPasswordInput by remember { mutableStateOf("") }
    var joinGroupIdInput by remember { mutableStateOf("") }
    var showJoinByIdDialog by remember { mutableStateOf(false) }
    suspend fun refreshSocialData() {
        rankingList = AphorosApiClient.getLeaderboard()
        friendsList = AphorosApiClient.getFriendsList(deviceId)
        myGroupsList = AphorosApiClient.getUserGroups(deviceId)
        publicGroupsList = AphorosApiClient.getPublicGroups()

        if (activeTargetId.isBlank() && friendsList.isNotEmpty()) {
            activeTargetId = friendsList.first().userId
            activeTargetTitle = "@${friendsList.first().nickname.removePrefix("@")}"
            activeIsGroup = false
        }
        if (activeTargetId.isNotBlank()) {
            chatMessages = AphorosApiClient.getChatMessages(deviceId, activeTargetId, activeIsGroup)
        }
    }

    LaunchedEffect(Unit) {
        val remote = AphorosApiClient.getUserProfile(deviceId)
        if (remote != null) {
            if (remote.nickname.isNotBlank()) {
                val clean = remote.nickname.removePrefix("@")
                prefs.edit().putString("profile_name", clean).apply()
                savedNickname = clean
                if (nicknameInput.isBlank()) nicknameInput = clean
            }
            isVip = remote.isVip
            isSupporter = remote.isSupporter
                        isDev = remote.isDev || savedNickname.equals("Y2KPBL", ignoreCase = true)
            prefs.edit()
                .putBoolean("is_vip", remote.isVip)
                .putBoolean("is_supporter", remote.isSupporter)
                .putBoolean("is_dev", remote.isDev)
                .apply()
        }
        AphorosApiClient.syncTrophies(deviceId, bronzeCount, silverCount, goldCount, platinumCount)
        refreshSocialData()
    }

    LaunchedEffect(activeTargetId, activeIsGroup) {
        if (activeTargetId.isNotBlank()) {
            chatMessages = AphorosApiClient.getChatMessages(deviceId, activeTargetId, activeIsGroup)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Conta, Grupos & Ranking CetusX") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = { scope.launch { refreshSocialData() } }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Atualizar Social")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
    modifier = Modifier
        .size(48.dp)
        .clickable { profileAvatarPicker.launch(arrayOf("image/*")) },
    contentAlignment = Alignment.BottomEnd
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(Color(0xFF1E293B))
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
                imageVector = Icons.Default.AccountCircle,
                contentDescription = "Escolher Foto",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        }
    }

    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(Color(0xFF4FC3F7))
            .border(1.dp, Color(0xFF0E131B), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Alterar Foto",
            tint = Color.Black,
            modifier = Modifier.size(11.dp)
        )
    }
}

                            Spacer(modifier = Modifier.width(8.dp))
                            if (savedNickname.isNotBlank()) {
                                CetusNicknameWithBadges(
                                    nickname = savedNickname,
                                    isVip = isVip,
                                    isSupporter = isSupporter,
                                    isDev = isDev,
                                    trophyLevel = currentLevel,
                                    fontSize = 15.sp
                                )
                            } else {
                                Text(
                                    text = "Sem @nickname",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (currentLevel >= 100) {
                            Level100WhaleKrakenEmblem(size = 36.dp)
                        } else {
                            OutlinedButton(onClick = onOpenVip) {
                                Text(if (isVip) "VIP Ativo" else "Ser VIP / Apoiador", fontSize = 11.sp)
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Nível de Troféus: $currentLevel / 100 ($currentXp XP)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (currentLevel >= 100) Color(0xFFFFD700) else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "P:$platinumCount O:$goldCount Pr:$silverCount B:$bronzeCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (currentLevel / 100f).coerceIn(0.01f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = nicknameInput,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isLetterOrDigit() || it == '_' }.take(18)
                                nicknameInput = filtered
                                statusMessage = ""
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Seu @nickname único") }
                        )
                        Button(
                            onClick = {
                                val candidate = nicknameInput.trim()
                                if (candidate.length < 3) {
                                    isError = true
                                    statusMessage = "Mínimo 3 caracteres."
                                    return@Button
                                }
                                isChecking = true
                                statusMessage = "Salvando..."
                                isError = false
                                scope.launch {
                                    val res = AphorosApiClient.updateUserProfile(
                                        userId = deviceId,
                                        nickname = candidate,
                                        displayName = candidate
                                    )
                                    isChecking = false
                                    res.onSuccess { updated ->
                                        val clean = updated.nickname.removePrefix("@")
                                        prefs.edit().putString("profile_name", clean).apply()
                                        savedNickname = clean
                                        isError = false
                                        statusMessage = "Nickname @$clean salvo!"
                                        refreshSocialData()
                                    }.onFailure { err ->
                                        isError = true
                                        statusMessage = err.message ?: "Nickname indisponível."
                                    }
                                }
                            },
                            enabled = !isChecking && nicknameInput.trim().length >= 3
                        ) {
                            Text(if (isChecking) "..." else "Salvar")
                        }
                    }

                    if (statusMessage.isNotEmpty()) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
                        // Card de Saves na Nuvem por @nickname
            var cloudTitleId by remember { mutableStateOf("") }
            var cloudSyncBusy by remember { mutableStateOf(false) }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Saves na Nuvem (@${savedNickname.ifEmpty { "nickname" }})",
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    OutlinedTextField(
                        value = cloudTitleId,
                        onValueChange = { cloudTitleId = it.uppercase().trim() },
                        label = { Text("Title ID do Jogo (ex: PCSE00120)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (!cloudSyncBusy && savedNickname.isNotEmpty() && cloudTitleId.isNotEmpty()) {
                                    cloudSyncBusy = true
                                    scope.launch {
                                        val ok = org.vita3k.emulator.ui.CetusCloudSaveManager.uploadSaveByNickname(
                                            context, savedNickname, cloudTitleId
                                        )
                                        cloudSyncBusy = false
                                        Toast.makeText(
                                            context,
                                            if (ok) "Save enviado para a nuvem!" else "Falha ao enviar save.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            enabled = !cloudSyncBusy && savedNickname.isNotEmpty() && cloudTitleId.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4FC3F7))
                        ) {
                            Text("Enviar Save", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                if (!cloudSyncBusy && savedNickname.isNotEmpty() && cloudTitleId.isNotEmpty()) {
                                    cloudSyncBusy = true
                                    scope.launch {
                                        val ok = org.vita3k.emulator.ui.CetusCloudSaveManager.downloadSaveByNickname(
                                            context, savedNickname, cloudTitleId
                                        )
                                        cloudSyncBusy = false
                                        Toast.makeText(
                                            context,
                                            if (ok) "Save restaurado com sucesso!" else "Save não encontrado na nuvem.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            enabled = !cloudSyncBusy && savedNickname.isNotEmpty() && cloudTitleId.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                        ) {
                            Text("Baixar Save", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                label = { Text("Amigos (${friendsList.size})") }
                            )
                            FilterChip(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                label = { Text("Meus Grupos (${myGroupsList.size})") }
                            )
                            FilterChip(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                label = { Text("Públicos (${publicGroupsList.size})") }
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { showJoinByIdDialog = true }) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Senha", fontSize = 11.sp)
                            }
                            Button(onClick = { showCreateGroupDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Criar Grupo", fontSize = 11.sp)
                            }
                        }
                    }
                    when (selectedTab) {
                        0 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = friendInput,
                                    onValueChange = { friendInput = it.take(18) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    label = { Text("Buscar amigo (@nickname)") }
                                )
                                Button(
                                    onClick = {
                                        val target = friendInput.trim()
                                        if (target.isEmpty()) return@Button
                                        scope.launch {
                                            val res = AphorosApiClient.addFriendByNickname(deviceId, target)
                                            res.onSuccess { msg ->
                                                friendStatus = msg
                                                friendInput = ""
                                                refreshSocialData()
                                            }.onFailure { err ->
                                                friendStatus = err.message ?: "Não encontrado"
                                            }
                                        }
                                    },
                                    enabled = friendInput.trim().length >= 3
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = "Adicionar")
                                }
                            }
                            if (friendStatus.isNotEmpty()) {
                                Text(friendStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        1 -> {
                            if (myGroupsList.isEmpty()) {
                                Text(
                                    "Você ainda não participa de nenhum grupo. Crie um grupo privado (até 11 membros) ou público (até 121 membros).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                myGroupsList.forEach { grp ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                activeTargetId = grp.groupId
                                                activeTargetTitle = grp.name
                                                activeIsGroup = true
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (activeIsGroup && activeTargetId == grp.groupId)
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "${if (grp.isPrivate) "🔒" else "🌐"} ${grp.name}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = if (grp.isPrivate)
                                                        "Privado • ID: ${grp.groupId} • Senha: ${grp.password}"
                                                    else
                                                        "Público • Categoria: ${grp.category}",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "${grp.memberCount}/${grp.maxMembers}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            if (publicGroupsList.isEmpty()) {
                                Text(
                                    "Nenhum grupo público disponível no momento.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                publicGroupsList.forEach { grp ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                scope.launch {
                                                    AphorosApiClient.joinGroup(deviceId, grp.groupId)
                                                    activeTargetId = grp.groupId
                                                    activeTargetTitle = grp.name
                                                    activeIsGroup = true
                                                    refreshSocialData()
                                                }
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text("🌐 ${grp.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text(
                                                    "Categoria: ${grp.category} • Moderação ativa",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                "${grp.memberCount}/${grp.maxMembers}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 360.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "🏆 Placar Ranking (1–100)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider()

                        if (rankingList.isEmpty()) {
                            Text(
                                text = "Adicione amigos pelo @nickname para disputar o ranking!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(rankingList.size) { index ->
                                    val entry = rankingList[index]
                                    val isMe = entry.userId == deviceId
                                    val medal = when (index) {
                                        0 -> "🥇"
                                        1 -> "🥈"
                                        2 -> "🥉"
                                        else -> "#${index + 1}"
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !isMe) {
                                                activeTargetId = entry.userId
                                                activeTargetTitle = "@${entry.nickname.removePrefix("@")}"
                                                activeIsGroup = false
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            index == 0 -> Color(0xFFFFD700).copy(alpha = 0.16f)
                                            !activeIsGroup && activeTargetId == entry.userId -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                                        }
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text("$medal ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    CetusNicknameWithBadges(
                                                        nickname = entry.nickname,
                                                        isVip = entry.isVip,
                                                        isSupporter = entry.isSupporter,
                                                        isDev = entry.isDev,
                                                        trophyLevel = entry.trophyLevel,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                if (entry.trophyLevel >= 100) {
                                                    Level100WhaleKrakenEmblem(size = 20.dp)
                                                }
                                            }
                                            Text(
                                                text = "${entry.trophyXp} XP • P:${entry.platinumTrophies} O:${entry.goldTrophies} Pr:${entry.silverTrophies} B:${entry.bronzeTrophies}",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (activeTargetId.isNotBlank()) "💬 $activeTargetTitle" else "💬 Selecione um chat",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider()

                        if (activeTargetId.isBlank()) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Toque em um amigo ou grupo para conversar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(chatMessages) { msg ->
                                    val isMine = msg.senderId == deviceId
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isMine)
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                                    ) {
                                        Column(modifier = Modifier.padding(7.dp)) {
                                            CetusNicknameWithBadges(
                                                nickname = msg.senderNickname,
                                                isVip = msg.isVip,
                                                isSupporter = msg.isSupporter,
                                                isDev = msg.isDev,
                                                trophyLevel = msg.trophyLevel,
                                                fontSize = 10.sp
                                            )
                                            Text(text = msg.message, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = chatInput,
                                    onValueChange = { chatInput = it.take(300) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    placeholder = { Text("Mensagem...", fontSize = 12.sp) }
                                )
                                IconButton(
                                    enabled = !isSendingMsg && chatInput.trim().isNotEmpty(),
                                    onClick = {
                                        val textToSend = chatInput.trim()
                                        isSendingMsg = true
                                        scope.launch {
                                            val res = AphorosApiClient.sendChatMessage(
                                                senderId = deviceId,
                                                targetId = activeTargetId,
                                                isGroup = activeIsGroup,
                                                message = textToSend
                                            )
                                            isSendingMsg = false
                                            res.onSuccess {
                                                chatInput = ""
                                                chatMessages = AphorosApiClient.getChatMessages(deviceId, activeTargetId, activeIsGroup)
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.message ?: "Erro ao enviar", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar")
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showCreateGroupDialog) {
            var groupName by remember { mutableStateOf("") }
            var isPrivate by remember { mutableStateOf(true) }
            var category by remember { mutableStateOf("Jogos & Dicas") }
            val categories = listOf("Jogos & Dicas", "Configurações & FPS", "Troféus & Platinas", "Bate-papo Geral")

            AlertDialog(
                onDismissRequest = { showCreateGroupDialog = false },
                title = { Text("Criar Novo Grupo") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = groupName,
                            onValueChange = { groupName = it.take(28) },
                            singleLine = true,
                            label = { Text("Nome do Grupo") }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (isPrivate) "Grupo Privado (até 11 membros)" else "Grupo Público (até 121 membros)", fontSize = 12.sp)
                            Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                        }
                        if (isPrivate) {
                            Text(
                                "Senha única gerada automaticamente. Sem censura entre membros.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text("Categoria obrigatória (filtro ativo; 5 infrações = mute 2h):", fontSize = 11.sp)
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = groupName.trim().length >= 3,
                        onClick = {
                            scope.launch {
                                val res = AphorosApiClient.createGroup(
                                    ownerId = deviceId,
                                    name = groupName.trim(),
                                    isPrivate = isPrivate,
                                    category = if (isPrivate) "" else category
                                )
                                res.onSuccess { created ->
                                    showCreateGroupDialog = false
                                    activeTargetId = created.groupId
                                    activeTargetTitle = created.name
                                    activeIsGroup = true
                                    selectedTab = 1
                                    refreshSocialData()
                                    if (created.isPrivate && created.password.isNotBlank()) {
                                        Toast.makeText(context, "Grupo criado! Senha: ${created.password}", Toast.LENGTH_LONG).show()
                                    }
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Erro ao criar grupo", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    ) { Text("Criar") }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateGroupDialog = false }) { Text("Cancelar") }
                }
            )
        }

        if (showJoinByIdDialog) {
            AlertDialog(
                onDismissRequest = { showJoinByIdDialog = false },
                title = { Text("Entrar em Grupo Privado") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = joinGroupIdInput,
                            onValueChange = { joinGroupIdInput = it.trim() },
                            singleLine = true,
                            label = { Text("ID do Grupo") }
                        )
                        OutlinedTextField(
                            value = joinPasswordInput,
                            onValueChange = { joinPasswordInput = it.trim() },
                            singleLine = true,
                            label = { Text("Senha Única do Grupo") }
                        )
                    }
                },
                confirmButton = {
                    Button(
                        enabled = joinGroupIdInput.isNotBlank() && joinPasswordInput.isNotBlank(),
                        onClick = {
                            scope.launch {
                                val res = AphorosApiClient.joinGroup(deviceId, joinGroupIdInput, joinPasswordInput)
                                res.onSuccess {
                                    showJoinByIdDialog = false
                                    activeTargetId = joinGroupIdInput
                                    activeTargetTitle = "Grupo #$joinGroupIdInput"
                                    activeIsGroup = true
                                    selectedTab = 1
                                    refreshSocialData()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Senha ou ID inválido", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    ) { Text("Entrar") }
                },
                dismissButton = {
                    TextButton(onClick = { showJoinByIdDialog = false }) { Text("Cancelar") }
                }
            )
        }
    }
}
@Composable
fun Level100WhaleKrakenEmblem(size: Dp = 32.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val outerR = w * 0.49f
        val innerR = w * 0.22f

        val star = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = Math.toRadians((i * 36.0) - 90.0)
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()

        drawPath(
            path = star,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBEB), Color(0xFFFFD700), Color(0xFFB45309))
            )
        )
        drawPath(path = star, color = Color(0xFF78350F), style = Stroke(width = 1.5f))

        drawCircle(
            color = Color(0xFFDC2626).copy(alpha = 0.45f),
            radius = w * 0.16f,
            center = Offset(cx, cy)
        )

        drawOval(
            color = Color(0xFF0F172A),
            topLeft = Offset(cx - w * 0.23f, cy - h * 0.08f),
            size = Size(w * 0.25f, h * 0.14f)
        )

        drawLine(
            color = Color(0xFF991B1B),
            start = Offset(cx + w * 0.03f, cy - h * 0.07f),
            end = Offset(cx + w * 0.23f, cy + h * 0.09f),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFFEF4444),
            radius = w * 0.03f,
            center = Offset(cx + w * 0.02f, cy + h * 0.04f)
        )
    }
}
