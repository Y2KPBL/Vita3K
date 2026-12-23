data class VipFeedbackItem(
    val id: String,
    val nickname: String,
    val message: String,
    val timestamp: String
)

suspend fun sendVipFeedback(context: Context, nickname: String, message: String): Boolean =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val body = org.json.JSONObject().apply {
                put("deviceId", deviceId)
                put("nickname", nickname)
                put("message", message)
            }
            val res = postJson("/api/vip/feedback", body)
            res.optBoolean("success", false)
        } catch (e: Exception) {
            false
        }
    }

suspend fun getVipFeedbacks(): List<VipFeedbackItem> =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val res = getJson("/api/vip/feedbacks")
            val arr = res.optJSONArray("feedbacks") ?: org.json.JSONArray()
            val list = mutableListOf<VipFeedbackItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    VipFeedbackItem(
                        id = obj.optString("id"),
                        nickname = obj.optString("nickname", "@JogadorVIP"),
                        message = obj.optString("message"),
                        timestamp = obj.optString("timestamp")
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

suspend fun deleteVipFeedback(id: String): Boolean =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val url = java.net.URL("$BASE_URL/api/vip/feedbacks/$id")
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "DELETE"
                setRequestProperty("Content-Type", "application/json")
                if (API_SECRET.isNotEmpty()) setRequestProperty("x-api-key", API_SECRET)
                connectTimeout = 8000
                readTimeout = 8000
            }
            conn.responseCode in 200..299
        } catch (e: Exception) {
            false
        }
    }
package org.vita3k.emulator.ui.screens

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.vita3k.emulator.ui.AphorosApiClient
import java.security.MessageDigest

private const val DEV_MASTER_PIN = "resenha18502012"
private const val DEV_FEEDBACK_CHANNEL_ID = "cetusx_dev_feedbacks"

private fun generateFriendVipCode(friendName: String): String {
    val clean = friendName.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("aphorosV_VIP_$clean".toByteArray())
    val hex = digest.take(4).joinToString("") { "%02X".format(it) }
    return "VIP-${clean.uppercase().take(6)}-$hex"
}

