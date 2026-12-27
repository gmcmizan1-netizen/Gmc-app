package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FeuBehavior
import com.example.model.InstalledAppItem
import com.example.ui.components.FeuAnimatedCharacter
import com.example.ui.components.FeuSpeechBubble
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IndigoPulse
import com.example.ui.theme.MangoAmber
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintGlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun StageScreen(
    installedApps: List<InstalledAppItem>,
    behavior: FeuBehavior,
    replyText: String,
    expressionEmoji: String?,
    enteringAppPackage: String?,
    overlayRunning: Boolean,
    onTriggerBehavior: (FeuBehavior, String?, String?) -> Unit,
    onFeuTap: () -> Unit,
    onAppLaunch: (InstalledAppItem) -> Unit,
    onToggleOverlay: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val charX = remember { Animatable(80f) }
    val charY = remember { Animatable(120f) }
    val enterScale = remember { Animatable(1f) }
    val enterRotation = remember { Animatable(0f) }

    var facingRight by remember { mutableStateOf(true) }
    var isDragging by remember { mutableStateOf(false) }
    var stageWidthPx by remember { mutableFloatStateOf(900f) }
    var stageHeightPx by remember { mutableFloatStateOf(1200f) }

    val fallbackSampleApps = remember {
        listOf(
            InstalledAppItem("YouTube", "com.google.android.youtube"),
            InstalledAppItem("WhatsApp", "com.whatsapp"),
            InstalledAppItem("Chrome", "com.android.chrome"),
            InstalledAppItem("Camera", "com.android.camera"),
            InstalledAppItem("Settings", "com.android.settings"),
            InstalledAppItem("Clock", "com.google.android.deskclock"),
            InstalledAppItem("Maps", "com.google.android.apps.maps"),
            InstalledAppItem("Play Store", "com.android.vending")
        )
    }
    val displayApps = remember(installedApps) {
        if (installedApps.isNotEmpty()) installedApps.take(12) else fallbackSampleApps
    }

    // Animate Feu entering the launched app!
    LaunchedEffect(enteringAppPackage) {
        if (enteringAppPackage != null) {
            val targetIdx = displayApps.indexOfFirst { it.packageName == enteringAppPackage }
            if (targetIdx >= 0) {
                val col = targetIdx % 4
                val row = targetIdx / 4
                val targetX = ((col + 0.5f) / 4f) * (stageWidthPx - 180f)
                val targetY = (row * 250f) + 60f
                launch { charX.animateTo(targetX, tween(320)) }
                launch { charY.animateTo(targetY, tween(320)) }
            }
            delay(260L)
            launch { enterScale.animateTo(0.08f, tween(360, easing = FastOutSlowInEasing)) }
            launch { enterRotation.animateTo(360f, tween(360)) }
        } else {
            enterScale.snapTo(1f)
            enterRotation.snapTo(0f)
        }
    }

    // Autonomous playful roaming across the stage
    LaunchedEffect(behavior, isDragging, enteringAppPackage) {
        if (isDragging || enteringAppPackage != null) return@LaunchedEffect
        val maxX = (stageWidthPx - with(density) { 112.dp.toPx() }).coerceAtLeast(120f)
        val maxY = (stageHeightPx - with(density) { 180.dp.toPx() }).coerceAtLeast(140f)

        while (true) {
            when (behavior) {
                FeuBehavior.WALKING -> {
                    val nextX = if (charX.value > maxX / 2f) 16f else maxX - 16f
                    facingRight = nextX > charX.value
                    val nextY = Random.nextFloat().coerceIn(0.15f, 0.78f) * maxY
                    launch { charY.animateTo(nextY, tween(2100)) }
                    charX.animateTo(nextX, tween(2300, easing = FastOutSlowInEasing))
                    delay(450L)
                }

                FeuBehavior.PEEKING -> {
                    val peekLeft = Random.nextBoolean()
                    facingRight = peekLeft
                    val edgeX = if (peekLeft) -38f else maxX + 32f
                    val peekY = Random.nextFloat().coerceIn(0.1f, 0.65f) * maxY
                    launch { charY.animateTo(peekY, tween(900)) }
                    charX.animateTo(edgeX, tween(950))
                    delay(2600L)
                }

                FeuBehavior.SLEEPING, FeuBehavior.TALKING -> {
                    delay(1200L)
                }

                else -> {
                    delay(3600L)
                    if (!isDragging) {
                        val destX = Random.nextFloat() * maxX
                        val destY = Random.nextFloat().coerceIn(0.18f, 0.75f) * maxY
                        facingRight = destX > charX.value
                        launch { charY.animateTo(destY, tween(1700)) }
                        charX.animateTo(destX, tween(1900))
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0C1327), MaterialTheme.colorScheme.background)
                )
            )
            .widthIn(max = 600.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Overlay toggle button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ফেউ-এর খেলার মঞ্চ",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "টেনে সরান • অ্যাপে ট্যাপ করলে ভেতরে ঢুকে যাবে",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onToggleOverlay,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (overlayRunning) MintGlow else ElectricCyan,
                    contentColor = Color(0xFF002026)
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("stage_overlay_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Layers,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (overlayRunning) "বন্ধ করুন" else "সব অ্যাপে চালু",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Interactive Playground Box
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(26.dp))
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF101830), Color(0xFF0A0F1F))
                        )
                    )
            ) {
                stageWidthPx = with(density) { maxWidth.toPx() }
                stageHeightPx = with(density) { maxHeight.toPx() }

                // Subtle speech bubble pinned cleanly at top
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                ) {
                    FeuSpeechBubble(
                        text = replyText,
                        sourceBadge = "OFFLINE"
                    )
                }

                // Real Installed App Grid (Feu peeks near & enters these icons!)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(top = 96.dp, start = 14.dp, end = 14.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(displayApps) { index, app ->
                        val isTarget = enteringAppPackage == app.packageName
                        AppStageIcon(
                            app = app,
                            highlighted = isTarget,
                            onClick = { onAppLaunch(app) },
                            modifier = Modifier.testTag("stage_app_$index")
                        )
                    }
                }

                // Roaming, draggable, peeking, laughing, sleeping, app-entering Feu!
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(charX.value.roundToInt(), charY.value.roundToInt())
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = {
                                    isDragging = true
                                },
                                onDragEnd = {
                                    isDragging = false
                                },
                                onDragCancel = {
                                    isDragging = false
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                facingRight = dragAmount.x >= 0
                                val maxX = (stageWidthPx - 140f).coerceAtLeast(100f)
                                val maxY = (stageHeightPx - 200f).coerceAtLeast(100f)
                                scope.launch {
                                    charX.snapTo((charX.value + dragAmount.x).coerceIn(-20f, maxX))
                                    charY.snapTo((charY.value + dragAmount.y).coerceIn(20f, maxY))
                                }
                            }
                        }
                        .graphicsLayer {
                            scaleX = enterScale.value
                            scaleY = enterScale.value
                            rotationZ = enterRotation.value
                        }
                ) {
                    FeuAnimatedCharacter(
                        behavior = behavior,
                        facingRight = facingRight,
                        characterHeight = 128.dp,
                        expressionEmoji = expressionEmoji,
                        onClick = onFeuTap
                    )
                }
            }
        }

        // Playful Action Controls Bar
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                StageActionButton(
                    label = "হাঁটো",
                    icon = Icons.Filled.DirectionsWalk,
                    accent = ElectricCyan,
                    active = behavior == FeuBehavior.WALKING,
                    onClick = {
                        onTriggerBehavior(FeuBehavior.WALKING, "দেখুন বস, এক পাশ থেকে অন্য পাশে হাঁটছি!", "🚶")
                    }
                )
            }
            item {
                StageActionButton(
                    label = "উঁকি দাও",
                    icon = Icons.Filled.Visibility,
                    accent = MintGlow,
                    active = behavior == FeuBehavior.PEEKING,
                    onClick = {
                        onTriggerBehavior(FeuBehavior.PEEKING, "হুহু! অ্যাপের পাশ থেকে উঁকি দিচ্ছি!", "👀")
                    }
                )
            }
            item {
                StageActionButton(
                    label = "মজার মুখ",
                    icon = Icons.Filled.SentimentVerySatisfied,
                    accent = MangoAmber,
                    active = behavior == FeuBehavior.FUNNY_FACE,
                    onClick = {
                        onTriggerBehavior(FeuBehavior.FUNNY_FACE, "হাহাহা! কেমন মজার মুখ করলাম বস?", "😂")
                    }
                )
            }
            item {
                StageActionButton(
                    label = "ফাইজলামি",
                    icon = Icons.Filled.AutoAwesome,
                    accent = MangoAmber,
                    active = behavior == FeuBehavior.REACTING,
                    onClick = {
                        onTriggerBehavior(FeuBehavior.REACTING, "বস, আমি না থাকলে এই স্ক্রিন একদম বোরিং!", "😜")
                    }
                )
            }
            item {
                StageActionButton(
                    label = "ঘুমাও",
                    icon = Icons.Filled.Bedtime,
                    accent = IndigoPulse,
                    active = behavior == FeuBehavior.SLEEPING,
                    onClick = {
                        onTriggerBehavior(FeuBehavior.SLEEPING, "একটু ঝিম মারলাম বস... ডাকলেই জাগবো!", "💤")
                    }
                )
            }
        }
    }
}

@Composable
private fun AppStageIcon(
    app: InstalledAppItem,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(app.icon) { app.icon?.toSafeBitmap(96) }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (highlighted) CyanContainer else Color.Transparent)
            .border(
                width = if (highlighted) 1.5.dp else 0.dp,
                color = if (highlighted) ElectricCyan else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = app.label,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = app.label,
                        tint = ElectricCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StageActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    active: Boolean,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (active) accent.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (active) accent else MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

private fun Drawable.toSafeBitmap(sizePx: Int): Bitmap? {
    return try {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bmp
    } catch (_: Exception) {
        null
    }
}
