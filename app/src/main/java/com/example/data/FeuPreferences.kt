package com.example.data

import android.content.Context
import android.content.SharedPreferences

data class FeuSettings(
    val wakeWord: String = "ফেউ",
    val secondaryWakeWords: String = "হেই ফেউ,ওই ফেউ,ফেও,hey feu,feu",
    val voicePitch: Float = 0.85f,       // Slightly deeper handsome male voice
    val voiceRate: Float = 0.96f,        // Confident smooth Bengali cadence
    val preferredVoiceName: String = "", // Empty = auto-pick best Bengali male voice
    val offlinePreferMode: Boolean = true,
    val autoSpeakReplies: Boolean = true,
    val playfulFrequency: Int = 2,       // 1 = calm, 2 = balanced, 3 = super mischievous
    val idleSleepSeconds: Int = 18,
    val overlaySizeDp: Int = 92,
    val overlayEnabled: Boolean = false,
    val alwaysListening: Boolean = false,
    val hapticEnabled: Boolean = true,
    val aiModeName: String = "COMPANION"
)

class FeuPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): FeuSettings = FeuSettings(
        wakeWord = prefs.getString(KEY_WAKE_WORD, "ফেউ") ?: "ফেউ",
        secondaryWakeWords = prefs.getString(
            KEY_SECONDARY_WAKE,
            "হেই ফেউ,ওই ফেউ,ফেও,hey feu,feu"
        ) ?: "হেই ফেউ,ওই ফেউ,ফেও,hey feu,feu",
        voicePitch = prefs.getFloat(KEY_PITCH, 0.85f).coerceIn(0.6f, 1.3f),
        voiceRate = prefs.getFloat(KEY_RATE, 0.96f).coerceIn(0.6f, 1.4f),
        preferredVoiceName = prefs.getString(KEY_VOICE_NAME, "") ?: "",
        offlinePreferMode = prefs.getBoolean(KEY_OFFLINE_PREFER, true),
        autoSpeakReplies = prefs.getBoolean(KEY_AUTO_SPEAK, true),
        playfulFrequency = prefs.getInt(KEY_PLAYFUL_FREQ, 2).coerceIn(1, 3),
        idleSleepSeconds = prefs.getInt(KEY_IDLE_SLEEP, 18).coerceIn(8, 60),
        overlaySizeDp = prefs.getInt(KEY_OVERLAY_SIZE, 92).coerceIn(68, 132),
        overlayEnabled = prefs.getBoolean(KEY_OVERLAY_ENABLED, false),
        alwaysListening = prefs.getBoolean(KEY_ALWAYS_LISTENING, false),
        hapticEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true),
        aiModeName = prefs.getString(KEY_AI_MODE, "COMPANION") ?: "COMPANION"
    )

    fun save(settings: FeuSettings) {
        prefs.edit()
            .putString(KEY_WAKE_WORD, settings.wakeWord.trim().ifEmpty { "ফেউ" })
            .putString(KEY_SECONDARY_WAKE, settings.secondaryWakeWords.trim())
            .putFloat(KEY_PITCH, settings.voicePitch)
            .putFloat(KEY_RATE, settings.voiceRate)
            .putString(KEY_VOICE_NAME, settings.preferredVoiceName)
            .putBoolean(KEY_OFFLINE_PREFER, settings.offlinePreferMode)
            .putBoolean(KEY_AUTO_SPEAK, settings.autoSpeakReplies)
            .putInt(KEY_PLAYFUL_FREQ, settings.playfulFrequency)
            .putInt(KEY_IDLE_SLEEP, settings.idleSleepSeconds)
            .putInt(KEY_OVERLAY_SIZE, settings.overlaySizeDp)
            .putBoolean(KEY_OVERLAY_ENABLED, settings.overlayEnabled)
            .putBoolean(KEY_ALWAYS_LISTENING, settings.alwaysListening)
            .putBoolean(KEY_HAPTIC_ENABLED, settings.hapticEnabled)
            .putString(KEY_AI_MODE, settings.aiModeName)
            .apply()
    }

    fun getAllWakeWords(): List<String> {
        val current = load()
        val combined = buildList {
            add(current.wakeWord)
            addAll(current.secondaryWakeWords.split(","))
            add("ফেউ")
            add("feu")
        }
        return combined.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
    }

    companion object {
        private const val PREFS_NAME = "feu_settings_prefs"
        private const val KEY_WAKE_WORD = "wake_word"
        private const val KEY_SECONDARY_WAKE = "secondary_wake"
        private const val KEY_PITCH = "voice_pitch"
        private const val KEY_RATE = "voice_rate"
        private const val KEY_VOICE_NAME = "voice_name"
        private const val KEY_OFFLINE_PREFER = "offline_prefer"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        private const val KEY_PLAYFUL_FREQ = "playful_freq"
        private const val KEY_IDLE_SLEEP = "idle_sleep"
        private const val KEY_OVERLAY_SIZE = "overlay_size"
        private const val KEY_OVERLAY_ENABLED = "overlay_enabled"
        private const val KEY_ALWAYS_LISTENING = "always_listening"
        private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
        private const val KEY_AI_MODE = "ai_mode_name"
    }
}
