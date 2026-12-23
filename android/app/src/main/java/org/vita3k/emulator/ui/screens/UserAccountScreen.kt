package org.vita3k.emulator.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.vita3k.emulator.ui.AphorosApiClient
import org.vita3k.emulator.ui.ChatMessageItem
import org.vita3k.emulator.ui.RankingEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserAccountScreen(
    onBack: () -> Unit,
    onOpenVip: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("aphorosv_vip", Context.MODE_PRIVATE) }
    val deviceId = remember { AphorosApiClient.getDeviceId(context) }

    var savedNickname by remember { mutableStateOf(prefs.getString("profile_name", "") ?: "") }
    var nicknameInput by remember { mutableStateOf(savedNickname.removePrefix("@")) }
    var isVip by remember { mutableStateOf(prefs.getBoolean("is_vip", false)) }
    var isChecking by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    // Estados de Trofeus e Social
    var platinumCount by remember { mutableIntStateOf(prefs.getInt("trophies_plat", 0)) }
    var goldCount by remember { mutableIntStateOf(prefs.getInt("trophies_gold", 0)) }
    var silverCount by remember { mutableIntStateOf(prefs.getInt("trophies_silver", 0)) }
    var bronzeCount by remember { mutableIntStateOf(prefs.getInt("trophies_bronze", 0)) }

    var friendInput by remember { mutableStateOf("") }
    var friendStatus by remember { mutableStateOf("") }
    var rankingList by remember { mutableStateOf<List<RankingEntry>>(emptyList()) }
    var selectedFriendId by remember { mutableStateOf("") }
    var chatMessages by remember { mutableStateOf<List<ChatMessageItem>>(emptyList()) }
    var chatInput by remember { mutableStateOf("") }
    var isSendingMsg by remember { mutableStateOf(false) }

    suspend fun refreshSocialData() {
        val list = AphorosApiClient.getRanking(context)
        rankingList = list
        val friendsOnly = list.filter { !it.isMe }
        if (friendsOnly.isNotEmpty() && (selectedFriendId.isEmpty() || friendsOnly.none { it.deviceId == selectedFriendId })) {
            selectedFriendId = friendsOnly.first().deviceId
        }
        if (selectedFriendId.isNotEmpty()) {
            chatMessages = AphorosApiClient.getChatMessages(context, selectedFriendId)
        }
    }

    LaunchedEffect(Unit) {
        val remote = AphorosApiClient.fetchUser(context)
        if (remote.error == null) {
            if (remote.registered && remote.nickname.isNotBlank()) {
                val clean = remote.nickname.removePrefix("@")
                savedNickname = clean
                if (nicknameInput.isBlank()) nicknameInput = clean
                prefs.edit().putString("profile_name", clean).apply()
            }
            isVip = remote.isVip
            prefs.edit().putBoolean("is_vip", remote.isVip).apply()
        }
        AphorosApiClient.syncTrophies(context, platinumCount, goldCount, silverCount, bronzeCount)
        refreshSocialData()
    }

    LaunchedEffect(selectedFriendId) {
        if (selectedFriendId.isNotEmpty()) {
            chatMessages = AphorosApiClient.getChatMessages(context, selectedFriendId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Conta & Social CetusX") },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card 1: Perfil e Nickname Unico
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
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (savedNickname.isNotBlank()) "@${savedNickname.removePrefix("@")}" else "Sem Nickname",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isVip) Icons.Default.Star else Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (isVip) Color(0xFFFFD700) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isVip) "VIP" else "Grátis",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = nicknameInput,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isLetterOrDigit() || it == '_' }.take(16)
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
                                    val res = AphorosApiClient.registerNickname(context, candidate)
                                    isChecking = false
                                    if (res.error == null && res.registered) {
                                        val clean = res.nickname.removePrefix("@")
                                        prefs.edit().putString("profile_name", clean).apply()
                                        savedNickname = clean
                                        isError = false
                                        statusMessage = "Nickname @$clean salvo!"
                                        refreshSocialData()
                                    } else {
                                        isError = true
                                        statusMessage = res.error ?: "Nickname indisponível."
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

            // Card 2: Adicionar Amigo por @nickname e Sincronizar Trofeus
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Adicionar Amigo & Meus Troféus",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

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
                                    val res = AphorosApiClient.addFriend(context, target)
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
                        Text(
                            text = friendStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🏆 P:$platinumCount  🥇 O:$goldCount  🥈 Pr:$silverCount  🥉 B:$bronzeCount", fontSize = 12.sp)
                        OutlinedButton(
                            onClick = {
                                bronzeCount += 1
                                prefs.edit().putInt("trophies_bronze", bronzeCount).apply()
                                scope.launch {
                                    AphorosApiClient.syncTrophies(context, platinumCount, goldCount, silverCount, bronzeCount)
                                    refreshSocialData()
                                    Toast.makeText(context, "Troféus sincronizados no placar!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("+1 Troféu / Sync", fontSize = 11.sp)
                        }
                    }
                }
            }

            // Card 3: PLACAR AO LADO DO CHAT (2 Colunas)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 380.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // COLUNA ESQUERDA: PLACAR (RANKING)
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
                            text = "🏆 Placar Ranking",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider()

                        if (rankingList.isEmpty()) {
                            Text(
                                text = "Adicione amigos pelo @nickname para disputar o 1º lugar!",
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
                                    val medal = when (index) {
                                        0 -> "🥇 1º"
                                        1 -> "🥈 2º"
                                        2 -> "🥉 3º"
                                        else -> "#${index + 1}"
                                    }
                                    val isSelected = !entry.isMe && entry.deviceId == selectedFriendId
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !entry.isMe) {
                                                selectedFriendId = entry.deviceId
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            index == 0 -> Color(0xFFFFD700).copy(alpha = 0.18f)
                                            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                                        }
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "$medal ${entry.nickname}${if (entry.isMe) " (Você)" else ""}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${entry.score} pts",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = "🏆${entry.platinum} 🥇${entry.gold} 🥈${entry.silver} 🥉${entry.bronze}",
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

                // COLUNA DIREITA: CHAT ENTRE AMIGOS
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    val activeFriend = rankingList.firstOrNull { it.deviceId == selectedFriendId }
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (activeFriend != null) "💬 Chat: ${activeFriend.nickname}" else "💬 Chat",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider()

                        if (activeFriend == null) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Toque em um amigo no Placar ao lado para conversar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(chatMessages) { msg ->
                                    val isMine = msg.from == deviceId
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isMine) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                            } else {
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                            }
                                        ) {
                                            Text(
                                                text = msg.text,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedTextField(
                                    value = chatInput,
                                    onValueChange = { chatInput = it.take(200) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    placeholder = { Text("Mensagem...", fontSize = 11.sp) }
                                )
                                IconButton(
                                    onClick = {
                                        val txt = chatInput.trim()
                                        if (txt.isEmpty() || isSendingMsg) return@IconButton
                                        isSendingMsg = true
                                        chatInput = ""
                                        scope.launch {
                                            AphorosApiClient.sendChatMessage(context, activeFriend.deviceId, txt)
                                            chatMessages = AphorosApiClient.getChatMessages(context, activeFriend.deviceId)
                                            isSendingMsg = false
                                        }
                                    },
                                    enabled = chatInput.trim().isNotEmpty() && !isSendingMsg
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar")
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onOpenVip,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isVip) "Gerenciar Benefícios VIP" else "Conhecer Recursos VIP")
            }
        }
    }
}
