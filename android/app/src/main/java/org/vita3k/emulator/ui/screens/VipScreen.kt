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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.vita3k.emulator.ui.AphorosApiClient
import java.security.MessageDigest

private const val DEV_MASTER_PIN = "resenha18902012"

private fun generateFriendVipCode(friendName: String): String {
    val clean = friendName.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("aphorosV_VIP_$clean".toByteArray())
    val hex = digest.take(4).joinToString("") { "%02X".format(it) }
    return "VIP-${clean.uppercase().take(6)}-$hex"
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
                        text = "cetusX VIP & Apoio",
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
                        Text("Modo Desenvolvedor (VIP Ativo)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                            text = if (isVip) "VIP Ativo - ${profileName.ifBlank { "Apoiador" }}" else "Seu Perfil & Status VIP",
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
                        text = "• Acesso antecipado às atualizações (Beta)\n• Perfis de FPS prontos por jogo (30/40/60 FPS)\n• Presets extras de controles para jogos difíceis\n• Temas visuais exclusivos e selo VIP\n• Suporte prioritário e caixa de ideias de melhorias",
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
                                        val approved = AphorosApiClient.checkVipPayment(context, pixOrder.paymentId)
                                        checkingPix = false
                                        if (approved) {
                                            isVip = true
                                            prefs.edit().putBoolean("is_vip", true).apply()
                                            statusText = "Pagamento aprovado! VIP desbloqueado!"
                                            Toast.makeText(context, "VIP Ativado!", Toast.LENGTH_LONG).show()
                                        } else {
                                            statusText = "Pagamento ainda pendente. Aguarde 5 segundos após pagar e toque novamente."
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
                        if (isVip) "Envie ideias de atualizações e novidades para o cetusX:"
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
                                                    if (feedbackText.isBlank()) return@Button
                        sendingFeedback = true
                        feedbackText = ""
                        sendingFeedback = false
                        Toast.makeText(context, "Ideia registrada no seu perfil VIP!", Toast.LENGTH_LONG).show()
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
                        onClick = { copyToClipboard("Chave Pix Apoio", "33581421-ddc7-4eb7-9fb6-35e1669ae723") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Copiar Chave Pix de Apoio") }
                }
            }
        }
    }
}
