package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FeuSettings
import com.example.model.DeviceTelemetry
import com.example.model.PermissionStatus
import com.example.model.TtsVoiceOption
import com.example.system.FeuDeviceController
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MangoAmber
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintGlow

@Composable
fun SettingsScreen(
    settings: FeuSettings,
    permissions: PermissionStatus,
    telemetry: DeviceTelemetry = DeviceTelemetry(),
    sosActive: Boolean = false,
    bengaliVoices: List<TtsVoiceOption>,
    selectedVoiceLabel: String,
    overlayRunning: Boolean,
    isWakeActive: Boolean,
    onRequestMicPermission: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenOfflineVoicePack: () -> Unit,
    onUpdateSettings: ((FeuSettings) -> FeuSettings) -> Unit,
    onTestVoice: () -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onToggleSos: () -> Unit = {},
    onRefreshTelemetry: () -> Unit = {},
    onExportCommands: () -> Unit = {}
) {
    var wakeWordInput by remember(settings.wakeWord) { mutableStateOf(settings.wakeWord) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E152A), MaterialTheme.colorScheme.background)
                )
            ),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Text(
                    text = "সেটিংস ও ফোন অনুমতি",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "ভয়েস, বাংলা পুরুষ কণ্ঠস্বর ও ফুল ফোন কন্ট্রোল কনফিগার করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Handsome Bengali Male Voice Card
        item {
            SettingsCard(title = "বাংলা পুরুষ কণ্ঠস্বর (শুধু বাংলা)", icon = Icons.Filled.RecordVoiceOver) {
                Text(
                    text = "বর্তমান কণ্ঠ: $selectedVoiceLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "কণ্ঠের গভীরতা (Pitch): ${FeuDeviceController.toBengaliDigits((settings.voicePitch * 100).toInt().toString())}% (কম হলে গভীর পুরুষালি)",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = settings.voicePitch,
                    onValueChange = { valP -> onUpdateSettings { it.copy(voicePitch = valP) } },
                    valueRange = 0.65f..1.20f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan
                    ),
                    modifier = Modifier.testTag("pitch_slider")
                )

                Text(
                    text = "কথার গতি (Speed): ${FeuDeviceController.toBengaliDigits((settings.voiceRate * 100).toInt().toString())}%",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = settings.voiceRate,
                    onValueChange = { valR -> onUpdateSettings { it.copy(voiceRate = valR) } },
                    valueRange = 0.70f..1.30f,
                    colors = SliderDefaults.colors(
                        thumbColor = MintGlow,
                        activeTrackColor = MintGlow
                    ),
                    modifier = Modifier.testTag("rate_slider")
                )

                if (bengaliVoices.isNotEmpty()) {
                    Text(
                        text = "ইনস্টল করা বাংলা কণ্ঠ বেছে নিন:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(bengaliVoices) { voice ->
                            FilterChip(
                                selected = settings.preferredVoiceName == voice.name,
                                onClick = {
                                    onUpdateSettings { it.copy(preferredVoiceName = voice.name) }
                                },
                                label = { Text(voice.displayLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanContainer,
                                    selectedLabelColor = ElectricCyan
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Button(
                    onClick = onTestVoice,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color(0xFF002026)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_voice_button")
                ) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("হ্যান্ডসাম পুরুষ কণ্ঠ টেস্ট করুন")
                }
            }
        }

        // 2. Wake Word & Offline Mode Card
        item {
            SettingsCard(title = "কাস্টম ওয়েক ওয়ার্ড ও অফলাইন মোড", icon = Icons.Filled.Mic) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = wakeWordInput,
                        onValueChange = { wakeWordInput = it },
                        label = { Text("প্রধান ওয়েক ওয়ার্ড") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onUpdateSettings { it.copy(wakeWord = wakeWordInput.ifBlank { "ফেউ" }) } },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintGlow,
                            contentColor = Color(0xFF002418)
                        )
                    ) {
                        Text("সেভ")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                ToggleRow(
                    title = "সর্বদা ওয়েক ওয়ার্ড শোনো",
                    subtitle = "ব্যাকগ্রাউন্ডে \"${settings.wakeWord}\" বললেই জেগে উঠবে",
                    checked = isWakeActive,
                    onCheckedChange = onToggleWakeWord
                )
                ToggleRow(
                    title = "অফলাইন স্পিচ অগ্রাধিকার",
                    subtitle = "ইন্টারনেট ছাড়াই বাংলা ভয়েস কমান্ড শনাক্ত করবে",
                    checked = settings.offlinePreferMode,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(offlinePreferMode = checked) } }
                )
                ToggleRow(
                    title = "উত্তর মুখে পড়ে শোনাও",
                    subtitle = "প্রতিটি কমান্ডের পর বাংলা পুরুষ কণ্ঠে বলবে",
                    checked = settings.autoSpeakReplies,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(autoSpeakReplies = checked) } }
                )
                ToggleRow(
                    title = "হ্যাপটিক ভাইব্রেশন",
                    subtitle = "বাটন ও ভয়েস অ্যাকশনে হালকা কম্পন দিবে",
                    checked = settings.hapticEnabled,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(hapticEnabled = checked) } }
                )
            }
        }

        // 3. Overlay & Playful Character Behavior Card
        item {
            SettingsCard(title = "স্ক্রিন ক্যারেক্টার ও দুষ্টুমি", icon = Icons.Filled.Layers) {
                ToggleRow(
                    title = "সব অ্যাপের ওপর ফেউ দেখাও (Overlay)",
                    subtitle = "ফোন স্ক্রিনের ওপর হাঁটবে, উঁকি দেবে ও ঘুমাবে",
                    checked = overlayRunning,
                    onCheckedChange = onToggleOverlay
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "ফাইজলামি ও দুষ্টুমির মাত্রা:",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val levels = listOf(1 to "শান্ত", 2 to "মাঝারি", 3 to "বেশি দুষ্টু")
                    levels.forEachIndexed { idx, (value, label) ->
                        SegmentedButton(
                            selected = settings.playfulFrequency == value,
                            onClick = { onUpdateSettings { it.copy(playfulFrequency = value) } },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = AmberContainer,
                                activeContentColor = MangoAmber
                            )
                        ) {
                            Text(label)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "ক্যারেক্টারের সাইজ: ${FeuDeviceController.toBengaliDigits(settings.overlaySizeDp.toString())} dp",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = settings.overlaySizeDp.toFloat(),
                    onValueChange = { sz -> onUpdateSettings { it.copy(overlaySizeDp = sz.toInt()) } },
                    valueRange = 68f..132f
                )

                Text(
                    text = "নিষ্ক্রিয় থাকলে ঘুম: ${FeuDeviceController.toBengaliDigits(settings.idleSleepSeconds.toString())} সেকেন্ড",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = settings.idleSleepSeconds.toFloat(),
                    onValueChange = { sec -> onUpdateSettings { it.copy(idleSleepSeconds = sec.toInt()) } },
                    valueRange = 8f..60f
                )
            }
        }

        // 4. Permissions Hub Card
        item {
            SettingsCard(title = "ফোন এক্সেস ও অনুমতি হাব", icon = Icons.Filled.AccessibilityNew) {
                PermissionRow(
                    title = "মাইক্রোফোন অনুমতি",
                    subtitle = "ভয়েস কমান্ড ও ওয়েক ওয়ার্ড শোনার জন্য",
                    granted = permissions.micGranted,
                    icon = Icons.Filled.Mic,
                    onClick = onRequestMicPermission
                )
                PermissionRow(
                    title = "অন্যান্য অ্যাপের ওপর ডিসপ্লে",
                    subtitle = "সব অ্যাপের ওপর ফেউ-কে হাঁটানোর জন্য",
                    granted = permissions.overlayGranted,
                    icon = Icons.Filled.Layers,
                    onClick = onOpenOverlaySettings
                )
                PermissionRow(
                    title = "অ্যাক্সেসিবিলিটি ফুল কন্ট্রোল",
                    subtitle = "ব্যাক, হোম, স্ক্রল, নোটিফিকেশন ও স্ক্রিনশট",
                    granted = permissions.accessibilityEnabled,
                    icon = Icons.Filled.AccessibilityNew,
                    onClick = onOpenAccessibilitySettings
                )
                PermissionRow(
                    title = "ব্রাইটনেস ও সিস্টেম সেটিংস",
                    subtitle = "ভয়েস দিয়ে আলো বাড়াতে বা কমাতে",
                    granted = permissions.writeSettingsGranted,
                    icon = Icons.Filled.BrightnessHigh,
                    onClick = onOpenWriteSettings
                )
                PermissionRow(
                    title = "অফলাইন বাংলা ভয়েস প্যাক",
                    subtitle = "Google TTS/Speech সেটিংস থেকে বাংলা ডাউনলোড করুন",
                    granted = bengaliVoices.any { it.isOffline },
                    icon = Icons.Filled.DownloadForOffline,
                    onClick = onOpenOfflineVoicePack
                )
            }
        }

        // 5. Free Utilities, Diagnostics & Command Backup Card
        item {
            SettingsCard(title = "ফোন ডায়াগনস্টিক ও ফ্রি টুলস", icon = Icons.Filled.Memory) {
                val battStr = if (telemetry.batteryPercent >= 0) {
                    "${FeuDeviceController.toBengaliDigits(telemetry.batteryPercent.toString())}%"
                } else {
                    "—"
                }
                val tempStr = FeuDeviceController.toBengaliDigits(
                    String.format(java.util.Locale.US, "%.1f", telemetry.batteryTempC)
                )
                val storStr = FeuDeviceController.toBengaliDigits(
                    String.format(java.util.Locale.US, "%.1f", telemetry.freeStorageGb)
                )
                val ramStr = FeuDeviceController.toBengaliDigits(telemetry.availableRamMb.toString())

                Text(
                    text = "ব্যাটারি: $battStr ($tempStr°C) • ফ্রি স্টোরেজ: $storStr জিবি • ফ্রি র‍্যাম: $ramStr এমবি • ${telemetry.networkLabelBn}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRefreshTelemetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanContainer,
                            contentColor = ElectricCyan
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("রিফ্রেশ")
                    }
                    Button(
                        onClick = onToggleSos,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (sosActive) MangoAmber else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (sosActive) Color(0xFF281800) else MangoAmber
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.FlashlightOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (sosActive) "SOS বন্ধ" else "SOS ফ্ল্যাশ")
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onExportCommands,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MintContainer,
                        contentColor = MintGlow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_export_commands")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("কাস্টম কমান্ড ব্যাকআপ শেয়ার করুন (ফ্রি)")
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "সব ফিচার সম্পূর্ণ ফ্রি: মাল্টি-টার্ন এআই মোড, বাংলা অফলাইন ক্যালকুলেটর, মিডিয়া প্লে/পজ, ক্লিপবোর্ড পড়া, ম্যাপ/গুগল সার্চ, সকালের আপডেট, রাতের মোড, ও স্ক্রিন লক।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(4.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = ElectricCyan)
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (granted) MintGlow else MangoAmber, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (granted) MintContainer else AmberContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = if (granted) MintGlow else MangoAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (granted) "চালু" else "দিন",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (granted) MintGlow else MangoAmber
                    )
                }
            }
        }
    }
}
