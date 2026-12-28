package com.example.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.FeuAiRepository
import com.example.data.CommandLogEntity
import com.example.data.CustomCommandEntity
import com.example.data.FeuDatabase
import com.example.data.FeuPreferences
import com.example.data.FeuRepository
import com.example.data.FeuSettings
import com.example.model.AiMode
import com.example.model.CREATOR_RESPONSE_BN
import com.example.model.DeviceTelemetry
import com.example.model.FeuBehavior
import com.example.model.FeuTab
import com.example.model.InstalledAppItem
import com.example.model.PermissionStatus
import com.example.model.TtsVoiceOption
import com.example.model.VoiceState
import com.example.service.FeuAccessibilityService
import com.example.service.FeuEventBus
import com.example.service.FeuOverlayService
import com.example.service.FeuVoiceService
import com.example.system.FeuCommandEngine
import com.example.system.FeuDeviceController
import com.example.voice.FeuTtsManager
import com.example.voice.FeuVoiceRecognizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FeuViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = FeuRepository(FeuDatabase.getInstance(appContext).feuDao())
    private val prefs = FeuPreferences(appContext)
    private val deviceController = FeuDeviceController(appContext)
    private val commandEngine = FeuCommandEngine(deviceController)
    private val aiRepository = FeuAiRepository()
    private val ttsManager = FeuTtsManager(appContext)

    private val voiceRecognizer = FeuVoiceRecognizer(
        context = appContext,
        onTranscript = { text, _ ->
            processUserCommand(text)
        },
        onWakeDetected = {
            wakeUpCharacter()
            _feuBehavior.value = FeuBehavior.LISTENING
            _feuReplyText.value = "জি বস! বলুন, আমি শুনছি..."
            _feuReplySource.value = "SYSTEM"
            _expressionEmoji.value = "👂"
            ttsManager.speak("জি বস, বলুন!", forceSpeak = true)
        },
        onErrorMessage = { msg ->
            _voiceState.value = if (_isWakeActive.value) VoiceState.WAKE_LISTENING else VoiceState.IDLE
            _feuReplyText.value = msg
            _feuReplySource.value = "SYSTEM"
        }
    )

    val customCommands: StateFlow<List<CustomCommandEntity>> = repository.customCommands
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val commandLogs: StateFlow<List<CommandLogEntity>> = repository.commandLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking
    val ttsReady: StateFlow<Boolean> = ttsManager.isReady
    val bengaliVoices: StateFlow<List<TtsVoiceOption>> = ttsManager.bengaliVoices
    val selectedVoiceLabel: StateFlow<String> = ttsManager.selectedVoiceLabel

    val partialTranscript: StateFlow<String> = voiceRecognizer.partialText
    val audioLevel: StateFlow<Float> = voiceRecognizer.audioLevel

    val overlayRunning: StateFlow<Boolean> = FeuEventBus.overlayRunning
    val voiceServiceRunning: StateFlow<Boolean> = FeuEventBus.voiceServiceRunning
    val accessibilityConnected: StateFlow<Boolean> = FeuAccessibilityService.isConnected

    private val _selectedTab = MutableStateFlow(FeuTab.HOME)
    val selectedTab: StateFlow<FeuTab> = _selectedTab.asStateFlow()

    private val _settings = MutableStateFlow(prefs.load())
    val settings: StateFlow<FeuSettings> = _settings.asStateFlow()

    private val _permissions = MutableStateFlow(readPermissions())
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private val _voiceState = MutableStateFlow(VoiceState.IDLE)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    private val _isWakeActive = MutableStateFlow(false)
    val isWakeActive: StateFlow<Boolean> = _isWakeActive.asStateFlow()

    private val _feuBehavior = MutableStateFlow(FeuBehavior.IDLE)
    val feuBehavior: StateFlow<FeuBehavior> = _feuBehavior.asStateFlow()

    private val _feuReplyText = MutableStateFlow(
        "আসসালামু আলাইকুম বস! আমি ফেউ। বলুন আজ কী ওপেন করবো?"
    )
    val feuReplyText: StateFlow<String> = _feuReplyText.asStateFlow()

    private val _feuReplySource = MutableStateFlow("SYSTEM")
    val feuReplySource: StateFlow<String> = _feuReplySource.asStateFlow()

    private val _expressionEmoji = MutableStateFlow<String?>(null)
    val expressionEmoji: StateFlow<String?> = _expressionEmoji.asStateFlow()

    private val _enteringAppPackage = MutableStateFlow<String?>(null)
    val enteringAppPackage: StateFlow<String?> = _enteringAppPackage.asStateFlow()

    private val _torchOn = MutableStateFlow(false)
    val torchOn: StateFlow<Boolean> = _torchOn.asStateFlow()

    private val _sosActive = MutableStateFlow(false)
    val sosActive: StateFlow<Boolean> = _sosActive.asStateFlow()

    private val _telemetry = MutableStateFlow(deviceController.getDeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _aiMode = MutableStateFlow(
        AiMode.entries.firstOrNull { it.name == _settings.value.aiModeName } ?: AiMode.COMPANION
    )
    val aiMode: StateFlow<AiMode> = _aiMode.asStateFlow()

    private val _memoryTurnCount = MutableStateFlow(0)
    val memoryTurnCount: StateFlow<Int> = _memoryTurnCount.asStateFlow()

    private val _selectedImage = MutableStateFlow<Bitmap?>(null)
    val selectedImage: StateFlow<Bitmap?> = _selectedImage.asStateFlow()

    private var idleSleepJob: Job? = null
    private var emojiClearJob: Job? = null
    private var sosJob: Job? = null

    private val tapQuips = listOf(
        "আরে ভাই, সুড়সুড়ি লাগে তো! হাহা!" to "😂",
        "বলো বস, কী করতে হবে?" to "😎",
        "আমি কিন্তু $CREATOR_RESPONSE_BN!" to "👑",
        "একটু দুষ্টুমি না করলে ভালো লাগে নাকি?" to "😜",
        "ডাকলেই আমি স্ক্রিন থেকে ঝাঁপিয়ে হাজির!" to "🔥"
    )

    init {
        viewModelScope.launch {
            repository.seedDefaultsIfEmpty()
        }
        viewModelScope.launch(Dispatchers.IO) {
            val apps = deviceController.loadInstalledApps(limit = 36)
            _installedApps.value = apps
        }
        viewModelScope.launch {
            ttsManager.isSpeaking.collect { speaking ->
                if (speaking) {
                    _voiceState.value = VoiceState.SPEAKING
                    if (_feuBehavior.value != FeuBehavior.ENTERING_APP) {
                        _feuBehavior.value = FeuBehavior.TALKING
                    }
                    voiceRecognizer.pauseTemporarily()
                } else {
                    if (_voiceState.value == VoiceState.SPEAKING) {
                        _voiceState.value = if (_isWakeActive.value) {
                            VoiceState.WAKE_LISTENING
                        } else {
                            VoiceState.IDLE
                        }
                    }
                    if (_feuBehavior.value == FeuBehavior.TALKING) {
                        _feuBehavior.value = FeuBehavior.IDLE
                    }
                    voiceRecognizer.resumeIfWakeEnabled(550L)
                    scheduleIdleSleep()
                }
            }
        }
        viewModelScope.launch {
            voiceRecognizer.isListening.collect { listening ->
                if (listening && !ttsManager.isSpeaking.value) {
                    _voiceState.value = if (_isWakeActive.value && partialTranscript.value.isBlank()) {
                        VoiceState.WAKE_LISTENING
                    } else {
                        VoiceState.ACTIVE_LISTENING
                    }
                }
            }
        }
        viewModelScope.launch {
            FeuEventBus.events.collect { event ->
                _feuReplyText.value = event.replyBn
                _feuReplySource.value = event.source
            }
        }
        scheduleIdleSleep()
    }

    fun selectTab(tab: FeuTab) {
        _selectedTab.value = tab
    }

    fun refreshPermissions() {
        _permissions.value = readPermissions()
        _telemetry.value = deviceController.getDeviceTelemetry()
        ttsManager.refreshAvailableVoicesAndApply()
    }

    fun refreshTelemetry(speakSummary: Boolean = false) {
        viewModelScope.launch {
            val t = withContext(Dispatchers.IO) { deviceController.getDeviceTelemetry() }
            _telemetry.value = t
            if (speakSummary) {
                val msg = deviceController.getDeviceHealthBn()
                _feuReplyText.value = msg
                _feuReplySource.value = "OFFLINE"
                _feuBehavior.value = FeuBehavior.TALKING
                ttsManager.speak(msg, forceSpeak = false)
            }
        }
    }

    private fun readPermissions(): PermissionStatus = PermissionStatus(
        micGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED,
        overlayGranted = Settings.canDrawOverlays(appContext),
        accessibilityEnabled = FeuAccessibilityService.instance != null,
        writeSettingsGranted = Settings.System.canWrite(appContext),
        notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    )

    fun startSingleVoiceListen() {
        refreshPermissions()
        if (!_permissions.value.micGranted) {
            _feuReplyText.value = "বস, আগে মাইক্রোফোনের অনুমতি দিন!"
            _feuReplySource.value = "SYSTEM"
            return
        }
        wakeUpCharacter()
        ttsManager.stop()
        _voiceState.value = VoiceState.ACTIVE_LISTENING
        _feuBehavior.value = FeuBehavior.LISTENING
        _feuReplyText.value = "শুনছি বস, বাংলায় বলুন..."
        _feuReplySource.value = "SYSTEM"
        voiceRecognizer.startSingleCommand()
    }

    fun toggleWakeWordListening(enable: Boolean) {
        refreshPermissions()
        if (enable && !_permissions.value.micGranted) {
            _feuReplyText.value = "ওয়েক ওয়ার্ড শুনতে মাইক্রোফোন অনুমতি দিন বস।"
            return
        }
        updateSettings { it.copy(alwaysListening = enable) }
        _isWakeActive.value = enable
        if (enable) {
            _voiceState.value = VoiceState.WAKE_LISTENING
            _feuReplyText.value = "ওয়েক ওয়ার্ড চালু! বলুন: \"${_settings.value.wakeWord}\""
            voiceRecognizer.startWakeWordLoop()
            FeuVoiceService.start(appContext)
        } else {
            _voiceState.value = VoiceState.IDLE
            voiceRecognizer.stopAll()
            FeuVoiceService.stop(appContext)
        }
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun onFeuTapped() {
        wakeUpCharacter()
        val (quip, emoji) = tapQuips.random()
        _feuBehavior.value = FeuBehavior.REACTING
        _feuReplyText.value = quip
        _feuReplySource.value = "OFFLINE"
        showTempEmoji(emoji, 2200L)
        ttsManager.speak(quip, forceSpeak = false)
        viewModelScope.launch {
            delay(1300L)
            if (_feuBehavior.value == FeuBehavior.REACTING) {
                _feuBehavior.value = FeuBehavior.IDLE
            }
        }
    }

    fun triggerBehavior(behavior: FeuBehavior, customMessage: String? = null, emoji: String? = null) {
        if (behavior == FeuBehavior.SLEEPING) {
            idleSleepJob?.cancel()
            _feuBehavior.value = FeuBehavior.SLEEPING
            _feuReplyText.value = customMessage ?: "ঠিক আছে বস, একটু ঘুম দিলাম... ডাকলেই উঠবো!"
            _expressionEmoji.value = "💤"
            return
        }
        wakeUpCharacter()
        _feuBehavior.value = behavior
        if (emoji != null) showTempEmoji(emoji, 2200L)
        if (customMessage != null) {
            _feuReplyText.value = customMessage
            _feuReplySource.value = "OFFLINE"
        }
    }

    fun launchAppWithAnimation(app: InstalledAppItem) {
        wakeUpCharacter()
        val msg = "চললাম ${app.label}-এর ভেতরে! টুপ করে ঢুকে পড়ছি!"
        _feuReplyText.value = msg
        _feuReplySource.value = "OFFLINE"
        _feuBehavior.value = FeuBehavior.ENTERING_APP
        _enteringAppPackage.value = app.packageName
        showTempEmoji("🚪", 1200L)
        ttsManager.speak(msg, forceSpeak = false)
        FeuOverlayService.notifyBubble(appContext, msg, enterApp = true)

        viewModelScope.launch {
            repository.addLog(
                userInput = "${app.label} খোলো",
                assistantReply = msg,
                source = "OFFLINE",
                actionLabel = app.label
            )
            delay(680L)
            deviceController.launchApp(app.packageName)
            delay(350L)
            _enteringAppPackage.value = null
            _feuBehavior.value = FeuBehavior.IDLE
        }
    }

    fun processUserCommand(rawInput: String) {
        val input = rawInput.trim()
        if (input.isEmpty()) return

        wakeUpCharacter()
        _voiceState.value = VoiceState.PROCESSING

        viewModelScope.launch {
            val enabled = repository.getEnabledCommands()
            val offlineResult = commandEngine.executeOffline(
                rawInput = input,
                customCommands = enabled,
                deferAppLaunch = true
            )

            if (offlineResult.handled) {
                _feuReplyText.value = offlineResult.replyBn
                _feuReplySource.value = "OFFLINE"
                _feuBehavior.value = offlineResult.behaviorHint
                _torchOn.value = deviceController.isTorchOn()

                when (offlineResult.behaviorHint) {
                    FeuBehavior.FUNNY_FACE -> showTempEmoji("😂", 2400L)
                    FeuBehavior.PEEKING -> showTempEmoji("👀", 2200L)
                    FeuBehavior.SLEEPING -> _expressionEmoji.value = "💤"
                    FeuBehavior.ENTERING_APP -> showTempEmoji("🚪", 1500L)
                    else -> showTempEmoji("✨", 1800L)
                }

                repository.addLog(
                    userInput = input,
                    assistantReply = offlineResult.replyBn,
                    source = "OFFLINE",
                    actionLabel = offlineResult.actionLabel
                )
                FeuOverlayService.notifyBubble(
                    appContext,
                    offlineResult.replyBn,
                    enterApp = offlineResult.launchedPackage != null
                )
                ttsManager.speak(offlineResult.replyBn, forceSpeak = false)

                val launchPkg = offlineResult.launchedPackage
                if (launchPkg != null) {
                    _enteringAppPackage.value = launchPkg
                    delay(720L)
                    if (launchPkg == "com.android.camera") {
                        deviceController.openCamera()
                    } else {
                        deviceController.launchApp(launchPkg)
                    }
                    delay(300L)
                    _enteringAppPackage.value = null
                    _feuBehavior.value = FeuBehavior.IDLE
                } else if (!ttsManager.isSpeaking.value) {
                    _voiceState.value = if (_isWakeActive.value) VoiceState.WAKE_LISTENING else VoiceState.IDLE
                }
                return@launch
            }

            // Not an offline system command -> Call Gemini via Firebase AI Logic!
            _feuReplyText.value = "ভাবছি বস..."
            _feuReplySource.value = "AI"
            _feuBehavior.value = FeuBehavior.PEEKING

            val aiResult = aiRepository.askStreaming(
                userMessage = input,
                mode = _aiMode.value,
                onPartial = { partial ->
                    _feuReplyText.value = partial
                    _feuBehavior.value = FeuBehavior.TALKING
                }
            )

            aiResult.onSuccess { reply ->
                _feuReplyText.value = reply
                _feuReplySource.value = "AI"
                _feuBehavior.value = FeuBehavior.TALKING
                _memoryTurnCount.value = aiRepository.memoryTurnCount()
                showTempEmoji("😎", 2000L)
                repository.addLog(
                    userInput = input,
                    assistantReply = reply,
                    source = "AI",
                    actionLabel = _aiMode.value.labelBn
                )
                FeuOverlayService.notifyBubble(appContext, reply)
                ttsManager.speak(reply, forceSpeak = false)
            }.onFailure {
                val fallback = aiRepository.offlineFallbackQuip(input)
                _feuReplyText.value = fallback
                _feuReplySource.value = "OFFLINE"
                _feuBehavior.value = FeuBehavior.TALKING
                repository.addLog(
                    userInput = input,
                    assistantReply = fallback,
                    source = "OFFLINE",
                    actionLabel = "অফলাইন উত্তর"
                )
                ttsManager.speak(fallback, forceSpeak = false)
                _voiceState.value = if (_isWakeActive.value) VoiceState.WAKE_LISTENING else VoiceState.IDLE
            }
        }
    }

    // Quick Hardware Actions
    fun toggleTorch() {
        val next = !_torchOn.value
        val ok = deviceController.setTorch(next)
        _torchOn.value = if (ok) next else _torchOn.value
        val msg = when {
            !ok -> "এই ফোনে টর্চ লাইট চালু করা যায়নি বস।"
            next -> "টর্চ জ্বালিয়ে দিলাম বস!"
            else -> "টর্চ বন্ধ করে দিলাম বস।"
        }
        _feuReplyText.value = msg
        _feuReplySource.value = "OFFLINE"
        ttsManager.speak(msg, forceSpeak = false)
    }

    fun quickWifi() = processUserCommand("ওয়াইফাই খোলো")
    fun quickVolumeUp() {
        val pct = deviceController.adjustVolume(AudioManager.ADJUST_RAISE)
        val msg = "ভলিউম এখন ${FeuDeviceController.toBengaliDigits(pct.toString())} শতাংশ বস।"
        _feuReplyText.value = msg
        _feuReplySource.value = "OFFLINE"
        ttsManager.speak(msg, forceSpeak = false)
    }
    fun quickBattery() = processUserCommand("ব্যাটারি কত")

    fun quickMediaToggle() = processUserCommand("গান প্লে করো")
    fun quickMorningBrief() = processUserCommand("সকালের আপডেট")
    fun quickNightMode() = processUserCommand("রাতের মোড")
    fun quickDeviceHealth() = refreshTelemetry(speakSummary = true)

    fun selectAiMode(mode: AiMode) {
        _aiMode.value = mode
        updateSettings { it.copy(aiModeName = mode.name) }
        _feuReplyText.value = "বস, এখন আমি \"${mode.labelBn}\" মোডে আছি!"
        _feuReplySource.value = "SYSTEM"
        showTempEmoji("✨", 1500L)
    }

    fun clearAiMemory() {
        aiRepository.clearMemory()
        _memoryTurnCount.value = 0
        _feuReplyText.value = "চ্যাট মেমোরি পরিষ্কার করে দিলাম বস! নতুন করে শুরু করুন।"
        _feuReplySource.value = "SYSTEM"
        Toast.makeText(appContext, "চ্যাট মেমোরি মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
    }

    fun onImageSelected(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) { decodeScaledBitmap(uri, maxEdgePx = 1024) }
            if (bitmap != null) {
                _selectedImage.value = bitmap
                _feuReplyText.value = "ছবি পেয়েছি বস! এখন ছবিটি নিয়ে প্রশ্ন লিখুন বা সেন্ড চাপুন।"
                _feuReplySource.value = "SYSTEM"
                showTempEmoji("📸", 1800L)
            } else {
                Toast.makeText(appContext, "ছবিটি পড়া যায়নি বস।", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun clearSelectedImage() {
        _selectedImage.value = null
    }

    fun analyzeSelectedImage(prompt: String = "") {
        val bitmap = _selectedImage.value ?: return
        wakeUpCharacter()
        _voiceState.value = VoiceState.PROCESSING
        _feuReplyText.value = "ছবিটি ভালোভাবে দেখছি বস..."
        _feuReplySource.value = "AI"
        _feuBehavior.value = FeuBehavior.PEEKING

        viewModelScope.launch {
            val result = aiRepository.askWithImageStreaming(
                userMessage = prompt.trim(),
                bitmap = bitmap,
                mode = _aiMode.value,
                onPartial = { partial ->
                    _feuReplyText.value = partial
                    _feuBehavior.value = FeuBehavior.TALKING
                }
            )
            result.onSuccess { reply ->
                _feuReplyText.value = reply
                _feuReplySource.value = "AI"
                _feuBehavior.value = FeuBehavior.TALKING
                _memoryTurnCount.value = aiRepository.memoryTurnCount()
                _selectedImage.value = null
                showTempEmoji("✨", 2000L)
                repository.addLog(
                    userInput = prompt.ifBlank { "[ছবি বিশ্লেষণ]" },
                    assistantReply = reply,
                    source = "AI",
                    actionLabel = "ভিশন এআই"
                )
                FeuOverlayService.notifyBubble(appContext, reply)
                ttsManager.speak(reply, forceSpeak = false)
            }.onFailure { err ->
                val errorMsg = "AI error: ${err.javaClass.simpleName} ${err.message?.take(250)}"
                _feuReplyText.value = errorMsg
                _feuReplySource.value = "SYSTEM"
                _feuBehavior.value = FeuBehavior.IDLE
                _voiceState.value = if (_isWakeActive.value) VoiceState.WAKE_LISTENING else VoiceState.IDLE
                android.util.Log.e("FeuViewModel", "Vision analysis failed", err)
            }
        }
    }

    private fun decodeScaledBitmap(uri: Uri, maxEdgePx: Int): Bitmap? {
        return try {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(appContext.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val maxDim = maxOf(info.size.width, info.size.height)
                    if (maxDim > maxEdgePx) {
                        val scale = maxEdgePx.toFloat() / maxDim.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1)
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } ?: return null

            val maxDim = maxOf(raw.width, raw.height)
            if (maxDim <= maxEdgePx) {
                raw
            } else {
                val scale = maxEdgePx.toFloat() / maxDim.toFloat()
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("FeuViewModel", "Failed to decode selected image", e)
            null
        }
    }

    fun copyCurrentReply() {
        val ok = deviceController.copyToClipboard(_feuReplyText.value)
        Toast.makeText(
            appContext,
            if (ok) "উত্তর কপি হয়েছে" else "কপি করা যায়নি",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun shareCurrentReply() {
        deviceController.shareText(_feuReplyText.value)
    }

    fun toggleSosFlash() {
        if (_sosActive.value) {
            sosJob?.cancel()
            sosJob = null
            _sosActive.value = false
            deviceController.setTorch(false)
            _torchOn.value = false
            _feuReplyText.value = "এসওএস ফ্ল্যাশ বন্ধ করে দিলাম বস।"
            return
        }
        _sosActive.value = true
        _feuReplyText.value = "জরুরি এসওএস ফ্ল্যাশ চালু! বন্ধ করতে আবার ট্যাপ করুন।"
        sosJob = viewModelScope.launch {
            try {
                while (_sosActive.value) {
                    deviceController.setTorch(true)
                    _torchOn.value = true
                    delay(260L)
                    deviceController.setTorch(false)
                    _torchOn.value = false
                    delay(260L)
                }
            } finally {
                deviceController.setTorch(false)
                _torchOn.value = false
                _sosActive.value = false
            }
        }
    }

    fun exportCustomCommandsJson() {
        val list = customCommands.value
        val payload = buildString {
            appendLine("ফেউ কাস্টম কমান্ড ব্যাকআপ (তৈরি করেছেন জিএমসি মিজান ভাই)")
            appendLine("--------------------------------")
            list.forEachIndexed { idx, cmd ->
                appendLine("${idx + 1}. \"${cmd.triggerPhrase}\" → ${cmd.actionType} ${if (cmd.actionTarget.isNotBlank()) "(${cmd.actionTarget})" else ""}")
                appendLine("   উত্তর: ${cmd.replyText}")
            }
        }
        deviceController.shareText(payload, "ফেউ কমান্ড ব্যাকআপ শেয়ার করুন")
    }

    // Custom Commands & Logs CRUD
    fun addCustomCommand(
        trigger: String,
        actionType: String,
        target: String,
        reply: String
    ) {
        if (trigger.isBlank()) return
        viewModelScope.launch {
            repository.addCommand(
                CustomCommandEntity(
                    triggerPhrase = trigger.trim(),
                    actionType = actionType,
                    actionTarget = target.trim(),
                    replyText = reply.trim().ifBlank { "হয়ে গেছে বস!" }
                )
            )
        }
    }

    fun toggleCustomCommand(cmd: CustomCommandEntity) {
        viewModelScope.launch { repository.toggleCommand(cmd) }
    }

    fun deleteCustomCommand(cmd: CustomCommandEntity) {
        viewModelScope.launch { repository.deleteCommand(cmd) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearLogs() }
    }

    // Settings & Overlay
    fun updateSettings(transform: (FeuSettings) -> FeuSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.save(updated)
        ttsManager.refreshAvailableVoicesAndApply()
    }

    fun testMaleVoice() {
        ttsManager.applySettingsAndSpeakTest()
        _feuBehavior.value = FeuBehavior.TALKING
        _feuReplyText.value = "হ্যালো বস! আমি ফেউ। $CREATOR_RESPONSE_BN।"
        _feuReplySource.value = "OFFLINE"
    }

    fun toggleOverlay(enable: Boolean) {
        refreshPermissions()
        if (enable && !_permissions.value.overlayGranted) {
            openOverlayPermissionSettings()
            return
        }
        updateSettings { it.copy(overlayEnabled = enable) }
        if (enable) {
            FeuOverlayService.start(appContext, "বস, আমি এখন সব অ্যাপের ওপর হাঁটছি! 😎")
        } else {
            FeuOverlayService.stop(appContext)
        }
    }

    fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${appContext.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }

    fun openWriteSettingsPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${appContext.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }

    fun openOfflineVoicePackSettings() {
        deviceController.openVoicePackSettings()
    }

    private fun wakeUpCharacter() {
        if (_feuBehavior.value == FeuBehavior.SLEEPING) {
            _feuBehavior.value = FeuBehavior.IDLE
            _expressionEmoji.value = null
        }
        scheduleIdleSleep()
    }

    private fun scheduleIdleSleep() {
        idleSleepJob?.cancel()
        idleSleepJob = viewModelScope.launch {
            val seconds = _settings.value.idleSleepSeconds.coerceIn(8, 60)
            delay(seconds * 1000L)
            if (!ttsManager.isSpeaking.value && _voiceState.value != VoiceState.ACTIVE_LISTENING) {
                _feuBehavior.value = FeuBehavior.SLEEPING
                _expressionEmoji.value = "💤"
            }
        }
    }

    private fun showTempEmoji(emoji: String, durationMs: Long) {
        emojiClearJob?.cancel()
        _expressionEmoji.value = emoji
        emojiClearJob = viewModelScope.launch {
            delay(durationMs)
            if (_feuBehavior.value != FeuBehavior.SLEEPING) {
                _expressionEmoji.value = null
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        sosJob?.cancel()
        if (_sosActive.value) deviceController.setTorch(false)
        voiceRecognizer.stopAll()
        ttsManager.shutdown()
    }
}
