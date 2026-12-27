package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import android.graphics.Bitmap
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FeuSettings
import com.example.model.AiMode
import com.example.model.DeviceTelemetry
import com.example.model.FeuBehavior
import com.example.model.VoiceState
import com.example.system.FeuDeviceController
import com.example.ui.components.AlexaVoiceRingButton
import com.example.ui.components.FeuAnimatedCharacter
import com.example.ui.components.FeuSpeechBubble
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IndigoPulse
import com.example.ui.theme.MangoAmber
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintGlow
import com.example.ui.theme.NeonCoral
import java.util.Locale

private val quickChips = listOf(
    "কে তৈরি করেছে?",
    "সকালের আপডেট",
    "২৫ গুণ ৪ কত",
    "স্টোরেজ কত",
    "টর্চ জ্বালাও",
    "পরের গান",
    "ক্লিপবোর্ড পড়ো",
    "ম্যাপে ঢাকা",
    "কৌতুক বলো",
    "কুইক সেটিংস",
    "উঁকি দাও",
    "ঘুমাও"
)

@Composable
fun HomeScreen(
    settings: FeuSettings,
    behavior: FeuBehavior,
    voiceState: VoiceState,
    audioLevel: Float,
    partialTranscript: String,
    replyText: String,
    replySource: String,
    expressionEmoji: String?,
    isSpeaking: Boolean,
    isWakeActive: Boolean,
    overlayRunning: Boolean,
    torchOn: Boolean,
    sosActive: Boolean = false,
    telemetry: DeviceTelemetry = DeviceTelemetry(),
    aiMode: AiMode = AiMode.COMPANION,
    memoryTurnCount: Int = 0,
    selectedImage: Bitmap? = null,
    selectedVoiceLabel: String,
    onMicClick: () -> Unit,
    onStopSpeak: () -> Unit,
    onFeuTap: () -> Unit,
    onCommandSubmit: (String) -> Unit,
    onPickImage: () -> Unit = {},
    onClearImage: () -> Unit = {},
    onAnalyzeImage: (String) -> Unit = {},
    onCopyReply: () -> Unit = {},
    onShareReply: () -> Unit = {},
    onSelectAiMode: (AiMode) -> Unit = {},
    onClearMemory: () -> Unit = {},
    onRefreshTelemetry: () -> Unit = {},
    onToggleTorch: () -> Unit,
    onToggleSos: () -> Unit = {},
    onQuickWifi: () -> Unit,
    onQuickVolumeUp: () -> Unit,
    onQuickBattery: () -> Unit,
    onQuickMediaToggle: () -> Unit = {},
    onQuickMorningBrief: () -> Unit = {},
    onQuickNightMode: () -> Unit = {},
    onToggleOverlay: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val haptics = LocalHapticFeedback.current
    val performHaptic = {
        if (settings.hapticEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    val glowAlpha by animateFloatAsState(
        targetValue = if (voiceState == VoiceState.ACTIVE_LISTENING || isSpeaking) 0.34f else 0.14f,
        animationSpec = tween(420),
        label = "glow_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E152A),
                        MaterialTheme.colorScheme.background,
                        Color(0xFF070A12)
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Brand Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.feu_avatar),
                            contentDescription = stringResource(R.string.cd_feu_character),
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, ElectricCyan, CircleShape)
                        )
                        Column {
                            Text(
                                text = "ফেউ",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = selectedVoiceLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricCyan
                            )
                        }
                    }

                    // Overlay live pill
                    Surface(
                        onClick = onToggleOverlay,
                        shape = RoundedCornerShape(50),
                        color = if (overlayRunning) MintContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .testTag("header_overlay_toggle")
                            .border(
                                1.dp,
                                if (overlayRunning) MintGlow else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(50)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (overlayRunning) MintGlow else MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Text(
                                text = if (overlayRunning) "স্ক্রিনে চালু" else "ওভারলে",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (overlayRunning) MintGlow else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 2. Hero Interactive Feu Stage Card
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(ElectricCyan.copy(alpha = 0.45f), IndigoPulse.copy(alpha = 0.25f))
                            ),
                            shape = RoundedCornerShape(26.dp)
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        ElectricCyan.copy(alpha = glowAlpha),
                                        IndigoPulse.copy(alpha = glowAlpha * 0.4f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Status badge row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = CyanContainer
                                ) {
                                    Text(
                                        text = "ওয়েক ওয়ার্ড: \"${settings.wakeWord}\"",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricCyan,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                AnimatedVisibility(visible = isSpeaking) {
                                    Surface(
                                        onClick = onStopSpeak,
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.testTag("stop_speaking_chip")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.StopCircle,
                                                contentDescription = stringResource(R.string.cd_stop_speaking),
                                                tint = NeonCoral,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "থামান",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NeonCoral
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            FeuSpeechBubble(
                                text = replyText,
                                sourceBadge = replySource,
                                onCopy = {
                                    performHaptic()
                                    onCopyReply()
                                },
                                onShare = {
                                    performHaptic()
                                    onShareReply()
                                }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            FeuAnimatedCharacter(
                                behavior = behavior,
                                facingRight = true,
                                characterHeight = 192.dp,
                                expressionEmoji = expressionEmoji,
                                onClick = onFeuTap
                            )

                            Text(
                                text = "ফেউ-কে টাচ করুন • ট্যাপ করলে দুষ্টুমি ও কথা বলবে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 3. Alexa-style Voice Orb Hub
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlexaVoiceRingButton(
                        voiceState = voiceState,
                        audioLevel = audioLevel,
                        wakeActive = isWakeActive,
                        onClick = onMicClick
                    )

                    Text(
                        text = when (voiceState) {
                            VoiceState.ACTIVE_LISTENING -> partialTranscript.ifBlank { "বাংলায় বলুন, আমি শুনছি..." }
                            VoiceState.PROCESSING -> "কমান্ড প্রসেস হচ্ছে..."
                            VoiceState.SPEAKING -> "ফেউ বাংলা পুরুষ কণ্ঠে বলছে..."
                            VoiceState.WAKE_LISTENING -> "\"${settings.wakeWord}\" বলে ডাকুন অথবা ট্যাপ করুন"
                            VoiceState.IDLE -> "ট্যাপ করে বাংলায় ভয়েস কমান্ড দিন"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = when (voiceState) {
                            VoiceState.ACTIVE_LISTENING -> ElectricCyan
                            VoiceState.SPEAKING -> MintGlow
                            VoiceState.PROCESSING -> MangoAmber
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 3b. Free AI Persona Mode Selector + Multi-turn Memory Reset
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(AiMode.entries) { mode ->
                        FilterChip(
                            selected = aiMode == mode,
                            onClick = {
                                performHaptic()
                                onSelectAiMode(mode)
                            },
                            label = {
                                Text(
                                    text = mode.labelBn,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = ElectricCyan,
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("ai_mode_${mode.name.lowercase()}")
                        )
                    }
                    if (memoryTurnCount > 0) {
                        item {
                            AssistChip(
                                onClick = {
                                    performHaptic()
                                    onClearMemory()
                                },
                                label = {
                                    Text("মেমোরি (${FeuDeviceController.toBengaliDigits(memoryTurnCount.toString())})")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "মেমোরি মুছুন",
                                        tint = NeonCoral,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("clear_memory_chip")
                            )
                        }
                    }
                }
            }

            // 4. Text Command Input + Zero-Permission Photo Picker (2026 Multimodal Vision AI)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimatedVisibility(visible = selectedImage != null) {
                        selectedImage?.let { bmp ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "নির্বাচিত ছবি",
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "ভিশন এআই ছবি যুক্ত হয়েছে",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = ElectricCyan
                                            )
                                            Text(
                                                text = "প্রশ্ন লিখুন অথবা নিচের অপশন চাপুন",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = onClearImage,
                                            modifier = Modifier.testTag("clear_image_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = stringResource(R.string.cd_clear_image),
                                                tint = NeonCoral
                                            )
                                        }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val visionPrompts = listOf(
                                            "এই ছবিতে কী আছে?",
                                            "ছবির লেখা পড়ে বাংলায় বলো",
                                            "অংক থাকলে সমাধান করো",
                                            "ইংরেজি লেখা অনুবাদ করো"
                                        )
                                        items(visionPrompts) { vp ->
                                            AssistChip(
                                                onClick = {
                                                    performHaptic()
                                                    onAnalyzeImage(vp)
                                                },
                                                label = { Text(vp, style = MaterialTheme.typography.labelMedium) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                performHaptic()
                                onPickImage()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(50.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                .testTag("pick_image_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = stringResource(R.string.cd_pick_image),
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = if (selectedImage != null) {
                                        "ছবিটি নিয়ে প্রশ্ন লিখুন..."
                                    } else {
                                        "লিখে কমান্ড দিন (যেমন: ২৫ গুণ ৪ কত)"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (inputText.isNotBlank() || selectedImage != null) {
                                        onCommandSubmit(inputText)
                                        inputText = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("command_input_field")
                        )

                        Surface(
                            onClick = {
                                if (inputText.isNotBlank() || selectedImage != null) {
                                    onCommandSubmit(inputText)
                                    inputText = ""
                                } else {
                                    onMicClick()
                                }
                            },
                            shape = CircleShape,
                            color = ElectricCyan,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("send_command_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (inputText.isNotBlank() || selectedImage != null) {
                                        Icons.AutoMirrored.Filled.Send
                                    } else {
                                        Icons.Filled.Mic
                                    },
                                    contentDescription = stringResource(
                                        if (inputText.isNotBlank() || selectedImage != null) {
                                            R.string.cd_send_command
                                        } else {
                                            R.string.cd_mic_button
                                        }
                                    ),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Quick Command Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickChips) { chip ->
                        AssistChip(
                            onClick = { onCommandSubmit(chip) },
                            label = {
                                Text(
                                    text = chip,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = if (chip.contains("কে তৈরি")) MangoAmber else ElectricCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = AssistChipDefaults.assistChipBorder(
                                enabled = true,
                                borderColor = if (chip.contains("কে তৈরি")) {
                                    MangoAmber.copy(alpha = 0.6f)
                                } else {
                                    MaterialTheme.colorScheme.outline
                                }
                            ),
                            modifier = Modifier.testTag("quick_chip_${quickChips.indexOf(chip)}")
                        )
                    }
                }
            }

            // 6. Quick Mobile Control Tiles (8 Free Instant Offline Controls)
            item {
                Text(
                    text = "তাৎক্ষণিক ফোন কন্ট্রোল (ফ্রি ও অফলাইন)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickControlTile(
                        title = if (torchOn) "টর্চ বন্ধ" else "টর্চ চালু",
                        icon = if (torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        accent = if (torchOn) MangoAmber else ElectricCyan,
                        active = torchOn,
                        onClick = { performHaptic(); onToggleTorch() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_torch")
                    )
                    QuickControlTile(
                        title = "ওয়াইফাই",
                        icon = Icons.Filled.Wifi,
                        accent = ElectricCyan,
                        active = false,
                        onClick = { performHaptic(); onQuickWifi() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_wifi")
                    )
                    QuickControlTile(
                        title = "ভলিউম +",
                        icon = Icons.Filled.VolumeUp,
                        accent = MintGlow,
                        active = false,
                        onClick = { performHaptic(); onQuickVolumeUp() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_volume")
                    )
                    QuickControlTile(
                        title = "ব্যাটারি",
                        icon = Icons.Filled.BatteryChargingFull,
                        accent = MangoAmber,
                        active = false,
                        onClick = { performHaptic(); onQuickBattery() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_battery")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickControlTile(
                        title = "গান ⏯",
                        icon = Icons.Filled.MusicNote,
                        accent = MintGlow,
                        active = false,
                        onClick = { performHaptic(); onQuickMediaToggle() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_media")
                    )
                    QuickControlTile(
                        title = "সকাল আপডেট",
                        icon = Icons.Filled.WbSunny,
                        accent = MangoAmber,
                        active = false,
                        onClick = { performHaptic(); onQuickMorningBrief() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_morning")
                    )
                    QuickControlTile(
                        title = "রাতের মোড",
                        icon = Icons.Filled.Bedtime,
                        accent = IndigoPulse,
                        active = false,
                        onClick = { performHaptic(); onQuickNightMode() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_night")
                    )
                    QuickControlTile(
                        title = if (sosActive) "SOS বন্ধ" else "SOS ফ্ল্যাশ",
                        icon = Icons.Filled.Sos,
                        accent = if (sosActive) NeonCoral else ElectricCyan,
                        active = sosActive,
                        onClick = { performHaptic(); onToggleSos() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_sos")
                    )
                }
            }

            // 7. Live Device Telemetry Strip
            item {
                val battStr = if (telemetry.batteryPercent >= 0) {
                    "${FeuDeviceController.toBengaliDigits(telemetry.batteryPercent.toString())}%"
                } else {
                    "—"
                }
                val tempStr = FeuDeviceController.toBengaliDigits(
                    String.format(Locale.US, "%.1f", telemetry.batteryTempC)
                )
                val freeStor = FeuDeviceController.toBengaliDigits(
                    String.format(Locale.US, "%.1f", telemetry.freeStorageGb)
                )
                val freeRam = FeuDeviceController.toBengaliDigits(telemetry.availableRamMb.toString())

                Surface(
                    onClick = {
                        performHaptic()
                        onRefreshTelemetry()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .testTag("device_telemetry_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Memory,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "ফোন হেলথ: $battStr • $tempStr°C • ${telemetry.networkLabelBn}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "ফ্রি স্টোরেজ: $freeStor জিবি • ফ্রি র‍্যাম: $freeRam এমবি (ট্যাপে শুনুন)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_telemetry),
                            tint = MintGlow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickControlTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (active) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .height(82.dp)
            .border(
                1.dp,
                if (active) accent else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(18.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
