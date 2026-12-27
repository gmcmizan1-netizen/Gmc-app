package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FeuBehavior
import com.example.model.VoiceState
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IndigoPulse
import com.example.ui.theme.MangoAmber
import com.example.ui.theme.MintGlow
import com.example.ui.theme.NeonCoral
import kotlin.math.sin

@Composable
fun FeuAnimatedCharacter(
    behavior: FeuBehavior,
    facingRight: Boolean,
    characterHeight: Dp = 156.dp,
    expressionEmoji: String? = null,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "feu_anim")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val fastPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fastPhase"
    )
    val sleepDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = -18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sleepDrift"
    )

    val bobY = when (behavior) {
        FeuBehavior.WALKING -> -kotlin.math.abs(sin(fastPhase.toDouble()).toFloat()) * 14f
        FeuBehavior.TALKING -> -kotlin.math.abs(sin(fastPhase.toDouble()).toFloat()) * 9f
        FeuBehavior.REACTING -> -kotlin.math.abs(sin(fastPhase.toDouble()).toFloat()) * 18f
        FeuBehavior.FUNNY_FACE -> sin(fastPhase.toDouble()).toFloat() * 10f
        FeuBehavior.SLEEPING -> sin(phase.toDouble()).toFloat() * 4f
        else -> sin(phase.toDouble()).toFloat() * 6f
    }

    val tiltDeg = when (behavior) {
        FeuBehavior.WALKING -> sin(fastPhase.toDouble()).toFloat() * 7f
        FeuBehavior.PEEKING -> if (facingRight) 16f else -16f
        FeuBehavior.FUNNY_FACE -> sin(fastPhase.toDouble()).toFloat() * 12f
        FeuBehavior.SLEEPING -> -14f
        FeuBehavior.REACTING -> sin(fastPhase.toDouble()).toFloat() * 9f
        else -> 0f
    }

    val scaleXDir = if (facingRight) 1f else -1f
    val talkPulse = if (behavior == FeuBehavior.TALKING) {
        1f + (sin(fastPhase.toDouble()).toFloat() * 0.045f)
    } else if (behavior == FeuBehavior.REACTING) {
        1.07f
    } else {
        1f
    }

    val haloColor = when (behavior) {
        FeuBehavior.LISTENING -> ElectricCyan
        FeuBehavior.TALKING -> MintGlow
        FeuBehavior.FUNNY_FACE, FeuBehavior.REACTING -> MangoAmber
        FeuBehavior.SLEEPING -> IndigoPulse
        else -> ElectricCyan
    }

    Box(
        modifier = modifier
            .testTag("feu_character_box")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Subtle glow shadow under feet
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(width = characterHeight * 0.56f, height = 22.dp)
        ) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(haloColor.copy(alpha = 0.45f), Color.Transparent)
                ),
                topLeft = Offset.Zero,
                size = size
            )
        }

        // Actual user caricature image
        Image(
            painter = painterResource(id = R.drawable.feu_character),
            contentDescription = stringResource(R.string.cd_feu_character),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .height(characterHeight)
                .alpha(if (behavior == FeuBehavior.SLEEPING) 0.72f else 1f)
                .graphicsLayer {
                    translationY = bobY
                    rotationZ = tiltDeg
                    scaleX = scaleXDir * talkPulse
                    scaleY = talkPulse
                }
        )

        // Sleep floating Zzz indicator
        AnimatedVisibility(
            visible = behavior == FeuBehavior.SLEEPING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 8.dp, y = sleepDrift.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                shape = CircleShape,
                modifier = Modifier.border(1.dp, IndigoPulse.copy(alpha = 0.7f), CircleShape)
            ) {
                Text(
                    text = "Zzz",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Mischievous reaction badge / emoji
        AnimatedVisibility(
            visible = expressionEmoji != null && behavior != FeuBehavior.SLEEPING,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 12.dp, y = (-6).dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.border(1.dp, MangoAmber.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
            ) {
                Text(
                    text = expressionEmoji.orEmpty(),
                    fontSize = 18.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Talking mini equalizer pill beside head
        AnimatedVisibility(
            visible = behavior == FeuBehavior.TALKING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-10).dp, y = 12.dp)
        ) {
            MiniWaveformBars(color = MintGlow, active = true)
        }
    }
}

@Composable
fun AlexaVoiceRingButton(
    voiceState: VoiceState,
    audioLevel: Float,
    wakeActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "alexa_ring")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (voiceState == VoiceState.ACTIVE_LISTENING) 1400 else 3600,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val ringColors = when (voiceState) {
        VoiceState.ACTIVE_LISTENING -> listOf(ElectricCyan, MintGlow, IndigoPulse, ElectricCyan)
        VoiceState.SPEAKING -> listOf(MintGlow, ElectricCyan, MangoAmber, MintGlow)
        VoiceState.PROCESSING -> listOf(MangoAmber, IndigoPulse, ElectricCyan, MangoAmber)
        VoiceState.WAKE_LISTENING -> listOf(ElectricCyan.copy(alpha = 0.85f), IndigoPulse.copy(alpha = 0.7f), ElectricCyan.copy(alpha = 0.85f))
        VoiceState.IDLE -> if (wakeActive) listOf(ElectricCyan, IndigoPulse, ElectricCyan) else listOf(Color(0xFF33415C), Color(0xFF1E2942), Color(0xFF33415C))
    }

    val dynamicScale = when (voiceState) {
        VoiceState.ACTIVE_LISTENING -> 1f + (audioLevel * 0.14f) + ((pulse - 1f) * 0.4f)
        VoiceState.SPEAKING -> pulse
        else -> 1f
    }

    Box(
        modifier = modifier
            .size(92.dp)
            .testTag("voice_orb_button")
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(90.dp)
                .graphicsLayer {
                    scaleX = dynamicScale
                    scaleY = dynamicScale
                    rotationZ = spin
                }
        ) {
            val strokePx = if (voiceState == VoiceState.ACTIVE_LISTENING || voiceState == VoiceState.SPEAKING) 7.dp.toPx() else 4.dp.toPx()
            drawArc(
                brush = Brush.sweepGradient(ringColors),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(strokePx / 2, strokePx / 2),
                size = Size(size.width - strokePx, size.height - strokePx),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = when (voiceState) {
                            VoiceState.ACTIVE_LISTENING -> listOf(ElectricCyan.copy(alpha = 0.35f), Color(0xFF0A1F2C))
                            VoiceState.SPEAKING -> listOf(MintGlow.copy(alpha = 0.35f), Color(0xFF09241B))
                            VoiceState.PROCESSING -> listOf(MangoAmber.copy(alpha = 0.32f), Color(0xFF2B1D06))
                            else -> listOf(Color(0xFF1F2B47), Color(0xFF0F1526))
                        }
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            when (voiceState) {
                VoiceState.ACTIVE_LISTENING -> MiniWaveformBars(color = ElectricCyan, active = true)
                VoiceState.SPEAKING -> MiniWaveformBars(color = MintGlow, active = true)
                VoiceState.PROCESSING -> MiniWaveformBars(color = MangoAmber, active = true)
                else -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "ফেউ",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (wakeActive) ElectricCyan else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (wakeActive) "শুনছে" else "বলুন",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (wakeActive) MintGlow else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MiniWaveformBars(
    color: Color,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "wave_bars")
    val anim by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave"
    )

    Canvas(modifier = modifier.size(width = 30.dp, height = 22.dp)) {
        val bars = 4
        val barWidth = size.width / (bars * 2f - 1f)
        for (i in 0 until bars) {
            val factor = if (active) {
                0.3f + 0.7f * kotlin.math.abs(sin(anim + i * 1.15f).toFloat())
            } else {
                0.28f
            }
            val barH = size.height * factor
            val x = i * barWidth * 2f
            val y = (size.height - barH) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun FeuSpeechBubble(
    text: String,
    sourceBadge: String,
    modifier: Modifier = Modifier,
    onCopy: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 6.dp,
        modifier = modifier
            .widthIn(max = 330.dp)
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(ElectricCyan.copy(alpha = 0.75f), IndigoPulse.copy(alpha = 0.6f))
                ),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.widthIn(min = 210.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when (sourceBadge) {
                                    "AI" -> MangoAmber
                                    "OFFLINE" -> MintGlow
                                    else -> ElectricCyan
                                }
                            )
                    )
                    Text(
                        text = when (sourceBadge) {
                            "AI" -> "ফেউ এআই • বাংলা পুরুষ কণ্ঠ"
                            "OFFLINE" -> "অফলাইন কন্ট্রোল • ফেউ"
                            else -> "ফেউ বলছে"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onCopy != null || onShare != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onCopy != null) {
                            IconButton(
                                onClick = onCopy,
                                modifier = Modifier.testTag("copy_reply_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_reply),
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (onShare != null) {
                            IconButton(
                                onClick = onShare,
                                modifier = Modifier.testTag("share_reply_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = stringResource(R.string.cd_share_reply),
                                    tint = MintGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Start,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    }
}
