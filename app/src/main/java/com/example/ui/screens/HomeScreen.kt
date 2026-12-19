package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ListeningState
import com.example.ui.VoiceBossUiState
import com.example.ui.theme.BossAmber
import com.example.ui.theme.BossAmberContainer
import com.example.ui.theme.BossCoral
import com.example.ui.theme.BossEmerald
import com.example.ui.theme.BossEmeraldContainer
import com.example.ui.theme.BossEmeraldDeep
import com.example.ui.theme.BossSky
import com.example.ui.theme.BossSkyContainer
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated

private val QuickCommandSamples = listOf(
    "WhatsApp kholo",
    "YouTube kholo",
    "TikTok kholo",
    "Rehan ko Call karo",
    "Ammi ko WhatsApp Call karo",
    "Rehan ko WhatsApp par message karo, aaj me nahi aaunga"
)

@Composable
fun HomeScreen(
    uiState: VoiceBossUiState,
    onMicClick: () -> Unit,
    onToggleAlwaysListening: (Boolean) -> Unit,
    onOpenSetup: () -> Unit,
    onRunSampleCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val scrollState = rememberScrollState()

    val glowColor by animateColorAsState(
        targetValue = when (uiState.listeningState) {
            ListeningState.ACTIVE_COMMAND -> BossEmerald
            ListeningState.STANDBY_WAKE_WORD -> BossSky
            ListeningState.PROCESSING -> BossAmber
            ListeningState.IDLE -> SlateOutline
        },
        animationSpec = spring(),
        label = "glowColor"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.16f),
                        MaterialTheme.colorScheme.background
                    ),
                    radius = 900f
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_voice_boss_mark),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = uiState.selectedLanguage.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    }
                }

                StatusPill(state = uiState.listeningState)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Compact one-time Setup Banner (only if permissions incomplete)
            if (!uiState.permissions.allGranted) {
                SetupBannerCard(
                    grantedCount = uiState.permissions.grantedCount,
                    totalCount = uiState.permissions.totalCount,
                    onClick = onOpenSetup
                )
                Spacer(modifier = Modifier.height(20.dp))
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Centerpiece Huge Pulsing Mic Orb
            VoiceBossMicOrb(
                listeningState = uiState.listeningState,
                rmsLevel = uiState.rmsLevel,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMicClick()
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = when (uiState.listeningState) {
                    ListeningState.ACTIVE_COMMAND -> stringResource(R.string.hint_speak_command)
                    ListeningState.STANDBY_WAKE_WORD -> stringResource(R.string.hint_say_wake_word)
                    ListeningState.PROCESSING -> stringResource(R.string.status_processing)
                    ListeningState.IDLE -> stringResource(R.string.hint_tap_mic)
                },
                style = MaterialTheme.typography.titleSmall,
                color = when (uiState.listeningState) {
                    ListeningState.ACTIVE_COMMAND -> BossEmerald
                    ListeningState.STANDBY_WAKE_WORD -> BossSky
                    ListeningState.PROCESSING -> BossAmber
                    ListeningState.IDLE -> InkSecondary
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // "Aap ne bola" Card
            ResultCard(
                label = stringResource(R.string.label_you_said),
                content = uiState.lastTranscript.ifBlank { stringResource(R.string.label_empty_said) },
                isEmpty = uiState.lastTranscript.isBlank(),
                accentColor = BossSky,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = BossSky,
                        modifier = Modifier.size(20.dp)
                    )
                },
                modifier = Modifier.testTag("you_said_card")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // "Voice Boss ne kiya" Card
            val actionAccent = when (uiState.lastActionSuccess) {
                true -> BossEmerald
                false -> BossCoral
                null -> InkMuted
            }
            ResultCard(
                label = stringResource(R.string.label_boss_did),
                content = uiState.lastActionText.ifBlank { stringResource(R.string.label_empty_action) },
                isEmpty = uiState.lastActionText.isBlank(),
                accentColor = actionAccent,
                icon = {
                    Icon(
                        imageVector = when (uiState.lastActionSuccess) {
                            true -> Icons.Rounded.CheckCircle
                            false -> Icons.Rounded.ErrorOutline
                            null -> Icons.AutoMirrored.Rounded.Send
                        },
                        contentDescription = null,
                        tint = actionAccent,
                        modifier = Modifier.size(20.dp)
                    )
                },
                modifier = Modifier.testTag("boss_action_card")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Always Listening Control Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = SlateSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (uiState.alwaysListeningEnabled) BossSky.copy(alpha = 0.45f) else SlateOutline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("always_listening_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (uiState.alwaysListeningEnabled) BossSkyContainer else SlateSurfaceElevated
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Hearing,
                                contentDescription = null,
                                tint = if (uiState.alwaysListeningEnabled) BossSky else InkSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.label_always_listening),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.label_always_listening_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = uiState.alwaysListeningEnabled,
                        onCheckedChange = onToggleAlwaysListening,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.background,
                            checkedTrackColor = BossSky,
                            uncheckedThumbColor = InkSecondary,
                            uncheckedTrackColor = SlateSurfaceElevated
                        ),
                        modifier = Modifier.testTag("always_listening_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quick Try Commands Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = BossEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.setup_demo_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickCommandSamples.forEachIndexed { index, sample ->
                    AssistChip(
                        onClick = { onRunSampleCommand(sample) },
                        label = {
                            Text(
                                text = sample,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = SlateSurfaceElevated,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.testTag("quick_cmd_$index")
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatusPill(state: ListeningState) {
    val (labelRes, dotColor, bgColor) = when (state) {
        ListeningState.ACTIVE_COMMAND -> Triple(R.string.status_listening, BossEmerald, BossEmeraldContainer)
        ListeningState.STANDBY_WAKE_WORD -> Triple(R.string.status_standby, BossSky, BossSkyContainer)
        ListeningState.PROCESSING -> Triple(R.string.status_processing, BossAmber, BossAmberContainer)
        ListeningState.IDLE -> Triple(R.string.status_idle, InkMuted, SlateSurfaceElevated)
    }

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.4f)),
        modifier = Modifier.testTag("status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelMedium,
                color = dotColor
            )
        }
    }
}

@Composable
private fun SetupBannerCard(
    grantedCount: Int,
    totalCount: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = BossAmberContainer,
        border = BorderStroke(1.dp, BossAmber.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("setup_banner_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(BossAmber.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = BossAmber,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.setup_banner_title) + " ($grantedCount/$totalCount)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.setup_banner_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = stringResource(R.string.cd_open_setup),
                tint = BossAmber,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun VoiceBossMicOrb(
    listeningState: ListeningState,
    rmsLevel: Float,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "micPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (listeningState) {
                    ListeningState.ACTIVE_COMMAND -> 1250
                    ListeningState.STANDBY_WAKE_WORD -> 2600
                    ListeningState.PROCESSING -> 950
                    ListeningState.IDLE -> 3400
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    val ringColor = when (listeningState) {
        ListeningState.ACTIVE_COMMAND -> BossEmerald
        ListeningState.STANDBY_WAKE_WORD -> BossSky
        ListeningState.PROCESSING -> BossAmber
        ListeningState.IDLE -> SlateOutline
    }

    val coreBrush = when (listeningState) {
        ListeningState.ACTIVE_COMMAND -> Brush.linearGradient(listOf(BossEmerald, BossEmeraldDeep))
        ListeningState.STANDBY_WAKE_WORD -> Brush.linearGradient(listOf(BossSky, Color(0xFF0284C7)))
        ListeningState.PROCESSING -> Brush.linearGradient(listOf(BossAmber, Color(0xFFD97706)))
        ListeningState.IDLE -> Brush.linearGradient(listOf(SlateSurfaceElevated, SlateSurface))
    }

    val iconTint = when (listeningState) {
        ListeningState.IDLE -> InkSecondary
        else -> MaterialTheme.colorScheme.background
    }

    val micCd = stringResource(R.string.cd_mic_button)
    val dynamicBoost = if (listeningState == ListeningState.ACTIVE_COMMAND) rmsLevel * 0.14f else 0f

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(240.dp)
    ) {
        // Animated Concentric Wave Rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2f
            val baseR = maxR * 0.62f

            if (listeningState != ListeningState.IDLE) {
                val r1 = baseR + (maxR - baseR) * pulse
                val a1 = (1f - pulse) * if (listeningState == ListeningState.ACTIVE_COMMAND) 0.55f else 0.30f
                drawCircle(
                    color = ringColor.copy(alpha = a1),
                    radius = r1,
                    style = Stroke(width = 3.dp.toPx())
                )

                val delayedPulse = (pulse + 0.5f) % 1f
                val r2 = baseR + (maxR - baseR) * delayedPulse
                val a2 = (1f - delayedPulse) * if (listeningState == ListeningState.ACTIVE_COMMAND) 0.42f else 0.22f
                drawCircle(
                    color = ringColor.copy(alpha = a2),
                    radius = r2,
                    style = Stroke(width = 2.dp.toPx())
                )
            } else {
                drawCircle(
                    color = SlateOutline.copy(alpha = 0.55f),
                    radius = baseR + 14.dp.toPx(),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Soft inner halo
            drawCircle(
                color = ringColor.copy(alpha = if (listeningState == ListeningState.ACTIVE_COMMAND) 0.20f else 0.10f),
                radius = baseR + (maxR * 0.12f * rmsLevel)
            )
        }

        // Giant Touchable Mic Button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(148.dp)
                .scale(1f + dynamicBoost)
                .clip(CircleShape)
                .background(coreBrush)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .semantics { contentDescription = micCd }
                .testTag("mic_main_button")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = when (listeningState) {
                        ListeningState.ACTIVE_COMMAND -> Icons.Rounded.GraphicEq
                        ListeningState.IDLE -> Icons.Rounded.MicOff
                        else -> Icons.Rounded.Mic
                    },
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when (listeningState) {
                        ListeningState.ACTIVE_COMMAND -> "BOLIYE"
                        ListeningState.STANDBY_WAKE_WORD -> "READY"
                        ListeningState.PROCESSING -> "WAIT"
                        ListeningState.IDLE -> "TAP MIC"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = iconTint
                )
            }
        }
    }
}

@Composable
private fun ResultCard(
    label: String,
    content: String,
    isEmpty: Boolean,
    accentColor: Color,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = SlateSurface,
        border = BorderStroke(1.dp, if (isEmpty) SlateOutline else accentColor.copy(alpha = 0.42f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isEmpty) InkMuted else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
