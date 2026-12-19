package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.RecognitionLanguage
import com.example.ui.VoiceBossUiState
import com.example.ui.theme.BossAmber
import com.example.ui.theme.BossAmberContainer
import com.example.ui.theme.BossEmerald
import com.example.ui.theme.BossEmeraldContainer
import com.example.ui.theme.BossSky
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated

@Composable
fun SetupScreen(
    uiState: VoiceBossUiState,
    onRequestMic: () -> Unit,
    onRequestContacts: () -> Unit,
    onRequestCallPhone: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onSelectLanguage: (RecognitionLanguage) -> Unit,
    onToggleTts: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val perms = uiState.permissions

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.setup_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.setup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary
            )

            // Progress Badge
            Surface(
                shape = CircleShape,
                color = if (perms.allGranted) BossEmeraldContainer else BossAmberContainer,
                border = BorderStroke(
                    1.dp,
                    if (perms.allGranted) BossEmerald.copy(alpha = 0.45f) else BossAmber.copy(alpha = 0.45f)
                )
            ) {
                Text(
                    text = if (perms.allGranted) {
                        "Full Auto Ready (${perms.grantedCount}/${perms.totalCount})"
                    } else {
                        "Setup Progress: ${perms.grantedCount}/${perms.totalCount} ON"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (perms.allGranted) BossEmerald else BossAmber,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 1. Accessibility Service (highlighted!)
            PermissionRowCard(
                icon = Icons.Rounded.AccessibilityNew,
                title = stringResource(R.string.setup_a11y_title),
                subtitle = stringResource(R.string.setup_a11y_sub),
                granted = perms.accessibilityEnabled,
                buttonLabel = stringResource(R.string.setup_btn_open_settings),
                highlighted = !perms.accessibilityEnabled,
                onAction = onOpenAccessibilitySettings,
                testTag = "perm_accessibility_btn"
            )

            // 2. Microphone
            PermissionRowCard(
                icon = Icons.Rounded.Mic,
                title = stringResource(R.string.setup_mic_title),
                subtitle = stringResource(R.string.setup_mic_sub),
                granted = perms.recordAudio,
                buttonLabel = stringResource(R.string.setup_btn_allow),
                onAction = onRequestMic,
                testTag = "perm_mic_btn"
            )

            // 3. Contacts
            PermissionRowCard(
                icon = Icons.Rounded.Contacts,
                title = stringResource(R.string.setup_contacts_title),
                subtitle = stringResource(R.string.setup_contacts_sub),
                granted = perms.readContacts,
                buttonLabel = stringResource(R.string.setup_btn_allow),
                onAction = onRequestContacts,
                testTag = "perm_contacts_btn"
            )

            // 4. Direct Call
            PermissionRowCard(
                icon = Icons.Rounded.Call,
                title = stringResource(R.string.setup_phone_title),
                subtitle = stringResource(R.string.setup_phone_sub),
                granted = perms.callPhone,
                buttonLabel = stringResource(R.string.setup_btn_allow),
                onAction = onRequestCallPhone,
                testTag = "perm_call_btn"
            )

            // 5. Notifications
            PermissionRowCard(
                icon = Icons.Rounded.NotificationsActive,
                title = stringResource(R.string.setup_notif_title),
                subtitle = stringResource(R.string.setup_notif_sub),
                granted = perms.postNotifications,
                buttonLabel = stringResource(R.string.setup_btn_allow),
                onAction = onRequestNotifications,
                testTag = "perm_notif_btn"
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Language Selector Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = SlateSurface,
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = BossSky,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.setup_lang_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.setup_lang_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecognitionLanguage.entries.forEach { lang ->
                            val selected = uiState.selectedLanguage == lang
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectLanguage(lang) },
                                label = {
                                    Text(
                                        text = lang.shortLabel,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BossEmeraldContainer,
                                    selectedLabelColor = BossEmerald,
                                    containerColor = SlateSurfaceElevated,
                                    labelColor = InkSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = SlateOutline,
                                    selectedBorderColor = BossEmerald
                                ),
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                }
            }

            // TTS Reply Toggle Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = SlateSurface,
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = BossEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.setup_tts_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.setup_tts_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = uiState.ttsEnabled,
                        onCheckedChange = onToggleTts,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.background,
                            checkedTrackColor = BossEmerald,
                            uncheckedThumbColor = InkSecondary,
                            uncheckedTrackColor = SlateSurfaceElevated
                        ),
                        modifier = Modifier.testTag("tts_switch")
                    )
                }
            }

            // Android 13+ Restricted Settings Tip Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = SlateSurface,
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = BossAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.setup_apk_note_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.setup_apk_note_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenAppInfo,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.testTag("open_app_info_btn")
                    ) {
                        Text(
                            text = "App Info kholein",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PermissionRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    buttonLabel: String,
    onAction: () -> Unit,
    testTag: String,
    highlighted: Boolean = false
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = SlateSurface,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                granted -> BossEmerald.copy(alpha = 0.4f)
                highlighted -> BossAmber.copy(alpha = 0.6f)
                else -> SlateOutline
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            granted -> BossEmeraldContainer
                            highlighted -> BossAmberContainer
                            else -> SlateSurfaceElevated
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = when {
                        granted -> BossEmerald
                        highlighted -> BossAmber
                        else -> BossSky
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            if (granted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.cd_status_granted),
                        tint = BossEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.setup_btn_granted),
                        style = MaterialTheme.typography.labelMedium,
                        color = BossEmerald
                    )
                }
            } else {
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (highlighted) BossAmber else BossEmerald,
                        contentColor = MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier.testTag(testTag)
                ) {
                    Text(
                        text = buttonLabel,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
