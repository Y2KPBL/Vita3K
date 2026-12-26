package org.vita3k.emulator.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.vita3k.emulator.ui.AphorosApiClient
import org.vita3k.emulator.ui.components.VitaDbHomebrewItem
import org.vita3k.emulator.ui.components.VitaDbOfflineManager
import org.vita3k.emulator.ui.VipFeedbackItem

private const val DEV_MASTER_PIN = "resenha18902012"
private const val DEV_FEEDBACK_CHANNEL_ID = "cetusx_vip_inbox"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VipScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("aphoros_vip", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var profileName by remember { mutableStateOf(prefs.getString("profile_name", "") ?: "") }
    var isVip by remember { mutableStateOf(prefs.getBoolean("is_vip", false)) }
    var paymentId by remember { mutableStateOf(prefs.getString("payment_id", "") ?: "") }
    var pixCopiaECola by remember { mutableStateOf("") }
    var inviteCodeInput by remember { mutableStateOf("") }
    var loadingPix by remember { mutableStateOf(false) }
    var checkingPix by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }

    var isDevMode by remember { mutableStateOf(prefs.getBoolean("is_dev_mode", false)) }
    var titleTapCount by remember { mutableIntStateOf(0) }
    var showDevPinDialog by remember { mutableStateOf(false) }
    var isSupporter by remember { mutableStateOf(prefs.getBoolean("is_supporter", false) || isDevMode) }
    var vitaDbItems by remember { mutableStateOf<List<VitaDbHomebrewItem>>(emptyList()) }
    var isLoadingVitaDb by remember { mutableStateOf(false) }
    var downloadingItemId by remember { mutableStateOf("") }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isVip, isSupporter, isDevMode) {
        if (isVip || isSupporter || isDevMode) {
            isLoadingVitaDb = true
            vitaDbItems = VitaDbOfflineManager.fetchCatalog(context)
            isLoadingVitaDb = false
        }
    }

    var devPinInput by remember { mutableStateOf("") }
    var friendNameInput by remember { mutableStateOf("") }
    var generatedFriendCode by remember { mutableStateOf("") }
    var feedbackText by remember { mutableStateOf("") }
    var sendingFeedback by remember { mutableStateOf(false) }
    var devFeedbacks by remember { mutableStateOf<List<VipFeedbackItem>>(emptyList()) }
    var loadingFeedbacks by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val currentName = prefs.getString("profile_name", "") ?: ""
        if (currentName.isNotBlank()) profileName = currentName.removePrefix("@")
    }

    LaunchedEffect(isDevMode) {
        if (isDevMode) {
            while (isDevMode) {
                loadingFeedbacks = true
                val list = AphorosApiClient.getDevFeedbackInbox(DEV_FEEDBACK_CHANNEL_ID)
                devFeedbacks = list
                loadingFeedbacks = false
                delay(1000L)
            }
        }
    }

    if (showDevPinDialog) {
        AlertDialog(
            onDismissRequest = { showDevPinDialog = false },
            title = { Text("Acesso Desenvolvedor") },
            text = {
                OutlinedTextField(
                    value = devPinInput,
                    onValueChange = { devPinInput = it },
                    label = { Text("Senha Mestre") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (devPinInput.trim() == DEV_MASTER_PIN) {
                        isDevMode = true; isVip = true; isSupporter = true
                        prefs.edit().putBoolean("is_dev_mode", true).putBoolean("is_vip", true).putBoolean("is_supporter", true).apply()
                        showDevPinDialog = false; devPinInput = ""
                        Toast.makeText(context, "Modo Desenvolvedor e VIP ativados!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Senha incorreta.", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Entrar") }
            },
            dismissButton = { TextButton(onClick = { showDevPinDialog = false }) { Text("Cancelar") } }
        )
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "CetusX VIP & Apoio",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            titleTapCount++
                            if (titleTapCount >= 3 && !isDevMode) {
                                titleTapCount = 0
                                showDevPinDialog = true
                            }
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isDevMode) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Modo Desenvolvedor (VIP Ativo)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = friendNameInput,
                            onValueChange = { friendNameInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Nome do perfil do amigo") },
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                if (friendNameInput.isNotBlank()) {
                                    generatedFriendCode = generateFriendVipCode(friendNameInput)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Gerar Código VIP de Amigo")
                        }
                        if (generatedFriendCode.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    copyToClipboard(context, "Código VIP do Amigo", generatedFriendCode)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Copiar: $generatedFriendCode")
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Caixa de Feedbacks VIP (${devFeedbacks.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = {
                                scope.launch {
                                    loadingFeedbacks = true
                                    devFeedbacks = AphorosApiClient.getDevFeedbackInbox(DEV_FEEDBACK_CHANNEL_ID)
                                    loadingFeedbacks = false
                                }
                            }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Atualizar feedbacks")
                            }
                        }

                        if (loadingFeedbacks && devFeedbacks.isEmpty()) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else if (devFeedbacks.isEmpty()) {
                            Text(
                                "Nenhum feedback enviado pelos VIPs ainda.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            devFeedbacks.forEach { item ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                item.nickname,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        if (AphorosApiClient.deleteVipFeedback(item.id)) {
                                                            devFeedbacks = devFeedbacks.filterNot { it.id == item.id }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Apagar feedback")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(item.message, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (isVip) Icons.Default.CheckCircle else Icons.Default.Star,
                            contentDescription = null,
                            tint = if (isVip) Color(0xFF4CAF50) else Color(0xFFFFD700)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isVip) "Status: VIP Ativo" else "Status: Plano Gratuito",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!isVip) {
                        OutlinedTextField(
                            value = profileName,
                            onValueChange = { profileName = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Seu @nickname") },
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    loadingPix = true
                                    val res = AphorosApiClient.createVipPix(profileName.trim())
                                    loadingPix = false
                                    if (res.error == null && res.qrCode.isNotEmpty()) {
                                        paymentId = res.paymentId
                                        pixCopiaECola = res.qrCode
                                        prefs.edit().putString("payment_id", paymentId).apply()
                                        statusText = "Pix gerado! Copie o código e pague no seu banco."
                                    } else {
                                        statusText = res.error ?: "Erro ao gerar Pix. Tente novamente."
                                    }
                                }
                            },
                            enabled = !loadingPix && profileName.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (loadingPix) "Gerando Pix..." else "Assinar VIP via Pix")
                        }

                        if (pixCopiaECola.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    copyToClipboard(context, "Código Pix VIP", pixCopiaECola)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Copiar Código Pix")
                            }
                        }

                        if (paymentId.isNotEmpty()) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        checkingPix = true
                                        val approved = AphorosApiClient.checkVipPayment(paymentId)
                                        checkingPix = false
                                        if (approved) {
                                            isVip = true
                                            prefs.edit().putBoolean("is_vip", true).apply()
                                            statusText = "Pagamento confirmado! VIP ativado."
                                        } else {
                                            statusText = "Pagamento ainda pendente. Aguarde alguns segundos e verifique."
                                        }
                                    }
                                },
                                enabled = !checkingPix,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (checkingPix) "Verificando..." else "Verificar Pagamento Pix")
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        OutlinedTextField(
                            value = inviteCodeInput,
                            onValueChange = { inviteCodeInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Código VIP de Amigo") },
                            singleLine = true
                        )
                        OutlinedButton(
                            onClick = {
                                if (validateFriendVipCode(profileName, inviteCodeInput)) {
                                    isVip = true
                                    prefs.edit().putBoolean("is_vip", true).apply()
                                    Toast.makeText(context, "Convite VIP ativado!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Código inválido para este perfil.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = inviteCodeInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Resgatar Convite")
                        }
                    }

                    if (statusText.isNotEmpty()) {
                        Text(statusText, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (isVip || isDevMode) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Feedback VIP ao Desenvolvedor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = feedbackText,
                            onValueChange = { feedbackText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Sugestão ou relato de bug") }
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    sendingFeedback = true
                                    val ok = AphorosApiClient.sendVipFeedback(
                                        DEV_FEEDBACK_CHANNEL_ID,
                                        profileName.ifBlank { "VIP" },
                                        feedbackText.trim()
                                    )
                                    sendingFeedback = false
                                    if (AphorosApiClient.deleteVipFeedback(item.id).isSuccess) {
                                        feedbackText = ""
                                        Toast.makeText(context, "Feedback enviado ao desenvolvedor!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Falha ao enviar feedback.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !sendingFeedback && feedbackText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (sendingFeedback) "Enviando..." else "Enviar Feedback")
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "VitaDB Homebrews & Fan-Ports",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Instale homebrews e fan-ports com 1 toque. Após baixados, ficam salvos offline no aparelho.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    if (!(isVip || isSupporter || isDevMode)) {
                        Text(
                            "Ative o VIP ou Apoio ao Desenvolvedor para liberar o instalador VitaDB.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else if (isLoadingVitaDb) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else if (vitaDbItems.isEmpty()) {
                        Text(
                            "Nenhum item carregado. Conecte-se uma vez para sincronizar o catálogo offline.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        vitaDbItems.take(25).forEach { item ->
                            val isDownloadingThis = downloadingItemId == item.id
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text(
                                                "Por ${item.author}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            enabled = downloadingItemId.isEmpty(),
                                            onClick = {
                                                downloadingItemId = item.id
                                                downloadProgress = 0f
                                                scope.launch {
                                                    val res = VitaDbOfflineManager.downloadOrGetOfflineVpk(context, item) {
                                                        downloadProgress = it
                                                    }
                                                    downloadingItemId = ""
                                                    res.onSuccess { vpkFile ->
                                                        vitaDbItems = VitaDbOfflineManager.fetchCatalog(context)
                                                        VitaDbOfflineManager.installVpkFile(context, vpkFile)
                                                    }.onFailure { msg ->
                                                        Toast.makeText(context, msg.message, Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                        ) {
                                            Text(if (item.isCachedOffline) "Instalar (Offline)" else "Baixar & Instalar")
                                        }
                                    }
                                    if (isDownloadingThis) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { downloadProgress },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun generateFriendVipCode(name: String): String {
    val clean = name.trim().removePrefix("@").uppercase()
    val hash = (clean.hashCode() and 0xFFFF).toString(16).uppercase().padStart(4, '0')
    return "CETUS-$clean-$hash"
}

private fun validateFriendVipCode(name: String, code: String): Boolean {
    return name.isNotBlank() && generateFriendVipCode(name).equals(code.trim(), ignoreCase = true)
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copiado!", Toast.LENGTH_SHORT).show()
}
