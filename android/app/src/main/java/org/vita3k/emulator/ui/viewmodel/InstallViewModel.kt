package org.vita3k.emulator.ui.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.vita3k.emulator.InstallServiceController
import org.vita3k.emulator.R
import org.vita3k.emulator.data.InstallRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL


enum class InstallType {
    FIRMWARE, PKG, ARCHIVE, LICENSE
}

enum class InstallResultStatus {
    SUCCESS, PARTIAL, ERROR
}

data class DeleteSourceOption(
    val label: String,
    val paths: List<String>
)

data class InstallResult(
    val status: InstallResultStatus,
    val message: String,
    val deleteOptions: List<DeleteSourceOption> = emptyList()
)

class InstallViewModel(application: Application) : AndroidViewModel(application) {

    private fun str(@StringRes id: Int, vararg args: Any): String =
        getApplication<Application>().getString(id, *args)

    var showInstallSheet by mutableStateOf(false)
        private set
    var installing by mutableStateOf(false)
        private set
    var progress by mutableStateOf(0)
        private set
    var statusMessage by mutableStateOf("")
        private set
    var installResult by mutableStateOf<InstallResult?>(null)
        private set
    var showPkgLicenseDialog by mutableStateOf(false)
        private set
    var completedInstallToken by mutableStateOf(0L)
        private set

    private var pendingPkgPath: String? = null
    private var pendingPkgLicensePath: String? = null
    private var lastObservedCompletionId = 0L

    init {
        viewModelScope.launch {
            InstallServiceController.state.collectLatest { state ->
                if (state.operationId == 0L) {
                    return@collectLatest
                }

                installing = state.installing
                progress = state.progress
                statusMessage = state.statusMessage
                installResult = state.installResult

                if (!state.installing && state.installResult != null && state.operationId != lastObservedCompletionId) {
                    lastObservedCompletionId = state.operationId
                    completedInstallToken = state.operationId
                }
            }
        }
    }

    fun showSheet() {
        showInstallSheet = true
    }

    fun hideSheet() {
        showInstallSheet = false
    }

    fun confirmInstallResult(selectedDeleteOptions: List<DeleteSourceOption>) {
        val paths = selectedDeleteOptions
            .flatMap(DeleteSourceOption::paths)
            .filter(String::isNotBlank)
            .distinct()

        installResult = null
        InstallServiceController.clearResult()
        if (paths.isEmpty()) {
            return
        }

        viewModelScope.launch {
            paths.forEach { path ->
                runCatching { File(path).delete() }
            }
        }
    }

        fun downloadAndInstallMainFirmware() {
        downloadAndInstallPup(
            url = "https://github.com/pabloramonoliveira1-hub/Vita3K/releases/download/firmware-v1/PSVUPDAT.PUP",
            fileName = "PSVUPDAT.PUP",
            label = "Firmware Principal"
        )
    }

