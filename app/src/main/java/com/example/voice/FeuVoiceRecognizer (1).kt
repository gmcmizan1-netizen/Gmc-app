package com.example.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.data.FeuPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "FeuVoiceRecognizer"

class FeuVoiceRecognizer(
    private val context: Context,
    private val onTranscript: (text: String, isFromWakeWord: Boolean) -> Unit,
    private val onWakeDetected: () -> Unit,
    private val onErrorMessage: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val prefs = FeuPreferences(context)

    private var recognizer: SpeechRecognizer? = null
    private var continuousWakeMode = false
    private var activeCommandMode = false
    private var isRestartScheduled = false

    // Error 12/13 (language not supported) হলে পরের ভাষা দিয়ে চেষ্টা করা হয়
    private val languages = listOf("bn-BD", "bn-IN")
    private var languageIndex = 0

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isWakeModeActive = MutableStateFlow(false)
    val isWakeModeActive: StateFlow<Boolean> = _isWakeModeActive.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startSingleCommand() {
        mainHandler.post {
            activeCommandMode = true
            _partialText.value = ""
            playTone(ToneGenerator.TONE_PROP_BEEP)
            startInternal(preferOffline = prefs.load().offlinePreferMode)
        }
    }

    fun startWakeWordLoop() {
        mainHandler.post {
            continuousWakeMode = true
            _isWakeModeActive.value = true
            startInternal(preferOffline = prefs.load().offlinePreferMode)
        }
    }

    fun stopAll() {
        mainHandler.post {
            continuousWakeMode = false
            activeCommandMode = false
            _isWakeModeActive.value = false
            _isListening.value = false
            _audioLevel.value = 0f
            _partialText.value = ""
            isRestartScheduled = false
            try {
                recognizer?.cancel()
                recognizer?.destroy()
            } catch (_: Exception) {
            }
            recognizer = null
        }
    }

    fun pauseTemporarily() {
        mainHandler.post {
            _isListening.value = false
            _audioLevel.value = 0f
            try {
                recognizer?.cancel()
            } catch (_: Exception) {
            }
        }
    }

    fun resumeIfWakeEnabled(delayMs: Long = 600L) {
        if (!continuousWakeMode) return
        scheduleRestart(delayMs)
    }

    private fun startInternal(preferOffline: Boolean) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _isListening.value = false
            onErrorMessage("এই ফোনে স্পিচ রিকগনিশন সেবা পাওয়া যায়নি।")
            return
        }

        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }

        try {
            recognizer = createRecognizer().apply {
                setRecognitionListener(listener)
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languages[languageIndex])
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languages[languageIndex])
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 4)
                // অফলাইন বাংলা প্যাক না থাকলে error 12 আসে, তাই অনলাইন ব্যবহার
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }

            recognizer?.startListening(intent)
            _isListening.value = true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            _isListening.value = false
            if (continuousWakeMode) {
                scheduleRestart(1800L)
            } else {
                onErrorMessage("মাইক্রোফোন চালু করা যায়নি। অনুমতি চেক করুন।")
            }
        }
    }

    // ফোনে Google-এর স্পিচ সেবা থাকলে সেটাই ব্যবহার করা হয়
    private fun createRecognizer(): SpeechRecognizer {
        val appContext = context.applicationContext
        val google = appContext.packageManager
            .queryIntentServices(Intent("android.speech.RecognitionService"), 0)
            .map { it.serviceInfo }
            .filter {
                it.packageName == "com.google.android.googlequicksearchbox" ||
                    it.packageName == "com.google.android.tts"
            }
            .minByOrNull { if (it.packageName == "com.google.android.googlequicksearchbox") 0 else 1 }
        return if (google != null) {
            SpeechRecognizer.createSpeechRecognizer(
                appContext,
                ComponentName(google.packageName, google.name)
            )
        } else {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _isListening.value = true
        }

        override fun onBeginningOfSpeech() {
            _isListening.value = true
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _audioLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _audioLevel.value = 0f
        }

        override fun onError(error: Int) {
            _isListening.value = false
            _audioLevel.value = 0f
            val shouldRestart = continuousWakeMode && !activeCommandMode
            // 12 = ভাষা সমর্থিত নয়, 13 = ভাষা ডাউনলোড নেই
            if ((error == 12 || error == 13) && languageIndex < languages.lastIndex) {
                languageIndex++
                mainHandler.postDelayed({
                    if (activeCommandMode || continuousWakeMode) {
                        startInternal(preferOffline = false)
                    }
                }, 300L)
                return
            }
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    if (activeCommandMode) {
                        activeCommandMode = false
                        onErrorMessage("কিছু শুনতে পাইনি বস, আবার বলুন।")
                    }
                    if (continuousWakeMode) scheduleRestart(450L)
                }

                SpeechRecognizer.ERROR_AUDIO -> {
                    activeCommandMode = false
                    onErrorMessage("অডিও সমস্যা হয়েছে, আবার চেষ্টা করুন।")
                    if (shouldRestart) scheduleRestart(2000L)
                }

                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    continuousWakeMode = false
                    activeCommandMode = false
                    _isWakeModeActive.value = false
                    onErrorMessage("মাইক্রোফোনের অনুমতি দেওয়া হয়নি।")
                }

                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                    if (activeCommandMode) {
                        activeCommandMode = false
                        onErrorMessage("অফলাইন ভয়েস প্যাক না থাকায় শুনতে পারেনি।")
                    }
                    if (continuousWakeMode) scheduleRestart(2200L)
                }

                else -> {
                    if (activeCommandMode) {
                        activeCommandMode = false
                        onErrorMessage("ভয়েস বুঝতে সমস্যা হয়েছে (কোড $error), আবার বলুন।")
                    }
                    if (continuousWakeMode) scheduleRestart(1200L)
                }
            }
        }

        override fun onResults(results: Bundle?) {
            _isListening.value = false
            _audioLevel.value = 0f
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val best = matches.firstOrNull()?.trim().orEmpty()
            _partialText.value = ""

            if (best.isEmpty()) {
                if (activeCommandMode) {
                    activeCommandMode = false
                }
                if (continuousWakeMode) scheduleRestart(450L)
                return
            }

            if (activeCommandMode) {
                activeCommandMode = false
                val stripped = stripWakeWord(best)?.second ?: best
                onTranscript(stripped.ifBlank { best }, false)
                if (continuousWakeMode) scheduleRestart(1400L)
                return
            }

            // Wake word mode
            val wakeMatch = matches.firstNotNullOfOrNull { stripWakeWord(it) }
            if (wakeMatch != null) {
                val trailingCommand = wakeMatch.second
                playTone(ToneGenerator.TONE_PROP_ACK)
                onWakeDetected()
                if (trailingCommand.isNotBlank()) {
                    onTranscript(trailingCommand, true)
                    if (continuousWakeMode) scheduleRestart(1800L)
                } else {
                    // Wait briefly then listen for the actual command
                    activeCommandMode = true
                    mainHandler.postDelayed({
                        if (activeCommandMode) {
                            startInternal(preferOffline = prefs.load().offlinePreferMode)
                        }
                    }, 550L)
                }
            } else if (continuousWakeMode) {
                scheduleRestart(350L)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty() && activeCommandMode) {
                _partialText.value = partial
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun stripWakeWord(phrase: String): Pair<String, String>? {
        val lower = phrase.lowercase().trim()
        val wakeWords = prefs.getAllWakeWords().sortedByDescending { it.length }
        for (wake in wakeWords) {
            if (lower == wake) {
                return wake to ""
            }
            if (lower.startsWith("$wake ") || lower.startsWith("$wake,") || lower.startsWith("$wake।")) {
                val rest = phrase.substring(wake.length).trim(' ', ',', '।', '!', '?')
                return wake to rest
            }
            if (lower.contains(wake)) {
                val idx = lower.indexOf(wake)
                val rest = phrase.substring(idx + wake.length).trim(' ', ',', '।', '!', '?')
                return wake to rest
            }
        }
        return null
    }

    private fun scheduleRestart(delayMs: Long) {
        if (isRestartScheduled || !continuousWakeMode) return
        isRestartScheduled = true
        mainHandler.postDelayed({
            isRestartScheduled = false
            if (continuousWakeMode && !activeCommandMode) {
                startInternal(preferOffline = prefs.load().offlinePreferMode)
            }
        }, delayMs)
    }

    private fun playTone(toneType: Int) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 60)
            tg.startTone(toneType, 120)
            mainHandler.postDelayed({
                try {
                    tg.release()
                } catch (_: Exception) {
                }
            }, 220L)
        } catch (_: Exception) {
        }
    }
}
