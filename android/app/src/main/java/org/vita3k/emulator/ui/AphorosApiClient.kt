package org.vita3k.emulator.ui
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class UserProfileData(
    val userId: String,
    val nickname: String,
    val displayName: String,
    val avatarUrl: String,
    val wallpaperId: String,
    val isVip: Boolean,
    val isSupporter: Boolean,
    val isDev: Boolean,
    val unlockedThemes: List<String>,
    val bronzeTrophies: Int,
    val silverTrophies: Int,
    val goldTrophies: Int,
    val platinumTrophies: Int,
    val trophyXp: Int,
    val trophyLevel: Int
)

data class ChatGroupData(
    val groupId: String,
    val name: String,
    val isPrivate: Boolean,
    val category: String,
    val password: String,
    val memberCount: Int,
    val maxMembers: Int,
    val ownerNickname: String
)
data class ChatMessageData(
    val id: String,
    val senderId: String,
    val senderNickname: String,
    val senderDisplayName: String,
    val isVip: Boolean,
    val isSupporter: Boolean,
    val isDev: Boolean,
    val trophyLevel: Int,
    val message: String,
    val timestamp: Long
)

data class VipFeedbackItem(
    val id: String,
    val userId: String,
    val nickname: String,
    val message: String,
    val timestamp: Long,
    val read: Boolean
)

object AphorosApiClient {
    private const val BASE_URL = "https://aphorosv-api.onrender.com"

    /**
     * Calcula o XP total de troféus e converte para o nível (1 a 100).
     * Bronze = 15 XP | Prata = 30 XP | Ouro = 90 XP | Platina = 300 XP
     */
    fun calculateTrophyXp(bronze: Int, silver: Int, gold: Int, platinum: Int): Int {
        return (bronze * 15) + (silver * 30) + (gold * 90) + (platinum * 300)
    }

