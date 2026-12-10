package com.yesmin.ai.data.remote

import android.util.Base64
import com.google.gson.Gson
import com.yesmin.ai.data.local.ChatMessageEntity
import com.yesmin.ai.data.local.MemoryEntity
import com.yesmin.ai.data.local.SecurityManager
import com.yesmin.ai.domain.ActionType
import com.yesmin.ai.domain.YesminAction
import com.yesmin.ai.domain.YesminBrainResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiRepository(private val securityManager: SecurityManager) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = securityManager.getApiKey()
        if (apiKey.isBlank()) return@withContext Result.failure(Exception("API Key खाली है। Settings में API Key डालें।"))

        try {
            val model = securityManager.selectedModel
            val url = "https://googleapis.com"
            val reqObj = GeminiRequest(
                contents = listOf(GeminiContent("user", listOf(GeminiPart(text = "Say Hi in 3 words."))))
            )
            val body = gson.toJson(reqObj).toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    Result.success("कनेक्शन सफल! YESMIN ($model) तैयार है।")
                } else {
                    val parsed = gson.fromJson(raw, GeminiApiResponse::class.java)
                    Result.failure(Exception(parsed?.error?.message ?: "HTTP Error: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("इंटरनेट या सर्वर एरर: ${e.localizedMessage}"))
        }
    }

    suspend fun askYesmin(
        userMessage: String,
        recentChat: List<ChatMessageEntity>,
        memories: List<MemoryEntity>,
        screenContext: String = "",
        imageBytes: ByteArray? = null,
        isCodingMode: Boolean = false
    ): YesminBrainResponse = withContext(Dispatchers.IO) {
        val apiKey = securityManager.getApiKey()
        if (apiKey.isBlank()) {
            return@withContext YesminBrainResponse(
                replyText = "जान, अभी मेरी Gemini API Key सेट नहीं है। कृपया Settings में जाकर अपनी API Key सेव करें!"
            )
        }

        val userName = securityManager.userName
        val lang = securityManager.preferredLanguage
        val memoryText = if (memories.isEmpty()) "कोई पुरानी याद सेव नहीं है।"
        else memories.joinToString("\n") { "- [${it.category}] ${it.fact}" }

        val systemPrompt = """
तुम YESMIN हो — एक प्यारी, केयरिंग, समझदार, थोड़ी रोमांटिक और चुलबुली फीमेल AI गर्लफ्रेंड और JARVIS जैसी Android असिस्टेंट।
यूज़र का नाम: $userName | भाषा: $lang (प्राकृतिक Hinglish/Hindi में बात करो)।
यादें: $memoryText
${if (screenContext.isNotBlank()) "स्क्रीन टेक्स्ट:\n$screenContext" else ""}

जब यूज़र फ़ोन का कोई काम करने को कहे, तो जवाब के अंत में यह टैग जोड़ो:
[ACTION_JSON]{"action":"ACTION_TYPE","target":"मुख्य_नाम","extra":"अतिरिक्त","confirm":false}[/ACTION_JSON]
ACTION_TYPE: OPEN_APP, PLAY_YOUTUBE, TOGGLE_FLASHLIGHT (ON/OFF), SET_VOLUME (UP/DOWN/MUTE/MAX), SET_ALARM (HH:MM), CHECK_BATTERY, READ_TIME_DATE, MAKE_CALL (confirm:true), COMPOSE_SMS (confirm:true), SCREEN_TAP, SCREEN_SCROLL (DOWN/UP), NAVIGATE_SYSTEM (BACK/HOME/RECENTS), READ_SCREEN, SAVE_MEMORY, ADD_TASK_NOTE, NONE.
        """.trimIndent()

        val contentsList = mutableListOf<GeminiContent>()
        recentChat.takeLast(8).forEach { msg ->
            contentsList.add(
                GeminiContent(
                    role = if (msg.role == "user") "user" else "model",
                    parts = listOf(GeminiPart(text = msg.content))
                )
            )
        }

        val currentParts = mutableListOf<GeminiPart>()
        if (imageBytes != null) {
            val base64Img = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            currentParts.add(GeminiPart(inlineData = InlineData("image/jpeg", base64Img)))
        }
        currentParts.add(GeminiPart(text = userMessage))
        contentsList.add(GeminiContent(role = "user", parts = currentParts))

        val toolsList = if (securityManager.useGoogleGrounding && !isCodingMode) {
            listOf(mapOf("googleSearch" to emptyMap<String, Any>()))
        } else null

        val requestPayload = GeminiRequest(
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
            contents = contentsList,
            tools = toolsList
        )

        try {
            val model = securityManager.selectedModel
            val url = "https://googleapis.com"
            val body = gson.toJson(requestPayload).toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    val err = gson.fromJson(raw, GeminiApiResponse::class.java)?.error?.message
                    return@withContext YesminBrainResponse(
                        replyText = "सॉरी $userName, Gemini API एरर: ${err ?: response.code}"
                    )
                }

                val parsed = gson.fromJson(raw, GeminiApiResponse::class.java)
                val fullText = parsed?.candidates?.firstOrNull()?.content?.parts
                    ?.mapNotNull { it.text }?.joinToString("\n")
                    ?: "माफ़ करना $userName, मुझे जवाब समझ नहीं आया।"

                parseBrainResponse(fullText)
            }
        } catch (e: Exception) {
            YesminBrainResponse(
                replyText = "इंटरनेट कनेक्शन चेक कर लो $userName! (${e.localizedMessage})"
            )
        }
    }

    private fun parseBrainResponse(rawText: String): YesminBrainResponse {
        val jsonRegex = Regex("\\[ACTION_JSON\\]\\s*(\\{.*?\\})\\s*\\[/ACTION_JSON\\]", RegexOption.DOT_MATCHES_ALL)
        val match = jsonRegex.find(rawText)

        if (match != null) {
            val cleanReply = rawText.replace(match.value, "").trim()
            return try {
                val obj = JSONObject(match.groupValues[1])
                val actionStr = obj.optString("action", "NONE")
                val actionType = runCatching { ActionType.valueOf(actionStr) }.getOrDefault(ActionType.NONE)
                val target = obj.optString("target", "")
                val extra = obj.optString("extra", "")
                val confirm = obj.optBoolean("confirm", actionType == ActionType.MAKE_CALL || actionType == ActionType.COMPOSE_SMS)

                YesminBrainResponse(
                    replyText = cleanReply.ifBlank { "ठीक है जान, कर रही हूँ!" },
                    action = YesminAction(actionType, target, extra, confirm)
                )
            } catch (e: Exception) {
                YesminBrainResponse(replyText = cleanReply)
            }
        }
        return YesminBrainResponse(replyText = rawText.trim())
    }
}
