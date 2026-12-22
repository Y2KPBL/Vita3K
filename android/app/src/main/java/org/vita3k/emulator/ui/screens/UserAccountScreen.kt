package org.vita3k.emulator.ui.screens

import android.content.Context
import android.provider.Settings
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
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val ACCOUNT_SERVER_URL = "https://seu-servidor-vip.com"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserAccountScreen(
    onBack: () -> Unit,
    onOpenVip: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("aphorosv_vip", Context.MODE_PRIVATE) }

    val deviceId = remember {
        val saved = prefs.getString("device_uid", null)
        if (!saved.isNullOrBlank()) {
            saved
        } else {
            val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            val generated = if (!androidId.isNullOrBlank()) androidId else UUID.randomUUID().toString()
            prefs.edit().putString("device_uid", generated).apply()
            generated
        }
    }

    var savedNickname by remember { mutableStateOf(prefs.getString("profile_name", "") ?: "") }
    var nicknameInput by remember { mutableStateOf(savedNickname) }
    val isVip = remember { prefs.getBoolean("is_vip", false) }
    var isChecking by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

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
                            text = if (savedNickname.isNotBlank()) "@$savedNickname" else "Sem Nickname Registrado",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isVip) Icons.Default.Star else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (isVip) Color(0xFFFFD700L) else MaterialTheme.colorScheme.onSurfaceVariant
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
                        text = "Seu nickname é exclusivo no aphorosV (ex: Y2KPBL). Ninguém mais poderá registrar o mesmo nome.",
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
                            statusMessage = "Verificando disponibilidade..."
                            isError = false
                            scope.launch {
                                try {
                                    val responseJson = withContext(Dispatchers.IO) {
                                        val conn = URL("$ACCOUNT_SERVER_URL/register-nickname").openConnection() as HttpURLConnection
                                        conn.requestMethod = "POST"
                                        conn.connectTimeout = 5000
                                        conn.readTimeout = 5000
                                        conn.setRequestProperty("Content-Type", "application/json")
                                        conn.doOutput = true
                                        val payload = JSONObject()
                                            .put("nickname", candidate)
                                            .put("device_id", deviceId)
                                            .toString()
                                        conn.outputStream.write(payload.toByteArray())
                                        conn.inputStream.bufferedReader().readText()
                                    }
                                    val json = JSONObject(responseJson)
                                    val available = json.optBoolean("available", false)
                                    if (available) {
                                        prefs.edit().putString("profile_name", candidate).apply()
                                        savedNickname = candidate
                                        isError = false
                                        statusMessage = "Nickname @$candidate registrado exclusivamente para você!"
                                        Toast.makeText(context, "Conta salva com sucesso!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        isError = true
                                        statusMessage = "O nickname @$candidate já está em uso por outro jogador."
                                    }
                                } catch (e: Exception) {
                                    prefs.edit().putString("profile_name", candidate).apply()
                                    savedNickname = candidate
                                    isError = false
                                    statusMessage = "Nickname @$candidate salvo localmente (aguardando sincronização online)."
                                } finally {
                                    isChecking = false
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
    }
}

