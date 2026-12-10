package com.yesmin.ai.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yesmin.ai.YesminApplication
import com.yesmin.ai.data.local.ChatMessageEntity
import com.yesmin.ai.data.local.MemoryEntity
import com.yesmin.ai.data.local.TaskNoteEntity
import com.yesmin.ai.domain.ActionType
import com.yesmin.ai.domain.YesminAction
import com.yesmin.ai.service.YesminAccessibilityService
import com.yesmin.ai.service.YesminNotificationService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class YesminViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as YesminApplication
    val security = app.securityManager
    private val db = app.database
    private val gemini = app.geminiRepository
    private val executor = app.actionExecutor
    val voice = app.voiceEngine

    val messages: StateFlow<List<ChatMessageEntity>> = db.chatDao().getAllMessages()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val memories: StateFlow<List<MemoryEntity>> = db.memoryDao().getAllMemories()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val tasksAndNotes: StateFlow<List<TaskNoteEntity>> = db.taskNoteDao().getAllItems()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking

    private val _pendingAction = MutableStateFlow<YesminAction?>(null)
    val pendingAction: StateFlow<YesminAction?> = _pendingAction

    private val _statusBanner = MutableStateFlow("YESMIN ऑनलाइन है")
    val statusBanner: StateFlow<String> = _statusBanner

    init {
        YesminNotificationService.onNewNotificationAnnounce = { notif ->
            if (security.announceNotifications) {
                voice.speak("${notif.appName} से ${notif.title} का मैसेज आया है: ${notif.text}")
            }
        }
    }

    fun greetOnOpen() {
        viewModelScope.launch {
            if (messages.value.isEmpty()) {
                val greeting = "Hello ${security.userName}! ❤️ Kaise ho? Aaj main aapki kya help kar sakti hoon?"
                db.chatDao().insertMessage(ChatMessageEntity(role = "model", content = greeting))
                voice.speak(greeting)
            }
        }
    }

    fun startVoiceCommand(isCodingMode: Boolean = false) {
        voice.startListening { spokenText ->
            sendUserPrompt(spokenText, isCodingMode = isCodingMode)
        }
    }

    fun sendUserPrompt(
        prompt: String,
        imageBytes: ByteArray? = null,
        isCodingMode: Boolean = false
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank() && imageBytes == null) return

        viewModelScope.launch {
            db.chatDao().insertMessage(
                ChatMessageEntity(role = "user", content = cleanPrompt.ifBlank { "[फोटो भेजी गई]" })
            )
            _isThinking.value = true
            _statusBanner.value = "YESMIN सोच रही है..."

            val screenText = YesminAccessibilityService.instance?.readCurrentScreenText() ?: ""
            val recent = db.chatDao().getRecentMessages(8).reversed()
            val savedMem = if (security.memoryConsentEnabled) db.memoryDao().getAllMemoriesSync() else emptyList()

            val response = gemini.askYesmin(
                userMessage = cleanPrompt.ifBlank { "इस इमेज को समझाइए।" },
                recentChat = recent,
                memories = savedMem,
                screenContext = screenText,
                imageBytes = imageBytes,
                isCodingMode = isCodingMode
            )

            _isThinking.value = false
            _statusBanner.value = "YESMIN तैयार है"

            val action = response.action
            var actionNote: String? = null

            if (action.type != ActionType.NONE) {
                if (action.requiresConfirmation) {
                    _pendingAction.value = action
                    actionNote = "कन्फर्मेशन का इंतज़ार: ${action.type.name}"
                } else {
                    actionNote = performYesminAction(action)
                }
            }

            val finalReply = if (!actionNote.isNullOrBlank() && !action.requiresConfirmation) {
                "${response.replyText}\n\n⚡ $actionNote"
            } else {
                response.replyText
            }

            db.chatDao().insertMessage(
                ChatMessageEntity(
                    role = "model",
                    content = finalReply,
                    actionExecuted = actionNote
                )
            )
            voice.speak(response.replyText)
        }
    }

    fun confirmPendingAction() {
        val action = _pendingAction.value ?: return
        _pendingAction.value = null
        viewModelScope.launch {
            val result = performYesminAction(action)
            if (result.isNotBlank()) {
                db.chatDao().insertMessage(ChatMessageEntity(role = "model", content = "✅ $result"))
                voice.speak(result)
            }
        }
    }

    fun cancelPendingAction() {
        _pendingAction.value = null
        voice.speak("ठीक है जान, मैंने यह एक्शन रोक दिया है।")
    }

    fun executeDirectAction(action: YesminAction) {
        viewModelScope.launch {
            val res = performYesminAction(action)
            if (res.isNotBlank()) {
                _statusBanner.value = res
                voice.speak(res)
            }
        }
    }

    private suspend fun performYesminAction(action: YesminAction): String {
        val acc = YesminAccessibilityService.instance
        return when (action.type) {
            ActionType.SCREEN_TAP -> {
                if (acc == null) "कृपया Settings में YESMIN Accessibility Service चालू करें।"
                else if (acc.clickNodeByText(action.target)) "'${action.target}' पर क्लिक कर दिया।"
                else "स्क्रीन पर '${action.target}' बटन नहीं मिला।"
            }
            ActionType.SCREEN_SCROLL -> {
                if (acc == null) "कृपया Accessibility Service चालू करें।"
                else {
                    acc.scrollScreen(action.target)
                    if (action.target.equals("DOWN", true)) "नीचे स्क्रॉल कर दिया।" else "ऊपर स्क्रॉल कर दिया।"
                }
            }
            ActionType.NAVIGATE_SYSTEM -> {
                if (acc == null) "कृपया Accessibility Service चालू करें।"
                else {
                    acc.performSystemNavigation(action.target)
                    "${action.target} नेविगेशन कर दिया।"
                }
            }
            ActionType.READ_SCREEN -> {
                if (acc == null) "कृपया Accessibility Service चालू करें।"
                else {
                    val txt = acc.readCurrentScreenText()
                    if (txt.isBlank()) "स्क्रीन पर कोई टेक्स्ट नहीं मिला।" else "स्क्रीन पर लिखा है: ${txt.take(300)}"
                }
            }
            ActionType.PLAY_YOUTUBE -> {
                val res = executor.searchAndPlayYouTube(action.target)
                if (acc != null) {
                    delay(2200)
                    acc.clickNodeByText(action.target.split(" ").firstOrNull() ?: "")
                }
                res
            }
            ActionType.SAVE_MEMORY -> {
                if (security.memoryConsentEnabled && action.target.isNotBlank()) {
                    db.memoryDao().insertMemory(
                        MemoryEntity(category = action.extra.ifBlank { "Fact" }, fact = action.target)
                    )
                    "याद रख लिया: ${action.target}"
                } else ""
            }
            ActionType.ADD_TASK_NOTE -> {
                if (action.target.isNotBlank()) {
                    db.taskNoteDao().insertItem(
                        TaskNoteEntity(title = action.target, type = action.extra.ifBlank { "TODO" })
                    )
                    "लिस्ट में जोड़ दिया: ${action.target}"
                } else ""
            }
            else -> executor.executeAction(action)
        }
    }

    fun addManualTask(title: String, type: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            db.taskNoteDao().insertItem(TaskNoteEntity(title = title.trim(), type = type))
        }
    }

    fun toggleTask(item: TaskNoteEntity) {
        viewModelScope.launch { db.taskNoteDao().updateItem(item.copy(isCompleted = !item.isCompleted)) }
    }

    fun deleteTask(item: TaskNoteEntity) {
        viewModelScope.launch { db.taskNoteDao().deleteItem(item) }
    }

    fun deleteMemory(item: MemoryEntity) {
        viewModelScope.launch { db.memoryDao().deleteMemory(item) }
    }

    fun clearAllMemories() {
        viewModelScope.launch { db.memoryDao().clearAllMemories() }
    }

    fun clearChatHistory() {
        viewModelScope.launch { db.chatDao().clearChat() }
    }

    suspend fun testGeminiKey(): Result<String> = gemini.testConnection()
}
