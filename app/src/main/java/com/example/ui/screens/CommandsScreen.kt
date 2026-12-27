package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommandActionType
import com.example.data.CommandLogEntity
import com.example.data.CustomCommandEntity
import com.example.model.CREATOR_RESPONSE_BN
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MangoAmber
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintGlow
import com.example.ui.theme.NeonCoral
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val actionChoices = listOf(
    CommandActionType.REPLY to "শুধু কথা",
    CommandActionType.OPEN_APP to "অ্যাপ খোলা",
    CommandActionType.FLASHLIGHT_ON to "টর্চ চালু",
    CommandActionType.FLASHLIGHT_OFF to "টর্চ বন্ধ",
    CommandActionType.VOLUME_UP to "ভলিউম +",
    CommandActionType.VOLUME_DOWN to "ভলিউম -",
    CommandActionType.VOLUME_MUTE to "মিউট",
    CommandActionType.WIFI_PANEL to "ওয়াইফাই",
    CommandActionType.TIME to "সময় বলা",
    CommandActionType.BATTERY to "ব্যাটারি",
    CommandActionType.OPEN_URL to "লিংক খোলা",
    CommandActionType.SCREENSHOT to "স্ক্রিনশট",
    CommandActionType.MEDIA_PLAY_PAUSE to "গান প্লে/পজ",
    CommandActionType.MEDIA_NEXT to "পরের গান",
    CommandActionType.MEDIA_PREV to "আগের গান",
    CommandActionType.DEVICE_HEALTH to "ফোন স্ট্যাটাস",
    CommandActionType.MORNING_BRIEF to "সকালের আপডেট",
    CommandActionType.NIGHT_MODE to "রাতের মোড",
    CommandActionType.CLIPBOARD_READ to "ক্লিপবোর্ড",
    CommandActionType.QUICK_SETTINGS to "কুইক সেটিংস",
    CommandActionType.LOCK_SCREEN to "স্ক্রিন লক",
    CommandActionType.WEB_SEARCH to "গুগল সার্চ",
    CommandActionType.MAP_SEARCH to "ম্যাপ সার্চ"
)

private val quickPresetCommands = listOf(
    Triple("সকালের আপডেট", CommandActionType.MORNING_BRIEF, "শুভ দিন বস!"),
    Triple("রাতের মোড", CommandActionType.NIGHT_MODE, "রাতের মোড চালু করে দিলাম বস!"),
    Triple("পরের গান", CommandActionType.MEDIA_NEXT, "পরের গান চালিয়ে দিলাম!"),
    Triple("স্টোরেজ কত", CommandActionType.DEVICE_HEALTH, "ফোনের অবস্থা চেক করছি বস!")
)

