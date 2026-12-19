package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainViewModel
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.theme.BossAmber
import com.example.ui.theme.BossEmerald
import com.example.ui.theme.BossEmeraldContainer
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VoiceBossTheme

private enum class VoiceBossTab {
    HOME,
    HISTORY,
    SETUP
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VoiceBossTheme {
                VoiceBossApp()
            }
        }
    }
}

@Composable
fun VoiceBossApp(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(VoiceBossTab.HOME) }
    var pendingAlwaysListenEnable by rememberSaveable { mutableStateOf(false) }

    // Refresh permissions whenever user returns from Settings / Accessibility screen
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted && pendingAlwaysListenEnable) {
            pendingAlwaysListenEnable = false
            viewModel.toggleAlwaysListening(true)
        } else {
            pendingAlwaysListenEnable = false
        }
    }

    val genericPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    BackHandler(enabled = currentTab != VoiceBossTab.HOME) {
        currentTab = VoiceBossTab.HOME
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = SlateSurface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                NavigationBarItem(
                    selected = currentTab == VoiceBossTab.HOME,
                    onClick = { currentTab = VoiceBossTab.HOME },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == VoiceBossTab.HOME) {
                                Icons.Rounded.Mic
                            } else {
                                Icons.Outlined.Mic
                            },
                            contentDescription = stringResource(R.string.nav_home)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_home)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BossEmerald,
                        selectedTextColor = BossEmerald,
                        indicatorColor = BossEmeraldContainer,
                        unselectedIconColor = InkMuted,
                        unselectedTextColor = InkMuted
                    ),
                    modifier = Modifier.testTag("nav_home")
                )

                NavigationBarItem(
                    selected = currentTab == VoiceBossTab.HISTORY,
                    onClick = { currentTab = VoiceBossTab.HISTORY },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == VoiceBossTab.HISTORY) {
                                Icons.Rounded.History
                            } else {
                                Icons.Outlined.History
                            },
                            contentDescription = stringResource(R.string.nav_history)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_history)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BossEmerald,
                        selectedTextColor = BossEmerald,
                        indicatorColor = BossEmeraldContainer,
                        unselectedIconColor = InkMuted,
                        unselectedTextColor = InkMuted
                    ),
                    modifier = Modifier.testTag("nav_history")
                )

                NavigationBarItem(
                    selected = currentTab == VoiceBossTab.SETUP,
                    onClick = { currentTab = VoiceBossTab.SETUP },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (!uiState.permissions.allGranted) {
                                    Badge(containerColor = BossAmber)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (currentTab == VoiceBossTab.SETUP) {
                                    Icons.Rounded.Tune
                                } else {
                                    Icons.Outlined.Tune
                                },
                                contentDescription = stringResource(R.string.nav_setup)
                            )
                        }
                    },
                    label = { Text(stringResource(R.string.nav_setup)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BossEmerald,
                        selectedTextColor = BossEmerald,
                        indicatorColor = BossEmeraldContainer,
                        unselectedIconColor = InkMuted,
                        unselectedTextColor = InkMuted
                    ),
                    modifier = Modifier.testTag("nav_setup")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                VoiceBossTab.HOME -> HomeScreen(
                    uiState = uiState,
                    onMicClick = {
                        if (!uiState.permissions.recordAudio) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            viewModel.onMicPressed()
                        }
                    },
                    onToggleAlwaysListening = { enabled ->
                        if (enabled && !uiState.permissions.recordAudio) {
                            pendingAlwaysListenEnable = true
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            viewModel.toggleAlwaysListening(enabled)
                        }
                    },
                    onOpenSetup = { currentTab = VoiceBossTab.SETUP },
                    onRunSampleCommand = { sample ->
                        viewModel.runTextCommand(sample)
                    }
                )

                VoiceBossTab.HISTORY -> HistoryScreen(
                    history = uiState.history,
                    onClearHistory = { viewModel.clearHistory() },
                    onReplayCommand = { command ->
                        viewModel.runTextCommand(command)
                        currentTab = VoiceBossTab.HOME
                    }
                )

                VoiceBossTab.SETUP -> SetupScreen(
                    uiState = uiState,
                    onRequestMic = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onRequestContacts = {
                        genericPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                    onRequestCallPhone = {
                        genericPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                    },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            genericPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onOpenAccessibilitySettings = {
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) {
                        }
                    },
                    onOpenAppInfo = {
                        try {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) {
                        }
                    },
                    onSelectLanguage = { lang ->
                        viewModel.selectLanguage(lang)
                    },
                    onToggleTts = { enabled ->
                        viewModel.toggleTts(enabled)
                    }
                )
            }
        }
    }
}
