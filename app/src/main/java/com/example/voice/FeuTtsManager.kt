package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.FeuPreferences
import com.example.model.TtsVoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "FeuTtsManager"

class FeuTtsManager(private val context: Context) {
    private val prefs = FeuPreferences(context)
    private var tts: TextToSpeech? = null
    private var initialized = false

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _bengaliVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val bengaliVoices: StateFlow<List<TtsVoiceOption>> = _bengaliVoices.asStateFlow()

    private val _selectedVoiceLabel = MutableStateFlow("স্বয়ংক্রিয় বাংলা পুরুষ কণ্ঠ")
    val selectedVoiceLabel: StateFlow<String> = _selectedVoiceLabel.asStateFlow()

    init {
        initEngine()
    }

    private fun initEngine() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    initialized = true
                    tts?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                        }
                    })
                    refreshAvailableVoicesAndApply()
                    _isReady.value = true
                } else {
                    Log.e(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to initialize TTS", e)
        }
    }

    private fun isMaleVoiceHeuristic(voice: Voice): Boolean {
        val name = voice.name.lowercase(Locale.ROOT)
        val features = voice.features?.joinToString(" ")?.lowercase(Locale.ROOT).orEmpty()
        if (name.contains("female") || features.contains("female") ||
            name.contains("woman") || name.contains("girl") ||
            name.contains("bn-bd-x-ban-local") || // Google TTS common female identifier
            name.contains("-a-") || name.contains("-c-") ||
            name.contains("f0") || name.contains("f1")
        ) {
            return false
        }
        return name.contains("male") || features.contains("male") ||
            name.contains("-b-") || name.contains("-d-") ||
            name.contains("m0") || name.contains("m1") ||
            name.contains("bng") || name.contains("network")
    }

    fun refreshAvailableVoicesAndApply() {
        val engine = tts ?: return
        val settings = prefs.load()
        val allVoices = try {
            engine.voices.orEmpty()
        } catch (e: Exception) {
            emptySet()
        }

        val bnVoices = allVoices.filter { v ->
            val lang = v.locale.language.lowercase(Locale.ROOT)
            lang == "bn"
        }.sortedWith(
            compareByDescending<Voice> { isMaleVoiceHeuristic(it) }
                .thenByDescending { it.locale.country.equals("BD", ignoreCase = true) }
                .thenBy { it.isNetworkConnectionRequired }
                .thenBy { it.name }
        )

        _bengaliVoices.value = bnVoices.mapIndexed { idx, voice ->
            val male = isMaleVoiceHeuristic(voice)
            val region = if (voice.locale.country.equals("BD", ignoreCase = true)) "বাংলাদেশ" else "বাংলা"
            val tag = if (male) "পুরুষ" else "কণ্ঠ ${idx + 1}"
            val mode = if (voice.isNetworkConnectionRequired) "অনলাইন" else "অফলাইন"
            TtsVoiceOption(
                name = voice.name,
                displayLabel = "$region • $tag ($mode)",
                localeTag = voice.locale.toLanguageTag(),
                isMaleLikely = male,
                isOffline = !voice.isNetworkConnectionRequired
            )
        }

        val targetLocale = Locale("bn", "BD")
        val langResult = engine.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA ||
            langResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            engine.setLanguage(Locale("bn", "IN"))
        }

        val preferred = bnVoices.firstOrNull { it.name == settings.preferredVoiceName }
            ?: bnVoices.firstOrNull { isMaleVoiceHeuristic(it) && !it.isNetworkConnectionRequired }
            ?: bnVoices.firstOrNull { isMaleVoiceHeuristic(it) }
            ?: bnVoices.firstOrNull()

        if (preferred != null) {
            try {
                engine.voice = preferred
                val male = isMaleVoiceHeuristic(preferred)
                _selectedVoiceLabel.value = if (male) {
                    "বাংলা পুরুষ কণ্ঠ (গভীর)"
                } else {
                    "বাংলা কণ্ঠ (পুরুষ টিউন)"
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not assign preferred Bengali voice", e)
            }
        } else {
            _selectedVoiceLabel.value = "বাংলা পুরুষ টিউন (${(settings.voicePitch * 100).toInt()}%)"
        }

        // Apply handsome deeper male pitch & confident rate
        engine.setPitch(settings.voicePitch.coerceIn(0.6f, 1.3f))
        engine.setSpeechRate(settings.voiceRate.coerceIn(0.6f, 1.4f))
    }

    fun applySettingsAndSpeakTest(sampleText: String = "হ্যালো বস! আমি ফেউ। জিএমসি মিজান ভাই আমাকে তৈরী করছে। বলুন, কী করতে হবে?") {
        refreshAvailableVoicesAndApply()
        speak(sampleText, forceSpeak = true)
    }

    fun speak(text: String, forceSpeak: Boolean = false) {
        val cleaned = text
            .replace(Regex("[*_`#]+"), "")
            .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), "")
            .trim()
        if (cleaned.isEmpty()) return

        val settings = prefs.load()
        if (!forceSpeak && !settings.autoSpeakReplies) return

        val engine = tts
        if (!initialized || engine == null) {
            Log.w(TAG, "TTS not ready yet, skipping speech: $cleaned")
            return
        }

        engine.setPitch(settings.voicePitch.coerceIn(0.6f, 1.3f))
        engine.setSpeechRate(settings.voiceRate.coerceIn(0.6f, 1.4f))

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        val utteranceId = "feu_${UUID.randomUUID()}"
        _isSpeaking.value = true
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS", e)
        } finally {
            _isSpeaking.value = false
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        initialized = false
        _isSpeaking.value = false
    }
}
