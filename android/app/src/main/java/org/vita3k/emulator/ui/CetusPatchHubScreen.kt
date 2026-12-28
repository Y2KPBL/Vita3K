package org.vita3k.emulator.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

data class CetusModItem(
    val titleId: String,
    val gameName: String,
    val modTitle: String,
    val category: String,
    val sizeLabel: String,
    val targetFolder: String,
    val downloadUrl: String
)
@Composable
fun CetusPatchHubScreen(
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf("TODOS") }
    var installingId by remember { mutableStateOf<String?>(null) }
    var progressPercent by remember { mutableStateOf(0) }

    val catalog = remember {
        listOf(
            CetusModItem(
                titleId = "PCSE00120",
                gameName = "Persona 4 Golden",
                modTitle = "Tradução PT-BR Completa",
                category = "PT-BR",
                sizeLabel = "42 MB",
                targetFolder = "rePatch",
                downloadUrl = "https://github.com"
            ),
            CetusModItem(
                titleId = "PCSA00011",
                gameName = "Gravity Rush",
                modTitle = "Texturas Leves (Economia de 400 MB RAM)",
                category = "TEXTURA_LEVE",
                sizeLabel = "68 MB",
                targetFolder = "rePatch",
                downloadUrl = "https://github.com"
            ),
            CetusModItem(
                titleId = "PCSE00001",
                gameName = "Uncharted: Golden Abyss",
                modTitle = "Texturas Otimizadas Mali-G57 + PT-BR",
                category = "TEXTURA_LEVE",
                sizeLabel = "95 MB",
                targetFolder = "rePatch",
                downloadUrl = "https://github.com"
            ),
            CetusModItem(
                titleId = "PCSE00263",
                gameName = "Rayman Legends",
                modTitle = "Pack Tradução PT-BR & Áudio NGS",
                category = "PT-BR",
                sizeLabel = "18 MB",
                targetFolder = "rePatch",
                downloadUrl = "https://github.com"
            )
        )
    }

    val filteredList = remember(selectedTab, catalog) {
        if (selectedTab == "TODOS") catalog
        else catalog.filter { it.category == selectedTab }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E131B))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141C26))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = Color.White
                )
            }
            Column {
                Text(
                    text = "Hub PT-BR & Texturas Leves",
                    color = Color(0xFFFFD700),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Instalação automática em ux0/rePatch em 1 clique",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("TODOS" to "Todos", "PT-BR" to "Traduções PT-BR", "TEXTURA_LEVE" to "Texturas Leves").forEach { (key, label) ->
                FilterChip(
                    selected = selectedTab == key,
                    onClick = { selectedTab = key },
                    label = { Text(label, fontSize = 12.sp) }
                )
            }
        }

        if (installingId != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Baixando e extraindo pacote ($progressPercent%)...",
                    color = Color(0xFF4FC3F7),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progressPercent / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFFFD700)
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filteredList) { item ->
                val isInstalled = remember(item.titleId, installingId) {
                    getVitaUx0Dir(context)?.let { ux0 ->
                        File(ux0, "${item.targetFolder}/${item.titleId}").exists()
                    } ?: false
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF18202C),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (item.category == "PT-BR") Icons.Default.Language else Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = if (item.category == "PT-BR") Color(0xFF4FC3F7) else Color(0xFFFFD700),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${item.gameName} (${item.titleId})",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.modTitle,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tamanho: ${item.sizeLabel} • Destino: ux0/${item.targetFolder}",
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 11.sp
                            )
                        }

                        Button(
                            onClick = {
                                if (installingId == null) {
                                    installingId = item.titleId
                                    progressPercent = 5
                                    scope.launch {
                                        val ok = downloadAndExtractModZip(context, item) { p ->
                                            progressPercent = p
                                        }
                                        installingId = null
                                        Toast.makeText(
                                            context,
                                            if (ok) "Instalado em ux0/${item.targetFolder}/${item.titleId}!" else "Pacote ainda não disponível no servidor.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isInstalled) Color(0xFF10B981) else Color(0xFF4FC3F7)
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isInstalled) "Reinstalar" else "Instalar",
                                color = Color.Black,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
private fun getVitaUx0Dir(context: Context): File? {
    val external = context.getExternalFilesDir(null)
    val candidates = listOfNotNull(
        external?.let { File(it, "vita/ux0") },
        external?.let { File(it, "ux0") },
        File(context.filesDir, "vita/ux0"),
        File(context.filesDir, "ux0")
    )
    return candidates.firstOrNull { it.exists() } ?: external?.let { File(it, "vita/ux0").apply { mkdirs() } }
}

private suspend fun downloadAndExtractModZip(
    context: Context,
    item: CetusModItem,
    onProgress: (Int) -> Unit
): Boolean = withContext(Dispatchers.IO) {
    try {
        val ux0 = getVitaUx0Dir(context) ?: return@withContext false
        val targetDir = File(ux0, "${item.targetFolder}/${item.titleId}").apply { mkdirs() }
        val tempZip = File(context.cacheDir, "${item.titleId}_mod.zip")

        val conn = (URL(item.downloadUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = true
        }
        if (conn.responseCode !in 200..299) {
            conn.disconnect()
            return@withContext false
        }
        val total = conn.contentLength.toLong()
        conn.inputStream.use { input ->
            FileOutputStream(tempZip).use { output ->
                val buf = ByteArray(16 * 1024)
                var read: Int
                var downloaded = 0L
                while (input.read(buf).also { read = it } != -1) {
                    output.write(buf, 0, read)
                    downloaded += read
                    if (total > 0) {
                        val pct = ((downloaded * 80) / total).toInt().coerceIn(5, 80)
                        withContext(Dispatchers.Main) { onProgress(pct) }
                    }
                }
            }
        }
        conn.disconnect()

        withContext(Dispatchers.Main) { onProgress(85) }

        ZipInputStream(BufferedInputStream(tempZip.inputStream())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(targetDir, entry.name)
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        zis.copyTo(fos)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        tempZip.delete()
        withContext(Dispatchers.Main) { onProgress(100) }
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}
