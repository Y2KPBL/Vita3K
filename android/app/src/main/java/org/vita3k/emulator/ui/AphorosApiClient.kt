package org.vita3k.emulator.ui

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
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

data class RankingEntry(
    val deviceId: String = "",
    val nickname: String = "",
    val isVip: Boolean = false,
    val isMe: Boolean = false,
    val platinum: Int = 0,
    val gold: Int = 0,
    val silver: Int = 0,
    val bronze: Int = 0,
    val score: Int = 0
)

data class ChatMessageItem(
    val id: String = "",
    val from: String = "",
    val to: String = "",
    val senderNick: String = "",
    val text: String = "",
    val timestamp: String = ""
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

    suspend fun createVipPix(context: Context, email: String = "jogador@cetusx.app"): PixOrderResponse = withContext(Dispatchers.IO) {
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

    suspend fun checkVipPayment(context: Context, paymentId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL("$BASE_URL/api/check-vip/$paymentId?deviceId=$deviceId")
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

    suspend fun addFriend(context: Context, friendNickname: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL("$BASE_URL/api/social/add-friend")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 30000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-api-key", API_SECRET)
            }
            val payload = JSONObject().apply {
                put("deviceId", deviceId)
                put("friendNickname", friendNickname)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            val json = JSONObject(body)
            if (code in 200..299 && json.optBoolean("success", false)) {
                val nick = json.optJSONObject("friend")?.optString("nickname", friendNickname) ?: friendNickname
                Result.success("Amigo $nick adicionado!")
            } else {
                Result.failure(Exception(json.optString("error", "Erro ao adicionar amigo")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Sem conexao com o servidor"))
        }
    }

    suspend fun syncTrophies(context: Context, platinum: Int, gold: Int, silver: Int, bronze: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL("$BASE_URL/api/social/sync-trophies")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 30000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-api-key", API_SECRET)
            }
            val payload = JSONObject().apply {
                put("deviceId", deviceId)
                put("platinum", platinum)
                put("gold", gold)
                put("silver", silver)
                put("bronze", bronze)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            conn.responseCode in 200..299
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getRanking(context: Context): List<RankingEntry> = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL("$BASE_URL/api/social/ranking/$deviceId")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 30000
                readTimeout = 30000
                setRequestProperty("x-api-key", API_SECRET)
            }
            if (conn.responseCode !in 200..299) return@withContext emptyList()
            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val arr = JSONObject(body).optJSONArray("ranking") ?: JSONArray()
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                RankingEntry(
                    deviceId = o.optString("deviceId", ""),
                    nickname = o.optString("nickname", "@Jogador"),
                    isVip = o.optBoolean("isVip", false),
                    isMe = o.optBoolean("isMe", false),
                    platinum = o.optInt("platinum", 0),
                    gold = o.optInt("gold", 0),
                    silver = o.optInt("silver", 0),
                    bronze = o.optInt("bronze", 0),
                    score = o.optInt("score", 0)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getChatMessages(context: Context, friendId: String): List<ChatMessageItem> = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL("$BASE_URL/api/social/chat/$deviceId/$friendId")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 30000
                readTimeout = 30000
                setRequestProperty("x-api-key", API_SECRET)
            }
            if (conn.responseCode !in 200..299) return@withContext emptyList()
            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val arr = JSONObject(body).optJSONArray("messages") ?: JSONArray()
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ChatMessageItem(
                    id = o.optString("id", ""),
                    from = o.optString("from", ""),
                    to = o.optString("to", ""),
                    senderNick = o.optString("senderNick", ""),
                    text = o.optString("text", ""),
                    timestamp = o.optString("timestamp", "")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

            suspend fun sendChatMessage(context: Context, friendId: String, text: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL("$BASE_URL/api/social/chat/send")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 30000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-api-key", API_SECRET)
            }
            val payload = JSONObject().apply {
                put("from", deviceId)
                put("to", friendId)
                put("text", text)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            conn.responseCode in 200..299
        } catch (e: Exception) {
            false
        }
    }

        data class VipFeedbackItem(
        val id: String,
        val nickname: String,
        val message: String,
        val timestamp: String
    )

    suspend fun sendVipFeedback(context: Context, nickname: String, message: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val deviceId = getDeviceId(context)
            val url = URL("$BASE_URL/api/vip/feedback")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 30000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-api-key", API_SECRET)
            }
            val payload = JSONObject().apply {
                put("deviceId", deviceId)
                put("nickname", nickname)
                put("message", message)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            conn.responseCode in 200..299
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getVipFeedbacks(): List<VipFeedbackItem> = withContext(Dispatchers.IO) {
        try {
            val url = URL("$BASE_URL/api/vip/feedbacks")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 30000
                readTimeout = 30000
                setRequestProperty("x-api-key", API_SECRET)
            }
            if (conn.responseCode !in 200..299) return@withContext emptyList()
            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val arr = JSONObject(body).optJSONArray("feedbacks") ?: JSONArray()
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                VipFeedbackItem(
                    id = obj.optString("id", ""),
                    nickname = obj.optString("nickname", "@JogadorVIP"),
                    message = obj.optString("message", ""),
                    timestamp = obj.optString("timestamp", "")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun deleteVipFeedback(id: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = URL("$BASE_URL/api/vip/feedbacks/$id")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"
                connectTimeout = 30000
                readTimeout = 30000
                setRequestProperty("x-api-key", API_SECRET)
            }
            conn.responseCode in 200..299
        } catch (e: Exception) {
            false
        }
    }
}