    fun calculateTrophyLevel(xp: Int): Int {
        if (xp <= 0) return 1
        val level = 1 + (xp / 300)
        return level.coerceIn(1, 100)
    }
    private suspend fun request(
        endpoint: String,
        method: String = "GET",
        body: JSONObject? = null
    ): JSONObject = withContext(Dispatchers.IO) {
        val url = URL("$BASE_URL$endpoint")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
            }
        }

        try {
            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                    writer.flush()
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.use {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
            } ?: "{}"

            val json = try {
                JSONObject(responseText)
            } catch (_: Exception) {
                JSONObject().put("raw", responseText)
            }
            json.put("_httpCode", code)
            json
        } catch (e: Exception) {
            JSONObject()
                .put("error", e.message ?: "Erro de conexão")
                .put("_httpCode", -1)
        } finally {
            conn.disconnect()
        }
    }
    private fun parseUserProfile(json: JSONObject): UserProfileData {
        val bronze = json.optInt("bronzeTrophies", 0)
        val silver = json.optInt("silverTrophies", 0)
        val gold = json.optInt("goldTrophies", 0)
        val platinum = json.optInt("platinumTrophies", 0)
        val xp = if (json.has("trophyXp")) {
            json.optInt("trophyXp", 0)
        } else {
            calculateTrophyXp(bronze, silver, gold, platinum)
        }
        val level = if (json.has("trophyLevel")) {
            json.optInt("trophyLevel", 1).coerceIn(1, 100)
        } else {
            calculateTrophyLevel(xp)
        }

        val themesArray = json.optJSONArray("unlockedThemes") ?: JSONArray()
        val themes = mutableListOf<String>()
        for (i in 0 until themesArray.length()) {
            themes.add(themesArray.optString(i))
        }

        val isDev = json.optBoolean("isDev", false) || json.optBoolean("isDeveloperAccount", false)
        val isVip = json.optBoolean("isVip", false) || isDev
        val isSupporter = json.optBoolean("isSupporter", false) || isDev

        return UserProfileData(
            userId = json.optString("userId", ""),
            nickname = json.optString("nickname", ""),
            displayName = json.optString("displayName", json.optString("nickname", "Jogador")),
            avatarUrl = json.optString("avatarUrl", ""),
            wallpaperId = json.optString("wallpaperId", "default"),
            isVip = isVip,
            isSupporter = isSupporter,
            isDev = isDev,
            unlockedThemes = themes,
            bronzeTrophies = bronze,
            silverTrophies = silver,
            goldTrophies = gold,
            platinumTrophies = platinum,
            trophyXp = xp,
            trophyLevel = level
        )
    }
    // --- PERFIL & STATUS (VIP / APOIADOR / DEV) ---

    suspend fun getUserProfile(userId: String): UserProfileData? {
        val encoded = URLEncoder.encode(userId, "UTF-8")
        val res = request("/api/profile?userId=$encoded", "GET")
        if (res.optInt("_httpCode") !in 200..299) return null
        val userObj = res.optJSONObject("user") ?: res
        return parseUserProfile(userObj)
    }

    suspend fun updateUserProfile(
        userId: String,
        nickname: String,
        displayName: String,
        avatarUrl: String = "",
        wallpaperId: String = "default"
    ): Result<UserProfileData> {
        val payload = JSONObject()
            .put("userId", userId)
            .put("nickname", nickname)
            .put("displayName", displayName)
            .put("avatarUrl", avatarUrl)
            .put("wallpaperId", wallpaperId)

        val res = request("/api/profile/update", "POST", payload)
        return if (res.optInt("_httpCode") in 200..299) {
            val userObj = res.optJSONObject("user") ?: res
            Result.success(parseUserProfile(userObj))
        } else {
            Result.failure(Exception(res.optString("error", "Falha ao atualizar perfil")))
        }
    }

    suspend fun syncTrophies(
        userId: String,
        bronze: Int,
        silver: Int,
        gold: Int,
        platinum: Int
    ): Result<UserProfileData> {
        val xp = calculateTrophyXp(bronze, silver, gold, platinum)
        val level = calculateTrophyLevel(xp)
        val payload = JSONObject()
            .put("userId", userId)
            .put("bronzeTrophies", bronze)
            .put("silverTrophies", silver)
            .put("goldTrophies", gold)
            .put("platinumTrophies", platinum)
            .put("trophyXp", xp)
            .put("trophyLevel", level)

        val res = request("/api/trophies/sync", "POST", payload)
        return if (res.optInt("_httpCode") in 200..299) {
            val userObj = res.optJSONObject("user") ?: res
            Result.success(parseUserProfile(userObj))
        } else {
            Result.failure(Exception(res.optString("error", "Falha ao sincronizar troféus")))
        }
    }
    // --- PAGAMENTOS PIX (VIP & APOIADOR DO DESENVOLVEDOR) ---

    suspend fun createPixPayment(userId: String, planType: String = "vip"): JSONObject {
        val payload = JSONObject()
            .put("userId", userId)
            .put("planType", planType)
        return request("/api/create-pix", "POST", payload)
    }

    suspend fun checkVipStatus(userId: String, paymentId: String = ""): JSONObject {
        val encodedUser = URLEncoder.encode(userId, "UTF-8")
        val encodedPay = URLEncoder.encode(paymentId, "UTF-8")
        return request("/api/check-vip?userId=$encodedUser&paymentId=$encodedPay", "GET")
    }

    // --- RANKING & AMIGOS ---

    suspend fun getLeaderboard(): List<UserProfileData> {
        val res = request("/api/ranking", "GET")
        val arr = res.optJSONArray("ranking") ?: return emptyList()
        val list = mutableListOf<UserProfileData>()
        for (i in 0 until arr.length()) {
            list.add(parseUserProfile(arr.getJSONObject(i)))
        }
        return list
    }

    suspend fun addFriendByNickname(userId: String, targetNickname: String): Result<String> {
        val payload = JSONObject()
            .put("userId", userId)
            .put("targetNickname", targetNickname)
        val res = request("/api/friends/add", "POST", payload)
        return if (res.optInt("_httpCode") in 200..299) {
            Result.success(res.optString("message", "Amigo adicionado!"))
        } else {
            Result.failure(Exception(res.optString("error", "Usuário não encontrado")))
        }
    }

    suspend fun getFriendsList(userId: String): List<UserProfileData> {
        val encoded = URLEncoder.encode(userId, "UTF-8")
        val res = request("/api/friends?userId=$encoded", "GET")
        val arr = res.optJSONArray("friends") ?: return emptyList()
        val list = mutableListOf<UserProfileData>()
        for (i in 0 until arr.length()) {
            list.add(parseUserProfile(arr.getJSONObject(i)))
        }
        return list
    }
    // --- GRUPOS PRIVADOS (ATÉ 11 MEMBROS, SENHA ÚNICA) & PÚBLICOS (ATÉ 121 MEMBROS, CATEGORIA + MODERAÇÃO) ---

    suspend fun createGroup(
        ownerId: String,
        name: String,
        isPrivate: Boolean,
        category: String = ""
    ): Result<ChatGroupData> {
        val payload = JSONObject()
            .put("ownerId", ownerId)
            .put("name", name)
            .put("isPrivate", isPrivate)
            .put("category", category)

        val res = request("/api/groups/create", "POST", payload)
        return if (res.optInt("_httpCode") in 200..299) {
            val g = res.optJSONObject("group") ?: res
            Result.success(
                ChatGroupData(
                    groupId = g.optString("groupId", ""),
                    name = g.optString("name", name),
                    isPrivate = g.optBoolean("isPrivate", isPrivate),
                    category = g.optString("category", category),
                    password = g.optString("password", ""),
                    memberCount = g.optInt("memberCount", 1),
                    maxMembers = g.optInt("maxMembers", if (isPrivate) 11 else 121),
                    ownerNickname = g.optString("ownerNickname", "")
                )
            )
        } else {
            Result.failure(Exception(res.optString("error", "Erro ao criar grupo")))
        }
    }

    suspend fun joinGroup(
        userId: String,
        groupId: String,
        password: String = ""
    ): Result<String> {
        val payload = JSONObject()
            .put("userId", userId)
            .put("groupId", groupId)
            .put("password", password)

        val res = request("/api/groups/join", "POST", payload)
        return if (res.optInt("_httpCode") in 200..299) {
            Result.success(res.optString("message", "Entrou no grupo!"))
        } else {
            Result.failure(Exception(res.optString("error", "Não foi possível entrar no grupo")))
        }
    }

    suspend fun getPublicGroups(categoryFilter: String = ""): List<ChatGroupData> {
        val encodedCat = URLEncoder.encode(categoryFilter, "UTF-8")
        val res = request("/api/groups/public?category=$encodedCat", "GET")
        val arr = res.optJSONArray("groups") ?: return emptyList()
        val list = mutableListOf<ChatGroupData>()
        for (i in 0 until arr.length()) {
            val g = arr.getJSONObject(i)
            list.add(
                ChatGroupData(
                    groupId = g.optString("groupId", ""),
                    name = g.optString("name", ""),
                    isPrivate = false,
                    category = g.optString("category", "Geral"),
                    password = "",
                    memberCount = g.optInt("memberCount", 1),
                    maxMembers = g.optInt("maxMembers", 121),
                    ownerNickname = g.optString("ownerNickname", "")
                )
            )
        }
        return list
    }

    suspend fun getUserGroups(userId: String): List<ChatGroupData> {
        val encoded = URLEncoder.encode(userId, "UTF-8")
        val res = request("/api/groups/mine?userId=$encoded", "GET")
        val arr = res.optJSONArray("groups") ?: return emptyList()
        val list = mutableListOf<ChatGroupData>()
        for (i in 0 until arr.length()) {
            val g = arr.getJSONObject(i)
            val isPriv = g.optBoolean("isPrivate", false)
            list.add(
                ChatGroupData(
                    groupId = g.optString("groupId", ""),
                    name = g.optString("name", ""),
                    isPrivate = isPriv,
                    category = g.optString("category", ""),
                    password = g.optString("password", ""),
                    memberCount = g.optInt("memberCount", 1),
                    maxMembers = g.optInt("maxMembers", if (isPriv) 11 else 121),
                    ownerNickname = g.optString("ownerNickname", "")
                )
            )
        }
        return list
    }
    // --- MENSAGENS (CHAT DIRETO & GRUPOS) ---

    suspend fun sendChatMessage(
        senderId: String,
        targetId: String,
        isGroup: Boolean,
        message: String
    ): Result<String> {
        val payload = JSONObject()
            .put("senderId", senderId)
            .put("targetId", targetId)
            .put("isGroup", isGroup)
            .put("message", message)

        val res = request("/api/chat/send", "POST", payload)
        return if (res.optInt("_httpCode") in 200..299) {
            Result.success("Enviado")
        } else {
            Result.failure(Exception(res.optString("error", "Falha ao enviar mensagem")))
        }
    }

        suspend fun getChatMessages(
        userId: String,
        targetId: String,
        isGroup: Boolean
    ): List<ChatMessageData> {
        val uEnc = URLEncoder.encode(userId, "UTF-8")
        val tEnc = URLEncoder.encode(targetId, "UTF-8")
        val res = request("/api/chat/messages?userId=$uEnc&targetId=$tEnc&isGroup=$isGroup", "GET")
        val arr = res.optJSONArray("messages") ?: return emptyList()
        val list = mutableListOf<ChatMessageData>()
        for (i in 0 until arr.length()) {
            val m = arr.getJSONObject(i)
            val isDev = m.optBoolean("isDev", false)
            list.add(
                ChatMessageData(
                    id = m.optString("id", ""),
                    senderId = m.optString("senderId", ""),
                    senderNickname = m.optString("senderNickname", ""),
                    senderDisplayName = m.optString("senderDisplayName", ""),
                    isVip = m.optBoolean("isVip", false) || isDev,
                    isSupporter = m.optBoolean("isSupporter", false) || isDev,
                    isDev = isDev,
                    trophyLevel = m.optInt("trophyLevel", 1).coerceIn(1, 100),
                    message = m.optString("message", ""),
                    timestamp = m.optLong("timestamp", 0L)
                )
            )
        }
        return list
    }

    // --- FEEDBACK VIP & INBOX DO DESENVOLVEDOR ---

    suspend fun sendVipFeedback(userId: String, nickname: String, message: String): Result<String> {
        val payload = JSONObject()
            .put("userId", userId)
            .put("nickname", nickname)
            .put("message", message)

        val res = request("/api/vip-feedback", "POST", payload)
        return if (res.optInt("_httpCode") in 200..299) {
            Result.success("Feedback enviado ao desenvolvedor!")
        } else {
            Result.failure(Exception(res.optString("error", "Erro ao enviar feedback")))
        }
    }

    suspend fun getDevFeedbackInbox(devUserId: String = ""): List<VipFeedbackItem> {
        val dEnc = URLEncoder.encode(devUserId, "UTF-8")
        val res = request("/api/vip-feedbacks?devUserId=$dEnc", "GET")
        val arr = res.optJSONArray("feedbacks") ?: return emptyList()
        val list = mutableListOf<VipFeedbackItem>()
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            list.add(
                VipFeedbackItem(
                    id = item.optString("id", ""),
                    nickname = item.optString("nickname", ""),
                    message = item.optString("message", ""),
                    timestamp = item.optLong("timestamp", 0L),
                    read = item.optBoolean("read", false)
                )
            )
        }
        return list
    }

    // --- ALIASES LEGADOS PARA COMPATIBILIDADE COM VipScreen.kt ---

    private fun resolveUserId(context: Context): String {
        val prefs = context.getSharedPreferences("cetusx_user", Context.MODE_PRIVATE)
        return prefs.getString("userId", "") ?: ""
    }

    private fun resolveNickname(context: Context): String {
        val prefs = context.getSharedPreferences("cetusx_user", Context.MODE_PRIVATE)
        return prefs.getString("nickname", "Jogador") ?: "Jogador"
    }

        data class VipPixResult(
        val error: String? = null,
        val qrCode: String = "",
        val paymentId: String = ""
    )

    suspend fun createVipPix(userId: String, planType: String = "vip"): VipPixResult {
        val res = createPixPayment(userId, planType)
        val err = res.optString("error", "").takeIf { it.isNotEmpty() }
        return VipPixResult(
            error = err,
            qrCode = res.optString("qrCode", res.optString("qr_code", "")),
            paymentId = res.optString("paymentId", res.optString("payment_id", ""))
        )
    }

    suspend fun createVipPix(context: Context, planType: String = "vip"): VipPixResult =
        createVipPix(resolveUserId(context), planType)

    suspend fun checkVipPayment(userId: String, paymentId: String = ""): Boolean {
        val res = checkVipStatus(userId, paymentId)
        return res.optBoolean("paid", false) || res.optBoolean("isVip", false)
    }

    suspend fun checkVipPayment(context: Context, paymentId: String = ""): Boolean =
        checkVipPayment(resolveUserId(context), paymentId)

    suspend fun deleteVipFeedback(context: Context, feedbackId: String): Boolean {
        val uid = resolveUserId(context)
        val payload = JSONObject().put("userId", uid).put("feedbackId", feedbackId)
        val res = request("/api/vip-feedback/delete", "POST", payload)
        return res.optInt("_httpCode") in 200..299
    }

    suspend fun deleteVipFeedback(feedbackId: String): Boolean {
        val payload = JSONObject().put("feedbackId", feedbackId)
        val res = request("/api/vip-feedback/delete", "POST", payload)
        return res.optInt("_httpCode") in 200..299
    }

    suspend fun sendVipFeedback(context: Context, message: String): Boolean {
        val uid = resolveUserId(context)
        val nick = resolveNickname(context)
        return sendVipFeedback(uid, nick, message).isSuccess
    }

    suspend fun sendVipFeedback(context: Context, nickname: String, message: String): Boolean {
        val uid = resolveUserId(context)
        return sendVipFeedback(uid, nickname, message).isSuccess
    }

    suspend fun getVipFeedbacks(devUserId: String = ""): List<VipFeedbackItem> =
        getDevFeedbackInbox(devUserId)

    suspend fun getVipFeedbacks(context: Context): List<VipFeedbackItem> =
        getDevFeedbackInbox(resolveUserId(context))
}
