package com.example.model

import android.graphics.drawable.Drawable

const val CREATOR_RESPONSE_BN = "জিএমসি মিজান ভাই আমাকে তৈরী করছে"

enum class FeuBehavior {
    IDLE,
    WALKING,
    PEEKING,
    FUNNY_FACE,
    TALKING,
    LISTENING,
    SLEEPING,
    REACTING,
    ENTERING_APP
}

enum class VoiceState {
    IDLE,
    WAKE_LISTENING,
    ACTIVE_LISTENING,
    PROCESSING,
    SPEAKING
}

enum class FeuTab(val labelBn: String) {
    HOME("হোম"),
    STAGE("মঞ্চ"),
    COMMANDS("কমান্ড"),
    SETTINGS("সেটিংস")
}

data class InstalledAppItem(
    val label: String,
    val packageName: String,
    val icon: Drawable? = null
)

data class CommandExecutionResult(
    val handled: Boolean,
    val replyBn: String,
    val actionLabel: String = "",
    val launchedPackage: String? = null,
    val launchedAppName: String? = null,
    val source: String = "OFFLINE",
    val behaviorHint: FeuBehavior = FeuBehavior.TALKING
)

data class PermissionStatus(
    val micGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val notificationsGranted: Boolean = false
)

data class TtsVoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val isMaleLikely: Boolean,
    val isOffline: Boolean
)
