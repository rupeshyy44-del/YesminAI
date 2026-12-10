package com.yesmin.ai.domain

enum class ActionType {
    NONE,
    OPEN_APP,
    PLAY_YOUTUBE,
    TOGGLE_FLASHLIGHT,
    SET_VOLUME,
    SET_ALARM,
    CHECK_BATTERY,
    READ_TIME_DATE,
    MAKE_CALL,
    COMPOSE_SMS,
    OPEN_SETTINGS,
    SCREEN_TAP,
    SCREEN_SCROLL,
    NAVIGATE_SYSTEM,
    READ_SCREEN,
    SAVE_MEMORY,
    ADD_TASK_NOTE
}

data class YesminAction(
    val type: ActionType = ActionType.NONE,
    val target: String = "",
    val extra: String = "",
    val requiresConfirmation: Boolean = false
)

data class YesminBrainResponse(
    val replyText: String,
    val detectedMood: String = "Happy",
    val action: YesminAction = YesminAction()
)
