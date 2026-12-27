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

enum class AiMode(
    val labelBn: String,
    val promptTag: String
) {
    COMPANION("বন্ধু", "সাধারণ বন্ধুসুলভ, হালকা দুষ্টু ও প্রাণবন্তভাবে বাংলায় উত্তর দাও।"),
    TRANSLATOR("অনুবাদক", "ব্যবহারকারী যা দেবে তা বাংলা থেকে সহজ ইংরেজি অথবা ইংরেজি থেকে খাঁটি বাংলায় অনুবাদ করে দাও। সংক্ষেপে বলো।"),
    TEACHER("শিক্ষক", "একজন ধৈর্যশীল ও স্মার্ট শিক্ষকের মতো সহজ বাংলায় ব্যাখ্যা করে উত্তর দাও।"),
    CODER("কোডার", "একজন সিনিয়র সফটওয়্যার ইঞ্জিনিয়ারের মতো সহজ বাংলায় কোডিং বা টেকনিক্যাল সমাধান দাও।"),
    WRITER("লেখক", "সুন্দর, পেশাদার ও আকর্ষণীয় বাংলায় পোস্ট, মেসেজ, ইমেইল বা ক্যাপশন লিখে দাও।"),
    COMEDY("কৌতুক", "মজার, হাস্যকর ও শালীন কৌতুক বা রসিক ভঙ্গিতে বাংলায় উত্তর দাও।"),
    SUMMARY("সংক্ষেপ", "সর্বোচ্চ ১টি ছোট ও কাজের বাংলা বাক্যে সরাসরি মূল উত্তর দাও।")
}

data class DeviceTelemetry(
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 0f,
    val freeStorageGb: Float = 0f,
    val totalStorageGb: Float = 0f,
    val availableRamMb: Long = 0L,
    val totalRamMb: Long = 0L,
    val networkLabelBn: String = "অজানা",
    val isOnline: Boolean = false
)

