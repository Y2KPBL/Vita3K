package org.vita3k.emulator.ui

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object CetusCloudSaveManager {
    private const val API_BASE = "https://onrender.com"

    suspend fun uploadSaveByNickname(
        context: Context,
        nickname: String,
        titleId: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val cleanNick = nickname.trim().removePrefix("@")
            if (cleanNick.isEmpty() || titleId.isEmpty()) return@withContext false

            val saveDir = findSaveDir(context, titleId) ?: return@withContext false
            if (!saveDir.exists() || saveDir.listFiles().isNullOrEmpty()) return@withContext false

            val baos = ByteArrayOutputStream()
            ZipOutputStream(baos).use { zos ->
                saveDir.walkTopDown().filter { it.isFile }.forEach { file ->
                    val relPath = file.relativeTo(saveDir).path
                    zos.putNextEntry(ZipEntry(relPath))
                    file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }

            val base64Zip = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            val payload = JSONObject().apply {
                put("nickname", cleanNick)
                put("titleId", titleId)
                put("saveDataBase64", base64Zip)
            }

            val conn = (URL("$API_BASE/api/cloud-saves/upload").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 15000
                readTimeout = 20000
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val ok = conn.responseCode in 200..299
            conn.disconnect()
            ok
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    suspend fun downloadSaveByNickname(
        context: Context,
        nickname: String,
        titleId: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val cleanNick = nickname.trim().removePrefix("@")
            if (cleanNick.isEmpty() || titleId.isEmpty()) return@withContext false

            val conn = (URL("$API_BASE/api/cloud-saves/$cleanNick/$titleId").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 20000
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return@withContext false
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val base64Zip = json.optString("saveDataBase64", "")
            if (base64Zip.isEmpty()) return@withContext false

            val zipBytes = Base64.decode(base64Zip, Base64.DEFAULT)
            val saveDir = findSaveDir(context, titleId, createIfMissing = true) ?: return@withContext false

            ZipInputStream(zipBytes.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val outFile = File(saveDir, entry.name)
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun findSaveDir(context: Context, titleId: String, createIfMissing: Boolean = false): File? {
        val ext = context.getExternalFilesDir(null)
        val roots = listOfNotNull(
            ext?.let { File(it, "vita/ux0/user/00/savedata/$titleId") },
            ext?.let { File(it, "ux0/user/00/savedata/$titleId") },
            File(context.filesDir, "vita/ux0/user/00/savedata/$titleId"),
            File(context.filesDir, "ux0/user/00/savedata/$titleId")
        )
        val existing = roots.firstOrNull { it.exists() }
        if (existing != null) return existing
        return if (createIfMissing) roots.firstOrNull()?.apply { mkdirs() } else null
    }
}
