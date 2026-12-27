package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object CommandActionType {
    const val REPLY = "REPLY"
    const val OPEN_APP = "OPEN_APP"
    const val FLASHLIGHT_ON = "FLASHLIGHT_ON"
    const val FLASHLIGHT_OFF = "FLASHLIGHT_OFF"
    const val VOLUME_UP = "VOLUME_UP"
    const val VOLUME_DOWN = "VOLUME_DOWN"
    const val VOLUME_MAX = "VOLUME_MAX"
    const val VOLUME_MUTE = "VOLUME_MUTE"
    const val TIME = "TIME"
    const val BATTERY = "BATTERY"
    const val WIFI_PANEL = "WIFI_PANEL"
    const val BLUETOOTH_SETTINGS = "BLUETOOTH_SETTINGS"
    const val SETTINGS = "SETTINGS"
    const val OPEN_URL = "OPEN_URL"
    const val GLOBAL_BACK = "GLOBAL_BACK"
    const val GLOBAL_HOME = "GLOBAL_HOME"
    const val SCREENSHOT = "SCREENSHOT"
    const val MEDIA_PLAY_PAUSE = "MEDIA_PLAY_PAUSE"
    const val MEDIA_NEXT = "MEDIA_NEXT"
    const val MEDIA_PREV = "MEDIA_PREV"
    const val DEVICE_HEALTH = "DEVICE_HEALTH"
    const val MORNING_BRIEF = "MORNING_BRIEF"
    const val NIGHT_MODE = "NIGHT_MODE"
    const val CLIPBOARD_READ = "CLIPBOARD_READ"
    const val QUICK_SETTINGS = "QUICK_SETTINGS"
    const val LOCK_SCREEN = "LOCK_SCREEN"
    const val WEB_SEARCH = "WEB_SEARCH"
    const val MAP_SEARCH = "MAP_SEARCH"
}

@Entity(tableName = "custom_commands")
data class CustomCommandEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val triggerPhrase: String,
    val actionType: String,
    val actionTarget: String = "",
    val replyText: String,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "command_logs")
data class CommandLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userInput: String,
    val assistantReply: String,
    val source: String, // "OFFLINE" or "AI" or "SYSTEM"
    val actionLabel: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
