package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.SoundProfileWizardScreen
import com.example.ui.screens.StressResetOverlay
import com.example.ui.theme.PulsePlayTheme
import com.example.ui.viewmodel.PulseDestination
import com.example.ui.viewmodel.PulsePlayUiState
import com.example.ui.viewmodel.PulsePlayViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            PulsePlayTheme {
                PulsePlayApp()
            }
        }
    }
}

@Composable
fun PulsePlayApp(
    viewModel: PulsePlayViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var askedNotificationPermission by remember { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Playback notification gracefully degrades if denied */ }

    val ensureNotificationPermissionOnce: () -> Unit = {
        if (!askedNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askedNotificationPermission = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val showFeedback: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    if (!uiState.prefsLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 640.dp

            if (useNavigationRail) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            PulseDestination.entries.forEach { dest ->
                                val selected = uiState.currentDestination == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDestination(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = destinationIcon(dest, selected),
                                            contentDescription = stringResource(destinationLabelRes(dest))
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(destinationLabelRes(dest)),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_rail_${dest.name.lowercase()}"),
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                DestinationContent(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onPlaybackStarted = ensureNotificationPermissionOnce,
                                    onFeedback = showFeedback
                                )
                            }
                            uiState.currentTrack?.let { activeTrack ->
                                MiniPlayerBar(
                                    track = activeTrack,
                                    isPlaying = uiState.isPlaying,
                                    isPreparing = uiState.isPreparingTrack,
                                    positionMs = uiState.positionMs,
                                    durationMs = uiState.durationMs,
                                    onExpand = { viewModel.openNowPlaying() },
                                    onTogglePlayPause = {
                                        ensureNotificationPermissionOnce()
                                        viewModel.togglePlayPause()
                                    },
                                    onSkipNext = {
                                        ensureNotificationPermissionOnce()
                                        viewModel.skipNext()
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            uiState.currentTrack?.let { activeTrack ->
                                MiniPlayerBar(
                                    track = activeTrack,
                                    isPlaying = uiState.isPlaying,
                                    isPreparing = uiState.isPreparingTrack,
                                    positionMs = uiState.positionMs,
                                    durationMs = uiState.durationMs,
                                    onExpand = { viewModel.openNowPlaying() },
                                    onTogglePlayPause = {
                                        ensureNotificationPermissionOnce()
                                        viewModel.togglePlayPause()
                                    },
                                    onSkipNext = {
                                        ensureNotificationPermissionOnce()
                                        viewModel.skipNext()
                                    }
                                )
                            }

                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets(0, 0, 0, 0)
                            ) {
                                PulseDestination.entries.forEach { dest ->
                                    val selected = uiState.currentDestination == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectDestination(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = destinationIcon(dest, selected),
                                                contentDescription = stringResource(destinationLabelRes(dest))
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(destinationLabelRes(dest)),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_bar_${dest.name.lowercase()}"),
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        DestinationContent(
                            uiState = uiState,
                            viewModel = viewModel,
                            onPlaybackStarted = ensureNotificationPermissionOnce,
                            onFeedback = showFeedback
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.isNowPlayingOpen,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            NowPlayingScreen(
                uiState = uiState,
                onClose = { viewModel.closeNowPlaying() },
                onTogglePlayPause = {
                    ensureNotificationPermissionOnce()
                    viewModel.togglePlayPause()
                },
                onSeekTo = { viewModel.seekTo(it) },
                onSkipNext = { viewModel.skipNext() },
                onSkipPrevious = { viewModel.skipPrevious() },
                onToggleShuffle = { viewModel.toggleShuffle() },
                onCycleRepeat = { viewModel.cycleRepeatMode() },
                onToggleLike = { viewModel.toggleLike(it) },
                onSelectEq = { viewModel.selectEqProfile(it) },
                onUpdateMixLevels = { viewModel.updateMixLevels(it) },
                onApplyPreset = { viewModel.applyMixerPreset(it) },
                onSetSleepTimer = { viewModel.setSleepTimer(it) },
                onStartFocusTimer = {
                    ensureNotificationPermissionOnce()
                    viewModel.startFocusTimer(it)
                },
                onToggleFocusAutoPause = { viewModel.toggleFocusAutoPause(it) },
                onPlayFromQueue = { viewModel.playTrack(it, uiState.queue) },
                onRemoveFromQueue = { viewModel.removeFromQueue(it) },
                onResetQueue = { viewModel.resetQueueToAll() },
                onOpenQueue = { viewModel.setQueueSheetOpen(it) }
            )
        }

        AnimatedVisibility(
            visible = uiState.isStressResetOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 4 })
        ) {
            StressResetOverlay(
                uiState = uiState,
                onClose = { viewModel.closeStressReset() },
                onTogglePlayPause = {
                    ensureNotificationPermissionOnce()
                    viewModel.togglePlayPause()
                },
                onBrainDumpChange = { viewModel.updateBrainDumpDraft(it) },
                onReleaseBrainDump = { viewModel.releaseBrainDump() }
            )
        }

        val showProfileWizard = !uiState.hasCompletedOnboarding || uiState.isProfileSetupOpen
        AnimatedVisibility(
            visible = showProfileWizard,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 6 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 6 })
        ) {
            SoundProfileWizardScreen(
                initialProfile = uiState.soundProfile,
                isFirstTimeOnboarding = !uiState.hasCompletedOnboarding,
                onApplyProfile = { profile ->
                    ensureNotificationPermissionOnce()
                    viewModel.applySoundProfile(profile)
                    showFeedback("สร้างเพลงแนว${profile.workType.labelTh} (${profile.comfortLevel.labelTh}) แล้ว")
                },
                onDismissOrSkip = {
                    if (!uiState.hasCompletedOnboarding) {
                        viewModel.skipOnboarding()
                    } else {
                        viewModel.closeProfileSetup()
                    }
                }
            )
        }
    }
}

@Composable
private fun DestinationContent(
    uiState: PulsePlayUiState,
    viewModel: PulsePlayViewModel,
    onPlaybackStarted: () -> Unit,
    onFeedback: (String) -> Unit
) {
    AnimatedContent(
        targetState = uiState.currentDestination,
        label = "tab_content"
    ) { dest ->
        when (dest) {
            PulseDestination.HOME -> HomeScreen(
                uiState = uiState,
                onSelectMood = { viewModel.selectHomeMood(it) },
                onPlayTrack = { track, queue ->
                    onPlaybackStarted()
                    viewModel.playTrack(track, queue)
                },
                onPlayPlaylist = {
                    onPlaybackStarted()
                    viewModel.playPlaylist(it)
                },
                onGenerateFresh = { mood ->
                    onPlaybackStarted()
                    viewModel.generateAndPlayFresh(mood)
                    onFeedback("สร้างทำนองใหม่เฉพาะรอบนี้แล้ว")
                },
                onOpenStressReset = {
                    onPlaybackStarted()
                    viewModel.startStressReset()
                },
                onToggleLike = { viewModel.toggleLike(it) },
                onPlayNext = { track ->
                    viewModel.playNextInQueue(track)
                    onFeedback("ตั้ง '${track.title}' เป็นเพลงถัดไปแล้ว")
                },
                onAddToQueue = { track ->
                    viewModel.addToQueue(track)
                    onFeedback("เพิ่ม '${track.title}' เข้าคิวแล้ว")
                },
                onFocusTaskChange = { viewModel.setFocusTaskTitle(it) },
                onStartFocusTimer = { mins ->
                    onPlaybackStarted()
                    viewModel.startFocusTimer(mins)
                },
                onOpenNowPlaying = { viewModel.openNowPlaying() },
                onOpenProfileSetup = { viewModel.openProfileSetup() }
            )
            PulseDestination.EXPLORE -> ExploreScreen(
                uiState = uiState,
                onSearchChange = { viewModel.updateExploreSearch(it) },
                onSelectMood = { viewModel.selectExploreMood(it) },
                onPlayTrack = { track, queue ->
                    onPlaybackStarted()
                    viewModel.playTrack(track, queue)
                },
                onToggleLike = { viewModel.toggleLike(it) },
                onPlayNext = { track ->
                    viewModel.playNextInQueue(track)
                    onFeedback("ตั้ง '${track.title}' เป็นเพลงถัดไปแล้ว")
                },
                onAddToQueue = { track ->
                    viewModel.addToQueue(track)
                    onFeedback("เพิ่ม '${track.title}' เข้าคิวแล้ว")
                }
            )
            PulseDestination.LIBRARY -> LibraryScreen(
                uiState = uiState,
                onSelectTab = { viewModel.selectLibraryTab(it) },
                onPlayTrack = { track, queue ->
                    onPlaybackStarted()
                    viewModel.playTrack(track, queue)
                },
                onToggleLike = { viewModel.toggleLike(it) },
                onPlayNext = { track ->
                    viewModel.playNextInQueue(track)
                    onFeedback("ตั้ง '${track.title}' เป็นเพลงถัดไปแล้ว")
                },
                onAddToQueue = { track ->
                    viewModel.addToQueue(track)
                    onFeedback("เพิ่ม '${track.title}' เข้าคิวแล้ว")
                },
                onSelectEq = { viewModel.selectEqProfile(it) },
                onUpdateMixLevels = { viewModel.updateMixLevels(it) },
                onApplyPreset = { viewModel.applyMixerPreset(it) }
            )
        }
    }
}

private fun destinationIcon(dest: PulseDestination, selected: Boolean) = when (dest) {
    PulseDestination.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    PulseDestination.EXPLORE -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
    PulseDestination.LIBRARY -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
}

private fun destinationLabelRes(dest: PulseDestination): Int = when (dest) {
    PulseDestination.HOME -> R.string.nav_home
    PulseDestination.EXPLORE -> R.string.nav_explore
    PulseDestination.LIBRARY -> R.string.nav_library
}
