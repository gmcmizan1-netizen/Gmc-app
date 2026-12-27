package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.model.FeuTab
import com.example.ui.FeuViewModel
import com.example.ui.screens.CommandsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StageScreen
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FeuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            FeuTheme {
                FeuAppRoot()
            }
        }
    }
}

@Composable
private fun FeuAppRoot(viewModel: FeuViewModel = viewModel()) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val customCommands by viewModel.customCommands.collectAsStateWithLifecycle()
    val commandLogs by viewModel.commandLogs.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val behavior by viewModel.feuBehavior.collectAsStateWithLifecycle()
    val replyText by viewModel.feuReplyText.collectAsStateWithLifecycle()
    val replySource by viewModel.feuReplySource.collectAsStateWithLifecycle()
    val expressionEmoji by viewModel.expressionEmoji.collectAsStateWithLifecycle()
    val enteringAppPackage by viewModel.enteringAppPackage.collectAsStateWithLifecycle()
    val torchOn by viewModel.torchOn.collectAsStateWithLifecycle()
    val sosActive by viewModel.sosActive.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val aiMode by viewModel.aiMode.collectAsStateWithLifecycle()
    val memoryTurnCount by viewModel.memoryTurnCount.collectAsStateWithLifecycle()
    val selectedImage by viewModel.selectedImage.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isWakeActive by viewModel.isWakeActive.collectAsStateWithLifecycle()
    val overlayRunning by viewModel.overlayRunning.collectAsStateWithLifecycle()
    val bengaliVoices by viewModel.bengaliVoices.collectAsStateWithLifecycle()
    val selectedVoiceLabel by viewModel.selectedVoiceLabel.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissions()
        viewModel.startSingleVoiceListen()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        viewModel.onImageSelected(uri)
    }

    val requestMicFlow = {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionLauncher.launch(perms)
    }

    // Back button returns to Home from secondary tabs
    BackHandler(enabled = selectedTab != FeuTab.HOME) {
        viewModel.selectTab(FeuTab.HOME)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                FeuTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val icon = when (tab) {
                        FeuTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                        FeuTab.STAGE -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                        FeuTab.COMMANDS -> if (selected) Icons.Filled.Bolt else Icons.Outlined.Bolt
                        FeuTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(imageVector = icon, contentDescription = tab.labelBn) },
                        label = {
                            Text(
                                text = tab.labelBn,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ElectricCyan,
                            selectedTextColor = ElectricCyan,
                            indicatorColor = CyanContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(targetState = selectedTab, label = "tab_crossfade") { tab ->
                when (tab) {
                    FeuTab.HOME -> HomeScreen(
                        settings = settings,
                        behavior = behavior,
                        voiceState = voiceState,
                        audioLevel = audioLevel,
                        partialTranscript = partialTranscript,
                        replyText = replyText,
                        replySource = replySource,
                        expressionEmoji = expressionEmoji,
                        isSpeaking = isSpeaking,
                        isWakeActive = isWakeActive,
                        overlayRunning = overlayRunning,
                        torchOn = torchOn,
                        sosActive = sosActive,
                        telemetry = telemetry,
                        aiMode = aiMode,
                        memoryTurnCount = memoryTurnCount,
                        selectedImage = selectedImage,
                        selectedVoiceLabel = selectedVoiceLabel,
                        onMicClick = {
                            if (permissions.micGranted) {
                                viewModel.startSingleVoiceListen()
                            } else {
                                requestMicFlow()
                            }
                        },
                        onStopSpeak = viewModel::stopSpeaking,
                        onFeuTap = viewModel::onFeuTapped,
                        onCommandSubmit = { text ->
                            if (selectedImage != null) {
                                viewModel.analyzeSelectedImage(text)
                            } else {
                                viewModel.processUserCommand(text)
                            }
                        },
                        onPickImage = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearImage = viewModel::clearSelectedImage,
                        onAnalyzeImage = { prompt -> viewModel.analyzeSelectedImage(prompt) },
                        onCopyReply = viewModel::copyCurrentReply,
                        onShareReply = viewModel::shareCurrentReply,
                        onSelectAiMode = viewModel::selectAiMode,
                        onClearMemory = viewModel::clearAiMemory,
                        onRefreshTelemetry = { viewModel.refreshTelemetry(speakSummary = true) },
                        onToggleTorch = viewModel::toggleTorch,
                        onToggleSos = viewModel::toggleSosFlash,
                        onQuickWifi = viewModel::quickWifi,
                        onQuickVolumeUp = viewModel::quickVolumeUp,
                        onQuickBattery = viewModel::quickBattery,
                        onQuickMediaToggle = viewModel::quickMediaToggle,
                        onQuickMorningBrief = viewModel::quickMorningBrief,
                        onQuickNightMode = viewModel::quickNightMode,
                        onToggleOverlay = { viewModel.toggleOverlay(!overlayRunning) }
                    )

                    FeuTab.STAGE -> StageScreen(
                        installedApps = installedApps,
                        behavior = behavior,
                        replyText = replyText,
                        expressionEmoji = expressionEmoji,
                        enteringAppPackage = enteringAppPackage,
                        overlayRunning = overlayRunning,
                        onTriggerBehavior = viewModel::triggerBehavior,
                        onFeuTap = viewModel::onFeuTapped,
                        onAppLaunch = viewModel::launchAppWithAnimation,
                        onToggleOverlay = { viewModel.toggleOverlay(!overlayRunning) }
                    )

                    FeuTab.COMMANDS -> CommandsScreen(
                        customCommands = customCommands,
                        logs = commandLogs,
                        onAddCommand = viewModel::addCustomCommand,
                        onToggleCommand = viewModel::toggleCustomCommand,
                        onDeleteCommand = viewModel::deleteCustomCommand,
                        onRunCommand = { phrase ->
                            viewModel.selectTab(FeuTab.HOME)
                            viewModel.processUserCommand(phrase)
                        },
                        onClearHistory = viewModel::clearHistory,
                        onExportCommands = viewModel::exportCustomCommandsJson
                    )

                    FeuTab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        permissions = permissions,
                        telemetry = telemetry,
                        sosActive = sosActive,
                        bengaliVoices = bengaliVoices,
                        selectedVoiceLabel = selectedVoiceLabel,
                        overlayRunning = overlayRunning,
                        isWakeActive = isWakeActive,
                        onRequestMicPermission = requestMicFlow,
                        onOpenOverlaySettings = viewModel::openOverlayPermissionSettings,
                        onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                        onOpenWriteSettings = viewModel::openWriteSettingsPermission,
                        onOpenOfflineVoicePack = viewModel::openOfflineVoicePackSettings,
                        onUpdateSettings = viewModel::updateSettings,
                        onTestVoice = viewModel::testMaleVoice,
                        onToggleOverlay = viewModel::toggleOverlay,
                        onToggleWakeWord = viewModel::toggleWakeWordListening,
                        onToggleSos = viewModel::toggleSosFlash,
                        onRefreshTelemetry = { viewModel.refreshTelemetry(speakSummary = false) },
                        onExportCommands = viewModel::exportCustomCommandsJson
                    )
                }
            }
        }
    }
}
