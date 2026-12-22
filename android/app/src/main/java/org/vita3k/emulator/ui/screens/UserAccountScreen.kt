package org.vita3k.emulator.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import kotlinx.coroutines.launch
import org.vita3k.emulator.ui.AphorosApiClient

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
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Conta do Usuário") },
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
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (savedNickname.isNotBlank()) "@${savedNickname.removePrefix("@")}" else "Sem Nickname Registrado",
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
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isVip) "Status: Conta VIP Ativa" else "Status: Conta Gratuita",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Text(
                        text = "ID da Conta: ${deviceId.take(10).uppercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Criar ou Alterar Nickname Único",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Seu nickname é exclusivo no aphorosV (ex: Y2KPBL). Ninguém mais poderá registrar o mesmo @.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    OutlinedTextField(
                        value = nicknameInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isLetterOrDigit() || it == '_' }.take(16)
                            nicknameInput = filtered
                            statusMessage = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Nickname Único (3 a 16 caracteres)") }
                    )

                    Button(
                        onClick = {
                            val candidate = nicknameInput.trim()
                            if (candidate.length < 3) {
                                isError = true
                                statusMessage = "O nickname precisa ter pelo menos 3 caracteres."
                                return@Button
                            }
                            isChecking = true
                            statusMessage = "Conectando ao servidor aphorosV..."
                            isError = false
                            scope.launch {
                                val res = AphorosApiClient.registerNickname(context, candidate)
                                isChecking = false
                                if (res.error == null && res.registered) {
                                    val clean = res.nickname.removePrefix("@")
                                    prefs.edit().putString("profile_name", clean).apply()
                                    savedNickname = clean
                                    isError = false
                                    statusMessage = "Nickname @$clean registrado exclusivamente para sua conta!"
                                    Toast.makeText(context, "Conta salva na nuvem com sucesso!", Toast.LENGTH_SHORT).show()
                                } else {
                                    isError = true
                                    statusMessage = res.error ?: "Este @nickname já está em uso."
                                }
                            }
                        },
                        enabled = !isChecking && nicknameInput.trim().length >= 3,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isChecking) "Verificando..." else "Registrar Nickname Único")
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

            HorizontalDivider()

            Button(
                onClick = onOpenVip,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isVip) "Gerenciar Benefícios VIP" else "Conhecer Recursos VIP")
            }
        }
    }
}
