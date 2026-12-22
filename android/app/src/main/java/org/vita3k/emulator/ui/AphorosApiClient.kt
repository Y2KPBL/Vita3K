package org.vita3k.emulator.ui

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class UserProfileResponse(
    val registered: Boolean = false,
    val nickname: String = "",
    val isVip: Boolean = false,
    val error: String? = null
)

data class PixOrderResponse(
    val paymentId: String = "",
    val status: String = "",
    val qrCode: String = "",
    val qrCodeBase64: String = "",
    val error: String? = null
)

object AphorosApiClient {
    private val BASE_URL = listOf("https://aphorosv-api", "onrender", "com").joinToString(".")
    private const val API_SECRET = "18902012"

    fun getDeviceId(context: Context): String {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            ?: "unknown_device"
    }

    suspend fun fetchUser(context: Context): UserProfileResponse = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL("$BASE_URL/api/user/$deviceId")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 45000
                readTimeout = 45000
                setRequestProperty("x-api-key", API_SECRET)
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            val json = JSONObject(body)
            if (code in 200..299) {
                UserProfileResponse(
                    registered = json.optBoolean("registered", false),
                    nickname = json.optString("nickname", ""),
                    isVip = json.optBoolean("isVip", false)
                )
            } else {
                UserProfileResponse(error = json.optString("error", "Erro ao consultar perfil"))
            }
        } catch (e: Exception) {
            UserProfileResponse(error = "Servidor iniciando ou sem internet. Tente novamente.")
        }
    }

    suspend fun registerNickname(context: Context, nickname: String): UserProfileResponse = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL("$BASE_URL/api/register-nickname")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 45000
                readTimeout = 45000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-api-key", API_SECRET)
            }
            val payload = JSONObject().apply {
                put("deviceId", deviceId)
                put("nickname", nickname)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            val json = JSONObject(body)
            if (code in 200..299 && json.optBoolean("success", false)) {
                val userObj = json.getJSONObject("user")
                UserProfileResponse(
                    registered = true,
                    nickname = userObj.optString("nickname", nickname),
                    isVip = userObj.optBoolean("isVip", false)
                )
            } else {
                UserProfileResponse(error = json.optString("error", "Nickname indisponivel"))
            }
        } catch (e: Exception) {
            UserProfileResponse(error = "Servidor iniciando ou sem internet. Tente novamente.")
        }
    }

    suspend fun createVipPix(context: Context, email: String = "jogador@aphorosv.app"): PixOrderResponse = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL("$BASE_URL/api/create-vip-pix")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 45000
                readTimeout = 45000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-api-key", API_SECRET)
            }
            val payload = JSONObject().apply {
                put("deviceId", deviceId)
                put("email", email)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            val json = JSONObject(body)
            if (code in 200..299) {
                PixOrderResponse(
                    paymentId = json.optString("paymentId", ""),
                    status = json.optString("status", ""),
                    qrCode = json.optString("qrCode", ""),
                    qrCodeBase64 = json.optString("qrCodeBase64", "")
                )
            } else {
                PixOrderResponse(error = json.optString("error", "Erro ao gerar Pix"))
            }
        } catch (e: Exception) {
            PixOrderResponse(error = "Falha de conexao ao gerar Pix.")
        }
    }

    suspend fun checkVipPayment(paymentId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = URL("$BASE_URL/api/check-vip/$paymentId")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 30000
                readTimeout = 30000
                setRequestProperty("x-api-key", API_SECRET)
            }
            if (conn.responseCode in 200..299) {
                val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                val json = JSONObject(body)
                json.optBoolean("approved", false)
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }
}