private fun showDevFeedbackNotification(context: Context, senderNick: String, message: String) {
    try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                DEV_FEEDBACK_CHANNEL_ID,
                "Feedbacks VIP (Desenvolvedor)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificações de novas sugestões enviadas pelos usuários VIP"
            }
            manager.createNotificationChannel(channel)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notification = NotificationCompat.Builder(context, DEV_FEEDBACK_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle("Novo Feedback VIP de $senderNick")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context)
            .notify((System.currentTimeMillis() % 100000).toInt(), notification)
    } catch (_: Exception) {
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VipScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("aphorosv_vip", Context.MODE_PRIVATE) }

    var profileName by remember { mutableStateOf(prefs.getString("profile_name", "") ?: "") }
    var isVip by remember { mutableStateOf(prefs.getBoolean("is_vip", false)) }
    var paymentId by remember { mutableStateOf(prefs.getString("payment_id", "") ?: "") }
    var pixCopiaECola by remember { mutableStateOf("") }
    var inviteCodeInput by remember { mutableStateOf("") }
    var loadingPix by remember { mutableStateOf(false) }
    var checkingPix by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }

    var titleTapCount by remember { mutableIntStateOf(0) }
    var showDevPinDialog by remember { mutableStateOf(false) }
    var devPinInput by remember { mutableStateOf("") }
    var isDevMode by remember { mutableStateOf(prefs.getBoolean("is_dev_mode", false)) }
    var friendNameInput by remember { mutableStateOf("") }
    var generatedFriendCode by remember { mutableStateOf("") }

    var feedbackText by remember { mutableStateOf("") }
    var sendingFeedback by remember { mutableStateOf(false) }

    var devFeedbacks by remember { mutableStateOf<List<AphorosApiClient.VipFeedbackItem>>(emptyList()) }
    var loadingFeedbacks by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val remote = AphorosApiClient.fetchUser(context)
        if (remote.error == null) {
            if (remote.registered && remote.nickname.isNotBlank()) {
                val clean = remote.nickname.removePrefix("@")
                profileName = clean
                prefs.edit().putString("profile_name", clean).apply()
            }
            if (remote.isVip) {
                isVip = true
                prefs.edit().putBoolean("is_vip", true).apply()
            }
        }
    }

    LaunchedEffect(isDevMode) {
        if (isDevMode) {
            while (isDevMode) {
                loadingFeedbacks = true
                val list = AphorosApiClient.getVipFeedbacks()
                loadingFeedbacks = false

                val lastNotifiedId = prefs.getString("last_notified_feedback_id", "") ?: ""
                val newest = list.firstOrNull()
                if (newest != null && newest.id != lastNotifiedId) {
                    if (lastNotifiedId.isNotEmpty()) {
                        showDevFeedbackNotification(context, newest.nickname, newest.message)
                    }
                    prefs.edit().putString("last_notified_feedback_id", newest.id).apply()
                }
                devFeedbacks = list
                delay(15000)
            }
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copiado!", Toast.LENGTH_SHORT).show()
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
                    if (devPinInput == DEV_MASTER_PIN) {
                        isDevMode = true
                        isVip = true
                        prefs.edit()
                            .putBoolean("is_dev_mode", true)
                            .putBoolean("is_vip", true)
                            .apply()
                        showDevPinDialog = false
                        devPinInput = ""
                        Toast.makeText(context, "Modo Desenvolvedor e VIP ativados!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Senha incorreta", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Entrar") }
            },
            dismissButton = {
                TextButton(onClick = { showDevPinDialog = false }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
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
                            text = "Modo Desenvolvedor (VIP Ativo)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = friendNameInput,
                            onValueChange = { friendNameInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Nome do perfil do amigo") }
                        )
                        Button(
                            onClick = {
                                if (friendNameInput.isNotBlank()) {
                                    generatedFriendCode = generateFriendVipCode(friendNameInput)
                                }
                            },
                            enabled = friendNameInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Gerar Código VIP Grátis") }

                        if (generatedFriendCode.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { copyToClipboard("Código VIP do Amigo", generatedFriendCode) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Copiar: $generatedFriendCode") }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Caixa de Feedbacks VIP (${devFeedbacks.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        loadingFeedbacks = true
                                        devFeedbacks = AphorosApiClient.getVipFeedbacks()
                                        loadingFeedbacks = false
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Atualizar feedbacks")
                            }
                        }

                        if (loadingFeedbacks && devFeedbacks.isEmpty()) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else if (devFeedbacks.isEmpty()) {
                            Text(
                                text = "Nenhum feedback enviado pelos VIPs ainda.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            devFeedbacks.forEach { item ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = item.nickname,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        if (AphorosApiClient.deleteVipFeedback(item.id)) {
                                                            devFeedbacks = devFeedbacks.filterNot { it.id == item.id }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Apagar feedback",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = item.message,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (item.timestamp.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = item.timestamp.take(16).replace("T", " "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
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
                            imageVector = if (isVip) Icons.Default.CheckCircle else Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isVip) "VIP Ativo • ${profileName.ifBlank { "Apoiador" }}" else "Seu Perfil VIP",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = profileName,
                        onValueChange = {
                            profileName = it
                            prefs.edit().putString("profile_name", it).apply()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Nome do seu perfil") }
                    )

                    Button(
                        onClick = {
                            val cleanName = profileName.trim().removePrefix("@")
                            if (cleanName.isNotEmpty()) {
                                val tag = cleanName.uppercase().replace(" ", "").take(4) +
                                    "#" + (cleanName.hashCode() and 0xFFFF).toString(16).uppercase()
                                prefs.edit()
                                    .putString("profile_name", cleanName)
                                    .putString("profile_tag", tag)
                                    .apply()
                                profileName = cleanName
                                statusText = "Perfil criado: $cleanName ($tag)"
                                Toast.makeText(context, "Perfil salvo com sucesso!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = profileName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Criar / Salvar Perfil")
                    }

                    Text(
                        text = "• Acesso antecipado às atualizações (Beta)\n• Perfis de FPS prontos por jogo (30/40/60 FPS)\n• Controles extras exclusivos",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (!isVip) {
                        Button(
                            onClick = {
                                loadingPix = true
                                statusText = "Gerando Pix de R$ 5,00 no Mercado Pago..."
                                scope.launch {
                                    val order = AphorosApiClient.createVipPix(context)
                                    loadingPix = false
                                    if (order.error == null && order.qrCode.isNotBlank()) {
                                        pixCopiaECola = order.qrCode
                                        paymentId = order.paymentId
                                        prefs.edit().putString("payment_id", order.paymentId).apply()
                                        statusText = "Pix gerado! Copie o código abaixo e pague no seu banco."
                                    } else {
                                        statusText = order.error ?: "Erro ao gerar Pix. Tente novamente."
                                    }
                                }
                            },
                            enabled = !loadingPix && profileName.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (loadingPix) "Gerando Pix..." else "Ativar VIP via Pix (R$ 5,00)") }

                        if (pixCopiaECola.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { copyToClipboard("Pix VIP", pixCopiaECola) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Copiar Pix Copia e Cola") }
                            Button(
                                onClick = {
                                    if (paymentId.isBlank() || checkingPix) return@Button
                                    checkingPix = true
                                    statusText = "Verificando pagamento no Mercado Pago..."
                                    scope.launch {
                                        val approved = AphorosApiClient.checkVipPayment(context, paymentId)
                                        checkingPix = false
                                        if (approved) {
                                            isVip = true
                                            prefs.edit().putBoolean("is_vip", true).apply()
                                            statusText = "Pagamento aprovado! VIP desbloqueado!"
                                            Toast.makeText(context, "VIP Ativado!", Toast.LENGTH_LONG).show()
                                        } else {
                                            statusText = "Pagamento ainda pendente. Aguarde 5 segundos após pagar."
                                        }
                                    }
                                },
                                enabled = !checkingPix,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (checkingPix) "Verificando..." else "Já paguei - Verificar VIP") }
                        }

                        if (!isVip) {
                            HorizontalDivider()
                            OutlinedTextField(
                                value = inviteCodeInput,
                                onValueChange = { inviteCodeInput = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Tem código VIP de amigo? Cole aqui") }
                            )
                            OutlinedButton(
                                onClick = {
                                    val expected = generateFriendVipCode(profileName)
                                    if (profileName.isNotBlank() && inviteCodeInput.trim().equals(expected, ignoreCase = true)) {
                                        isVip = true
                                        prefs.edit().putBoolean("is_vip", true).apply()
                                        statusText = "VIP de amigo ativado com sucesso!"
                                    } else {
                                        statusText = "Código inválido para este nome de perfil."
                                    }
                                },
                                enabled = profileName.isNotBlank() && inviteCodeInput.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Resgatar Código VIP") }
                        }
                    }

                    if (statusText.isNotEmpty()) {
                        Text(statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Caixa de Opinião e Ideias VIP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        if (isVip) "Envie ideias de atualizações e novidades para o CetusX."
                        else "Exclusiva para VIPs: ative seu VIP acima para enviar sugestões.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = feedbackText,
                        onValueChange = { feedbackText = it },
                        enabled = isVip && !sendingFeedback,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        placeholder = { Text("Escreva sua ideia para o emulador...") }
                    )
                    Button(
                        onClick = {
                            val cleanMsg = feedbackText.trim()
                            if (cleanMsg.isBlank() || sendingFeedback) return@Button
                            sendingFeedback = true
                            scope.launch {
                                val nick = if (profileName.isNotBlank()) "@${profileName.removePrefix("@")}" else "@JogadorVIP"
                                val sent = AphorosApiClient.sendVipFeedback(context, nick, cleanMsg)
                                sendingFeedback = false
                                if (sent) {
                                    feedbackText = ""
                                    Toast.makeText(context, "Ideia enviada para o desenvolvedor!", Toast.LENGTH_LONG).show()
                                    if (isDevMode) {
                                        devFeedbacks = AphorosApiClient.getVipFeedbacks()
                                    }
                                } else {
                                    Toast.makeText(context, "Erro ao enviar. Verifique sua internet.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = isVip && feedbackText.isNotBlank() && !sendingFeedback,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (sendingFeedback) "Enviando..." else "Enviar Ideia VIP") }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Apoiar o Desenvolvedor (Opcional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("O emulador e otimizações são 100% gratuitos. Quer apoiar com qualquer valor via Pix?", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(
                        onClick = { copyToClipboard("Chave Pix Apoio", "33581421-ddc7-4eb2-9fb6-35e1665e723") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Copiar Chave Pix de Apoio") }
                }
            }
        }
    }
}


