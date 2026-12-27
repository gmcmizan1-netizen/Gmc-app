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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FeuSettings
import com.example.model.FeuBehavior
import com.example.model.VoiceState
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

private val quickChips = listOf(
    "কে তৈরি করেছে?",
    "টর্চ জ্বালাও",
    "কয়টা বাজে",
    "ব্যাটারি কত",
    "ইউটিউব খোলো",
    "কৌতুক বলো",
    "উঁকি দাও",
    "মজার মুখ",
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
    selectedVoiceLabel: String,
    onMicClick: () -> Unit,
    onStopSpeak: () -> Unit,
    onFeuTap: () -> Unit,
    onCommandSubmit: (String) -> Unit,
    onToggleTorch: () -> Unit,
    onQuickWifi: () -> Unit,
    onQuickVolumeUp: () -> Unit,
    onQuickBattery: () -> Unit,
    onToggleOverlay: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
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
                                sourceBadge = replySource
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

            // 4. Text Command Input (works in emulator or silent mode)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = "লিখে কমান্ড দিন (যেমন: তোমাকে কে তৈরি করছে?)",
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
                                if (inputText.isNotBlank()) {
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
                            if (inputText.isNotBlank()) {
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
                                imageVector = if (inputText.isNotBlank()) {
                                    Icons.AutoMirrored.Filled.Send
                                } else {
                                    Icons.Filled.Mic
                                },
                                contentDescription = stringResource(
                                    if (inputText.isNotBlank()) R.string.cd_send_command else R.string.cd_mic_button
                                ),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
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

            // 6. Quick Mobile Control Tiles
            item {
                Text(
                    text = "তাৎক্ষণিক ফোন কন্ট্রোল (অফলাইন)",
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
                        onClick = onToggleTorch,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_torch")
                    )
                    QuickControlTile(
                        title = "ওয়াইফাই",
                        icon = Icons.Filled.Wifi,
                        accent = ElectricCyan,
                        active = false,
                        onClick = onQuickWifi,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_wifi")
                    )
                    QuickControlTile(
                        title = "ভলিউম +",
                        icon = Icons.Filled.VolumeUp,
                        accent = MintGlow,
                        active = false,
                        onClick = onQuickVolumeUp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_volume")
                    )
                    QuickControlTile(
                        title = "ব্যাটারি",
                        icon = Icons.Filled.BatteryChargingFull,
                        accent = MangoAmber,
                        active = false,
                        onClick = onQuickBattery,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_battery")
                    )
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
