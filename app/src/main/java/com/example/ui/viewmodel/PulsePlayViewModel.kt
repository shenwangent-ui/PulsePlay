package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.PlaybackCoordinator
import com.example.audio.PlaybackState
import com.example.model.AmbientMixLevels
import com.example.model.EqProfile
import com.example.model.MixPlaylist
import com.example.model.MixerPreset
import com.example.model.MoodCategory
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.model.TrackCatalog
import com.example.model.UserSoundProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PulseDestination {
    HOME,
    EXPLORE,
    LIBRARY
}

enum class LibraryTab {
    LIKED,
    RECENT
}

private data class NavUiState(
    val currentDestination: PulseDestination = PulseDestination.HOME,
    val selectedHomeMood: MoodCategory = MoodCategory.ALL,
    val exploreSearchQuery: String = "",
    val exploreSelectedMood: MoodCategory? = null,
    val libraryTab: LibraryTab = LibraryTab.LIKED,
    val isNowPlayingOpen: Boolean = false,
    val isQueueSheetOpen: Boolean = false,
    val isStressResetOpen: Boolean = false,
    val stressResetRemainingSec: Int = 180,
    val brainDumpDraft: String = "",
    val releasedWorryCount: Int = 0,
    val isProfileSetupOpen: Boolean = false
)

data class PulsePlayUiState(
    val currentDestination: PulseDestination = PulseDestination.HOME,
    val selectedHomeMood: MoodCategory = MoodCategory.ALL,
    val exploreSearchQuery: String = "",
    val exploreSelectedMood: MoodCategory? = null,
    val libraryTab: LibraryTab = LibraryTab.LIKED,
    val tracks: List<Track> = TrackCatalog.tracks,
    val playlists: List<MixPlaylist> = TrackCatalog.playlists,
    val currentTrack: Track? = TrackCatalog.tracks.firstOrNull(),
    val queue: List<Track> = TrackCatalog.tracks,
    val isPlaying: Boolean = false,
    val isPreparingTrack: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = (TrackCatalog.tracks.firstOrNull()?.durationSec ?: 1200) * 1000,
    val likedTrackIds: Set<String> = setOf("t_midnight_signal", "t_aurora_drift"),
    val recentTrackIds: List<String> = emptyList(),
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val eqProfile: EqProfile = EqProfile.BALANCED,
    val mixLevels: AmbientMixLevels = AmbientMixLevels(),
    val sleepTimerMinutes: Int? = null,
    val sleepRemainingSeconds: Int? = null,
    val focusTimerMinutes: Int? = null,
    val focusRemainingSeconds: Int? = null,
    val focusTaskTitle: String = "",
    val focusAutoPauseOnEnd: Boolean = true,
    val totalMinutesListened: Int = 0,
    val focusSessionsCompleted: Int = 0,
    val isNowPlayingOpen: Boolean = false,
    val isQueueSheetOpen: Boolean = false,
    val isStressResetOpen: Boolean = false,
    val stressResetRemainingSec: Int = 180,
    val brainDumpDraft: String = "",
    val releasedWorryCount: Int = 0,
    val prefsLoaded: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val soundProfile: UserSoundProfile = UserSoundProfile(),
    val isProfileSetupOpen: Boolean = false
)

class PulsePlayViewModel(application: Application) : AndroidViewModel(application) {

    private val coordinator = PlaybackCoordinator.getInstance(application)
    private val navState = MutableStateFlow(NavUiState())
    private var stressResetJob: Job? = null