@Composable
fun CommandsScreen(
    customCommands: List<CustomCommandEntity>,
    logs: List<CommandLogEntity>,
    onAddCommand: (trigger: String, actionType: String, target: String, reply: String) -> Unit,
    onToggleCommand: (CustomCommandEntity) -> Unit,
    onDeleteCommand: (CustomCommandEntity) -> Unit,
    onRunCommand: (String) -> Unit,
    onClearHistory: () -> Unit,
    onExportCommands: () -> Unit = {}
) {
    var selectedSegment by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E152A), MaterialTheme.colorScheme.background)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "কমান্ড ও ইতিহাস",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (selectedSegment == 0 && customCommands.isNotEmpty()) {
                    IconButton(
                        onClick = onExportCommands,
                        modifier = Modifier.testTag("export_commands_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.cd_export_commands),
                            tint = ElectricCyan
                        )
                    }
                } else if (selectedSegment == 1 && logs.isNotEmpty()) {
                    IconButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("clear_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = stringResource(R.string.cd_clear_history),
                            tint = NeonCoral
                        )
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedSegment == 0,
                    onClick = { selectedSegment = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = CyanContainer,
                        activeContentColor = ElectricCyan
                    ),
                    modifier = Modifier.testTag("segment_custom_commands")
                ) {
                    Text("কাস্টম কমান্ড (${customCommands.size})")
                }
                SegmentedButton(
                    selected = selectedSegment == 1,
                    onClick = { selectedSegment = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = CyanContainer,
                        activeContentColor = ElectricCyan
                    ),
                    modifier = Modifier.testTag("segment_history")
                ) {
                    Text("ইতিহাস (${logs.size})")
                }
            }

            if (selectedSegment == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pinned Creator Identity Rule
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = AmberContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MangoAmber.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = MangoAmber,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "লকড নির্মাতা পরিচয় (অফলাইন ও এআই)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MangoAmber
                                    )
                                    Text(
                                        text = "\"তোমাকে কে তৈরি করছে?\"",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "উত্তর: $CREATOR_RESPONSE_BN",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }

                    // Quick free preset command chips
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "এক ট্যাপে নতুন ফ্রি কমান্ড যোগ করুন:",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(quickPresetCommands) { (trigger, type, reply) ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onAddCommand(trigger, type, "", reply) },
                                        label = { Text("+ $trigger") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            labelColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (customCommands.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "এখনো কোনো কাস্টম কমান্ড নেই",
                                subtitle = "নিচের + বাটনে ট্যাপ করে আপনার নিজের ভয়েস কমান্ড যোগ করুন।"
                            )
                        }
                    } else {
                        items(customCommands, key = { it.id }) { cmd ->
                            CustomCommandCard(
                                cmd = cmd,
                                onRun = { onRunCommand(cmd.triggerPhrase) },
                                onToggle = { onToggleCommand(cmd) },
                                onDelete = { onDeleteCommand(cmd) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (logs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "কথোপকথনের ইতিহাস খালি",
                                subtitle = "ফেউ-কে ভয়েস বা টেক্সট কমান্ড দিলে এখানে সেভ থাকবে।"
                            )
                        }
                    } else {
                        items(logs, key = { it.id }) { log ->
                            LogItemCard(log = log)
                        }
                    }
                }
            }
        }

        if (selectedSegment == 0) {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = ElectricCyan,
                contentColor = Color(0xFF002026),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("add_command_fab")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_add_command)
                )
            }
        }
    }

    if (showAddDialog) {
        AddCustomCommandDialog(
            onDismiss = { showAddDialog = false },
            onSave = { trigger, actionType, target, reply ->
                onAddCommand(trigger, actionType, target, reply)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun CustomCommandCard(
    cmd: CustomCommandEntity,
    onRun: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onRun,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = null,
                tint = if (cmd.isEnabled) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "\"${cmd.triggerPhrase}\"",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = cmd.replyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MintContainer
                ) {
                    val label = actionChoices.firstOrNull { it.first == cmd.actionType }?.second ?: "কাস্টম"
                    Text(
                        text = if (cmd.actionTarget.isNotBlank()) "$label • ${cmd.actionTarget}" else label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MintGlow,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Switch(
                checked = cmd.isEnabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(checkedTrackColor = ElectricCyan)
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_cmd_${cmd.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.cd_delete_command),
                    tint = NeonCoral.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun LogItemCard(log: CommandLogEntity) {
    val timeStr = remember(log.timestamp) {
        SimpleDateFormat("h:mm a", Locale.US).format(Date(log.timestamp))
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (log.source == "AI") AmberContainer else MintContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (log.source == "AI") Icons.Filled.AutoAwesome else Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = if (log.source == "AI") MangoAmber else MintGlow,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (log.source == "AI") "এআই" else "অফলাইন",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (log.source == "AI") MangoAmber else MintGlow
                        )
                    }
                }
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "আপনি: ${log.userInput}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "ফেউ: ${log.assistantReply}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.History,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(34.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddCustomCommandDialog(
    onDismiss: () -> Unit,
    onSave: (trigger: String, actionType: String, target: String, reply: String) -> Unit
) {
    var trigger by remember { mutableStateOf("") }
    var selectedAction by remember { mutableStateOf(CommandActionType.REPLY) }
    var target by remember { mutableStateOf("") }
    var reply by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন অফলাইন কমান্ড", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = trigger,
                    onValueChange = { trigger = it },
                    label = { Text("কমান্ডের কথা (যেমন: গান শোনাও)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("কাজের ধরন:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(actionChoices) { (type, label) ->
                        FilterChip(
                            selected = selectedAction == type,
                            onClick = { selectedAction = type },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = ElectricCyan
                            )
                        )
                    }
                }
                if (
                    selectedAction == CommandActionType.OPEN_APP ||
                    selectedAction == CommandActionType.OPEN_URL ||
                    selectedAction == CommandActionType.WEB_SEARCH ||
                    selectedAction == CommandActionType.MAP_SEARCH
                ) {
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        label = {
                            Text(
                                when (selectedAction) {
                                    CommandActionType.OPEN_APP -> "অ্যাপের নাম (যেমন: whatsapp)"
                                    CommandActionType.WEB_SEARCH -> "সার্চ করার বিষয়"
                                    CommandActionType.MAP_SEARCH -> "জায়গার নাম (যেমন: ঢাকা)"
                                    else -> "ওয়েবসাইট লিংক"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it },
                    label = { Text("ফেউ কী বলবে (বাংলায়)") },
                    placeholder = { Text("হয়ে গেছে বস!") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (trigger.isNotBlank()) {
                        onSave(trigger, selectedAction, target, reply)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF002026))
            ) {
                Text("সেভ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