    fun downloadAndInstallFontPackage() {
        downloadAndInstallPup(
            url = "https://github.com/pabloramonoliveira1-hub/Vita3K/releases/download/firmware-v1/PSP2UPDAT.PUP",
            fileName = "PSP2UPDAT.PUP",
            label = "Pacote de Fontes"
        )
    }
    
private fun downloadAndInstallPup(url: String, fileName: String, label: String) {
    if (installing) return
    InstallServiceController.clearResult()
    installResult = null
    installing = true
    progress = 0
    statusMessage = "Baixando $label..."

    viewModelScope.launch {
        try {
            val destFile = File(getApplication<Application>().cacheDir, fileName)
            withContext(Dispatchers.IO) {
                val connection = URL(url).openConnection()
                connection.connectTimeout = 15000
                connection.readTimeout = 30000
                val totalBytes = connection.contentLength
                connection.getInputStream().use { input ->
                    destFile.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var downloaded = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val pct = ((downloaded * 100) / totalBytes).toInt()
                                withContext(Dispatchers.Main) {
                                    progress = pct
                                    statusMessage = "Baixando $label ($pct%)..."
                                }
                            }
                        }
                    }
                }
            }
            installFirmware(destFile.absolutePath)
        } catch (e: Exception) {
            installing = false
            installResult = InstallResult(
                status = InstallResultStatus.ERROR,
                message = "Falha ao baixar $label: ${e.message ?: "Erro de rede"}"
            )
        }
    }
}

    fun installFirmware(path: String) {
        InstallServiceController.clearResult()
        InstallServiceController.startFirmware(getApplication(), path)
    }

        fun onPkgPicked(path: String) {
        InstallServiceController.clearResult()
        pendingPkgLicensePath = null
        beginInstall(R.string.install_status_preparing)
        viewModelScope.launch {
            try {
                val localPkgPath = withContext(Dispatchers.IO) {
                    copyInputToCache(path, "manual_install_pkg.pkg")
                }
                pendingPkgPath = localPkgPath
                val autoZrif = withContext(Dispatchers.IO) {
                    InstallRepository.findPkgZrif(localPkgPath)
                }
                installing = false
                if (autoZrif.isNotEmpty()) {
                    confirmPkgInstall(autoZrif)
                } else {
                    showPkgLicenseDialog = true
                }
            } catch (e: Exception) {
                pendingPkgPath = null
                pendingPkgLicensePath = null
                installing = false
                installResult = InstallResult(
                    status = InstallResultStatus.ERROR,
                    message = str(R.string.install_error_generic, e.message ?: ""),
                    deleteOptions = emptyList()
                )
            }
        }
    }

    fun onPkgLicenseFilePicked(path: String) {
        viewModelScope.launch {
            try {
                val localLicensePath = withContext(Dispatchers.IO) {
                    copyInputToCache(path, "manual_install_license.bin")
                }
                pendingPkgLicensePath = localLicensePath
                val zrif = withContext(Dispatchers.IO) {
                    InstallRepository.convertRifToZrif(localLicensePath)
                }
                if (zrif.isEmpty()) {
                    installResult = InstallResult(
                        status = InstallResultStatus.ERROR,
                        message = str(R.string.install_error_read_license),
                        deleteOptions = emptyList()
                    )
                    cancelPkgInstall()
                    return@launch
                }
                confirmPkgInstall(zrif)
            } catch (e: Exception) {
                installResult = InstallResult(
                    status = InstallResultStatus.ERROR,
                    message = str(R.string.install_error_generic, e.message ?: ""),
                    deleteOptions = emptyList()
                )
                cancelPkgInstall()
            }
        }
    }

    private fun copyInputToCache(path: String, tempName: String): String {
        val appContext = getApplication<Application>()
        val destFile = File(appContext.cacheDir, tempName)
        if (destFile.exists()) destFile.delete()
        if (path.startsWith("content://")) {
            val uri = android.net.Uri.parse(path)
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            } ?: throw Exception("Não foi possível ler o arquivo selecionado")
        } else {
            val src = File(path.removePrefix("file://"))
            if (!src.exists()) throw Exception("Arquivo não encontrado")
            src.copyTo(destFile, overwrite = true)
        }
        return destFile.absolutePath
    }

    fun confirmPkgInstall(zrif: String) {
        showPkgLicenseDialog = false
        val path = pendingPkgPath ?: run {
            installResult = InstallResult(
                status = InstallResultStatus.ERROR,
                message = str(R.string.install_error_pkg_path_lost)
            )
            pendingPkgLicensePath = null
            return
        }
        val licensePath = pendingPkgLicensePath
        pendingPkgPath = null
        pendingPkgLicensePath = null
        InstallServiceController.clearResult()
        InstallServiceController.startPkg(getApplication(), path, zrif, licensePath)
    }

    fun cancelPkgInstall() {
        showPkgLicenseDialog = false
        pendingPkgPath = null
        pendingPkgLicensePath = null
    }

        fun installArchive(path: String) {
        if (path.endsWith(".vpk", ignoreCase = true) || path.contains(".vpk", ignoreCase = true)) {
            installVpkNativelyInKotlin(path)
            return
        }
        InstallServiceController.clearResult()
        InstallServiceController.startArchive(getApplication(), path)
    }

    private fun installVpkNativelyInKotlin(path: String) {
        if (installing) return
        InstallServiceController.clearResult()
        installResult = null
        installing = true
        progress = 5
        statusMessage = "Lendo pacote VPK..."

        viewModelScope.launch {
            try {
                val appContext = getApplication<Application>()
                val installedTitleId = withContext(Dispatchers.IO) {
                    val tempVpk = File(appContext.cacheDir, "manual_install_temp.vpk")
                    if (tempVpk.exists()) tempVpk.delete()

                    // Suporta tanto content:// URI quanto caminho normal de arquivo
                    if (path.startsWith("content://")) {
                        val uri = android.net.Uri.parse(path)
                        appContext.contentResolver.openInputStream(uri)?.use { input ->
                            tempVpk.outputStream().use { output -> input.copyTo(output) }
                        } ?: throw Exception("Não foi possível abrir o arquivo VPK")
                    } else {
                        val src = File(path.removePrefix("file://"))
                        if (!src.exists()) throw Exception("Arquivo VPK não encontrado")
                        src.copyTo(tempVpk, overwrite = true)
                    }

                    withContext(Dispatchers.Main) {
                        progress = 25
                        statusMessage = "Verificando TITLE_ID..."
                    }

                    var paramSfoBytes: ByteArray? = null
                    java.util.zip.ZipInputStream(tempVpk.inputStream().buffered()).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory && entry.name.endsWith("sce_sys/param.sfo", ignoreCase = true)) {
                                paramSfoBytes = zis.readBytes()
                                break
                            }
                            entry = zis.nextEntry
                        }
                    }

                    val sfo = paramSfoBytes ?: throw Exception("sce_sys/param.sfo não encontrado no VPK")
                    val titleId = extractVpkTitleId(sfo) ?: throw Exception("TITLE_ID inválido no VPK")

                    withContext(Dispatchers.Main) {
                        progress = 45
                        statusMessage = "Instalando $titleId..."
                    }

                    val rootPath = org.vita3k.emulator.data.AppStorage.storageRootPath(appContext)
                    val vitaBase = File(rootPath, "vita").let { if (it.exists()) it else File(rootPath) }
val appInstallDir = File(vitaBase, "ux0/app/$titleId").apply {
                        if (exists()) deleteRecursively()
                        mkdirs()
                    }

                    java.util.zip.ZipInputStream(tempVpk.inputStream().buffered()).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            val cleanName = entry.name.removePrefix("./").removePrefix("/")
                            if (cleanName.isNotEmpty() && !cleanName.contains("..")) {
                                val targetFile = File(appInstallDir, cleanName)
                                if (entry.isDirectory) {
                                    targetFile.mkdirs()
                                } else {
                                    targetFile.parentFile?.mkdirs()
                                    targetFile.outputStream().use { fos -> zis.copyTo(fos) }
                                }
                            }
                            entry = zis.nextEntry
                        }
                    }

                    tempVpk.delete()
                    titleId
                }

                installing = false
                progress = 100
                completedInstallToken = System.currentTimeMillis()
                                                installResult = InstallResult(
                    status = InstallResultStatus.SUCCESS,
                    message = "Jogo ($installedTitleId) instalado com sucesso!",
                    deleteOptions = emptyList()
                )
            } catch (e: Exception) {
                installing = false
                installResult = InstallResult(
                    status = InstallResultStatus.ERROR,
                    message = "Falha ao instalar VPK: ${e.message ?: "arquivo inválido"}",
                    deleteOptions = emptyList()
                )
            }
        }
    }

    private fun extractVpkTitleId(sfo: ByteArray): String? {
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

    fun installArchiveFolder(paths: List<String>) {
        InstallServiceController.clearResult()
        InstallServiceController.startArchiveFolder(getApplication(), paths)
    }

    fun installLicense(path: String) {
        InstallServiceController.clearResult()
        InstallServiceController.startLicenseFile(getApplication(), path)
    }

    fun installLicenseFromZrif(zrif: String) {
        InstallServiceController.clearResult()
        InstallServiceController.startLicenseZrif(getApplication(), zrif)
    }

    private fun beginInstall(@StringRes statusResId: Int) {
        installResult = null
        installing = true
        progress = 0
        statusMessage = str(statusResId)
    }

    private fun deleteOption(@StringRes labelResId: Int, path: String?): DeleteSourceOption? =
        deleteOption(labelResId, listOfNotNull(path))

    private fun deleteOption(
        @StringRes labelResId: Int,
        paths: List<String>
    ): DeleteSourceOption? {
        val normalized = paths
            .filter(String::isNotBlank)
            .distinct()
        if (normalized.isEmpty()) {
            return null
        }

        return DeleteSourceOption(
            label = str(labelResId),
            paths = normalized
        )
    }

    private fun sourceDeleteOptions(vararg options: DeleteSourceOption?): List<DeleteSourceOption> =
        options.filterNotNull()

}