    val uiState: StateFlow<PulsePlayUiState> = combine(
        navState,
        coordinator.state
    ) { nav: NavUiState, pb: PlaybackState ->
        PulsePlayUiState(
            currentDestination = nav.currentDestination,
            selectedHomeMood = nav.selectedHomeMood,
            exploreSearchQuery = nav.exploreSearchQuery,
            exploreSelectedMood = nav.exploreSelectedMood,
            libraryTab = nav.libraryTab,
            tracks = pb.tracks,
            playlists = pb.playlists,
            currentTrack = pb.currentTrack,
            queue = pb.queue,
            isPlaying = pb.isPlaying,
            isPreparingTrack = pb.isPreparingTrack,
            positionMs = pb.positionMs,
            durationMs = pb.durationMs,
            likedTrackIds = pb.likedTrackIds,
            recentTrackIds = pb.recentTrackIds,
            isShuffle = pb.isShuffle,
            repeatMode = pb.repeatMode,
            eqProfile = pb.eqProfile,
            mixLevels = pb.mixLevels,
            sleepTimerMinutes = pb.sleepTimerMinutes,
            sleepRemainingSeconds = pb.sleepRemainingSeconds,
            focusTimerMinutes = pb.focusTimerMinutes,
            focusRemainingSeconds = pb.focusRemainingSeconds,
            focusTaskTitle = pb.focusTaskTitle,
            focusAutoPauseOnEnd = pb.focusAutoPauseOnEnd,
            totalMinutesListened = pb.totalMinutesListened,
            focusSessionsCompleted = pb.focusSessionsCompleted,
            isNowPlayingOpen = nav.isNowPlayingOpen,
            isQueueSheetOpen = nav.isQueueSheetOpen,
            isStressResetOpen = nav.isStressResetOpen,
            stressResetRemainingSec = nav.stressResetRemainingSec,
            brainDumpDraft = nav.brainDumpDraft,
            releasedWorryCount = nav.releasedWorryCount,
            prefsLoaded = pb.prefsLoaded,
            hasCompletedOnboarding = pb.hasCompletedOnboarding,
            soundProfile = pb.soundProfile,
            isProfileSetupOpen = nav.isProfileSetupOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PulsePlayUiState()
    )

    fun selectDestination(dest: PulseDestination) {
        navState.update { it.copy(currentDestination = dest) }
    }

    fun selectHomeMood(mood: MoodCategory) {
        navState.update { it.copy(selectedHomeMood = mood) }
    }

    fun updateExploreSearch(query: String) {
        navState.update { it.copy(exploreSearchQuery = query) }
    }

    fun selectExploreMood(mood: MoodCategory?) {
        navState.update { s ->
            val next = if (s.exploreSelectedMood == mood) null else mood
            s.copy(exploreSelectedMood = next)
        }
    }

    fun selectLibraryTab(tab: LibraryTab) {
        navState.update { it.copy(libraryTab = tab) }
    }

    fun openNowPlaying() {
        navState.update { it.copy(isNowPlayingOpen = true) }
    }

    fun closeNowPlaying() {
        navState.update { it.copy(isNowPlayingOpen = false, isQueueSheetOpen = false) }
    }

    fun setQueueSheetOpen(open: Boolean) {
        navState.update { it.copy(isQueueSheetOpen = open) }
    }

    fun startStressReset() {
        coordinator.generateAndPlayFresh(MoodCategory.RELAX)
        stressResetJob?.cancel()
        navState.update {
            it.copy(
                isStressResetOpen = true,
                stressResetRemainingSec = 180
            )
        }
        stressResetJob = viewModelScope.launch {
            var remaining = 180
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining -= 1
                navState.update { it.copy(stressResetRemainingSec = remaining) }
            }
            if (remaining <= 0 && isActive) {
                coordinator.playChime()
            }
        }
    }

    fun closeStressReset() {
        stressResetJob?.cancel()
        navState.update { it.copy(isStressResetOpen = false) }
    }

    fun updateBrainDumpDraft(text: String) {
        navState.update { it.copy(brainDumpDraft = text) }
    }

    fun releaseBrainDump() {
        if (navState.value.brainDumpDraft.isBlank()) return
        navState.update {
            it.copy(
                brainDumpDraft = "",
                releasedWorryCount = it.releasedWorryCount + 1
            )
        }
    }

    fun playTrack(track: Track, newQueue: List<Track>? = null, openPlayer: Boolean = false) {
        if (openPlayer) {
            navState.update { it.copy(isNowPlayingOpen = true) }
        }
        coordinator.playTrack(track, newQueue)
    }

    fun playPlaylist(playlist: MixPlaylist) {
        navState.update { it.copy(isNowPlayingOpen = true) }
        coordinator.playPlaylist(playlist)
    }

    fun generateAndPlayFresh(mood: MoodCategory) {
        coordinator.generateAndPlayFresh(mood)
    }

    fun openProfileSetup() {
        navState.update { it.copy(isProfileSetupOpen = true) }
    }

    fun closeProfileSetup() {
        navState.update { it.copy(isProfileSetupOpen = false) }
    }

    fun applySoundProfile(profile: UserSoundProfile) {
        navState.update { it.copy(isProfileSetupOpen = false) }
        coordinator.applySoundProfile(profile, autoPlay = true)
    }

    fun skipOnboarding() {
        navState.update { it.copy(isProfileSetupOpen = false) }
        coordinator.skipOnboarding()
    }

    fun togglePlayPause() = coordinator.togglePlayPause()

    fun seekTo(positionMs: Int) = coordinator.seekTo(positionMs)

    fun skipNext() = coordinator.skipNext()

    fun skipPrevious() = coordinator.skipPrevious()

    fun playNextInQueue(track: Track) = coordinator.playNextInQueue(track)

    fun addToQueue(track: Track) = coordinator.addToQueue(track)

    fun removeFromQueue(trackId: String) = coordinator.removeFromQueue(trackId)

    fun resetQueueToAll() = coordinator.resetQueueToAll()

    fun toggleLike(trackId: String) = coordinator.toggleLike(trackId)

    fun toggleShuffle() = coordinator.toggleShuffle()

    fun cycleRepeatMode() = coordinator.cycleRepeatMode()

    fun selectEqProfile(profile: EqProfile) = coordinator.selectEqProfile(profile)

    fun updateMixLevels(levels: AmbientMixLevels) = coordinator.updateMixLevels(levels)

    fun applyMixerPreset(preset: MixerPreset) = coordinator.applyMixerPreset(preset)

    fun setSleepTimer(minutes: Int?) = coordinator.setSleepTimer(minutes)

    fun setFocusTaskTitle(title: String) = coordinator.setFocusTaskTitle(title)

    fun startFocusTimer(minutes: Int?) = coordinator.startFocusTimer(minutes)

    fun toggleFocusAutoPause(enabled: Boolean) = coordinator.toggleFocusAutoPause(enabled)

    override fun onCleared() {
        super.onCleared()
        stressResetJob?.cancel()
    }
}
