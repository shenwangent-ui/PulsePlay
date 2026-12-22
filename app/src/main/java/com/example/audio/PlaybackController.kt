package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.UserPrefsRepository
import com.example.model.AmbientMixLevels
import com.example.model.EqProfile
import com.example.model.MixPlaylist
import com.example.model.MixerPreset
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.model.TrackCatalog
import com.example.model.UserSoundProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackState(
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
    val prefsLoaded: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val soundProfile: UserSoundProfile = UserSoundProfile()
)

/**
 * Application-scoped playback coordinator shared between UI ViewModel and PulsePlaybackService.
 * Handles AudioFocus, noisy headphone unplug events, real-time AudioTrack engine, timers, and queue.
 */
class PlaybackCoordinator private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioEngine = SynthAudioEngine(appContext)
    private val prefsRepo = UserPrefsRepository(appContext)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var positionTickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var focusTimerJob: Job? = null
    private var listenedSecondsAccumulator = 0
    private var noisyReceiverRegistered = false
    private var wasPlayingBeforeFocusLoss = false
    private var isServiceActive = false

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                audioEngine.setDucking(false)
                if (wasPlayingBeforeFocusLoss) {
                    wasPlayingBeforeFocusLoss = false
                    resumeInternal()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                audioEngine.setDucking(true)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                wasPlayingBeforeFocusLoss = _state.value.isPlaying
                if (wasPlayingBeforeFocusLoss) {
                    pause(abandonFocus = false)
                }
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                wasPlayingBeforeFocusLoss = false
                pause(abandonFocus = true)
            }
        }
    }

    private val audioFocusRequest: AudioFocusRequest? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
    } else {
        null
    }

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && _state.value.isPlaying) {
                pause()
            }
        }
    }

    init {
        audioEngine.setOnCompletionListener {
            onTrackCompleted()
        }

        scope.launch {
            prefsRepo.prefsFlow.collect { stored ->
                _state.update { s ->
                    s.copy(
                        likedTrackIds = stored.likedTrackIds,
                        recentTrackIds = stored.recentTrackIds,
                        eqProfile = stored.eqProfile,
                        mixLevels = stored.mixLevels,
                        isShuffle = stored.isShuffle,
                        repeatMode = stored.repeatMode,
                        totalMinutesListened = stored.totalMinutesListened,
                        focusSessionsCompleted = stored.focusSessionsCompleted,
                        prefsLoaded = true,
                        hasCompletedOnboarding = stored.hasCompletedOnboarding,
                        soundProfile = stored.soundProfile
                    )
                }
                audioEngine.applyEqProfile(stored.eqProfile)
                audioEngine.updateMixLevels(stored.mixLevels)
                audioEngine.setEarSafeGain(stored.soundProfile.comfortLevel.masterGain)
            }
        }
    }

    fun playTrack(track: Track, newQueue: List<Track>? = null) {
        scope.launch {
            if (!requestAudioFocus()) return@launch
            registerNoisyReceiverIfNeeded()

            val resolvedQueue = (newQueue ?: _state.value.queue).ifEmpty { TrackCatalog.tracks }
            val updatedQueue = if (resolvedQueue.any { it.id == track.id }) {
                resolvedQueue
            } else {
                listOf(track) + resolvedQueue
            }

            _state.update {
                it.copy(
                    currentTrack = track,
                    queue = updatedQueue,
                    isPreparingTrack = true,
                    positionMs = 0,
                    durationMs = track.durationSec * 1000
                )
            }
            prefsRepo.recordRecent(track.id)

            val result = audioEngine.prepareAndPlay(track, autoPlay = true)
            result.onSuccess { duration ->
                _state.update {
                    it.copy(
                        isPlaying = true,
                        isPreparingTrack = false,
                        durationMs = duration.coerceAtLeast(1000)
                    )
                }
                startForegroundServiceNotification()
                startPositionTicker()
            }.onFailure {
                _state.update {
                    it.copy(isPlaying = false, isPreparingTrack = false)
                }
            }
        }
    }

    fun playPlaylist(playlist: MixPlaylist) {
        val playlistTracks = playlist.trackIds.mapNotNull { TrackCatalog.findTrack(it) }
        val first = playlistTracks.firstOrNull() ?: return
        playTrack(first, newQueue = playlistTracks)
    }

    fun togglePlayPause() {
        val currentState = _state.value
        val activeTrack = currentState.currentTrack ?: TrackCatalog.tracks.firstOrNull() ?: return
        if (currentState.isPreparingTrack) return

        if (audioEngine.getDurationMs() == 0) {
            playTrack(activeTrack, currentState.queue)
            return
        }

        if (currentState.isPlaying) {
            pause()
        } else {
            if (requestAudioFocus()) {
                resumeInternal()
            }
        }
    }

    private fun resumeInternal() {
        registerNoisyReceiverIfNeeded()
        audioEngine.play()
        _state.update { it.copy(isPlaying = true) }
        startForegroundServiceNotification()
        startPositionTicker()
    }

    fun pause(abandonFocus: Boolean = true) {
        audioEngine.pause()
        positionTickerJob?.cancel()
        _state.update { it.copy(isPlaying = false) }
        unregisterNoisyReceiverIfNeeded()
        if (abandonFocus) {
            abandonAudioFocus()
        }
        if (isServiceActive) {
            PulsePlaybackService.updateOrDowngrade(appContext)
        }
    }

    fun stopFromNotification() {
        pause(abandonFocus = true)
        isServiceActive = false
        PulsePlaybackService.stopService(appContext)
    }

    fun seekTo(positionMs: Int) {
        if (audioEngine.getDurationMs() > 0) {
            audioEngine.seekTo(positionMs)
        }
        _state.update { it.copy(positionMs = positionMs) }
        if (isServiceActive) {
            PulsePlaybackService.updateOrDowngrade(appContext)
        }
    }

    fun skipNext() {
        val s = _state.value
        val queue = s.queue.ifEmpty { TrackCatalog.tracks }
        val current = s.currentTrack ?: return
        val nextTrack = if (s.isShuffle && queue.size > 1) {
            queue.filterNot { it.id == current.id }.random()
        } else {
            val idx = queue.indexOfFirst { it.id == current.id }
            val nextIdx = if (idx < 0 || idx + 1 >= queue.size) 0 else idx + 1
            queue[nextIdx]
        }
        playTrack(nextTrack, queue)
    }

    fun skipPrevious() {
        val s = _state.value
        if (s.positionMs > 3000) {
            seekTo(0)
            return
        }
        val queue = s.queue.ifEmpty { TrackCatalog.tracks }
        val current = s.currentTrack ?: return
        val idx = queue.indexOfFirst { it.id == current.id }
        val prevIdx = if (idx <= 0) queue.lastIndex else idx - 1
        playTrack(queue[prevIdx], queue)
    }

    fun playNextInQueue(track: Track) {
        _state.update { s ->
            val currentId = s.currentTrack?.id
            val base = s.queue.filterNot { it.id == track.id }
            val insertIndex = base.indexOfFirst { it.id == currentId }.let { idx ->
                if (idx >= 0) idx + 1 else 0
            }
            val updated = base.toMutableList().apply {
                add(insertIndex.coerceIn(0, size), track)
            }
            s.copy(queue = updated)
        }
    }

    fun addToQueue(track: Track) {
        _state.update { s ->
            if (s.queue.any { it.id == track.id }) s
            else s.copy(queue = s.queue + track)
        }
    }

    fun removeFromQueue(trackId: String) {
        _state.update { s ->
            if (s.queue.size <= 1 || s.currentTrack?.id == trackId) s
            else s.copy(queue = s.queue.filterNot { it.id == trackId })
        }
    }

    fun resetQueueToAll() {
        _state.update { s ->
            val active = s.currentTrack
            val list = if (active != null && TrackCatalog.tracks.none { it.id == active.id }) {
                listOf(active) + TrackCatalog.tracks
            } else {
                TrackCatalog.tracks
            }
            s.copy(queue = list)
        }
    }

    fun toggleLike(trackId: String) {
        scope.launch { prefsRepo.toggleLike(trackId) }
    }

    fun toggleShuffle() {
        val next = !_state.value.isShuffle
        _state.update { it.copy(isShuffle = next) }
        scope.launch { prefsRepo.setShuffle(next) }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.update { it.copy(repeatMode = next) }
        scope.launch { prefsRepo.setRepeatMode(next) }
    }

    fun selectEqProfile(profile: EqProfile) {
        _state.update { it.copy(eqProfile = profile) }
        audioEngine.applyEqProfile(profile)
        scope.launch { prefsRepo.setEqProfile(profile) }
    }

    fun updateMixLevels(levels: AmbientMixLevels) {
        _state.update { it.copy(mixLevels = levels) }
        audioEngine.updateMixLevels(levels)
        scope.launch { prefsRepo.setMixLevels(levels) }
    }

    fun applyMixerPreset(preset: MixerPreset) {
        updateMixLevels(preset.levels)
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null) {
            _state.update { it.copy(sleepTimerMinutes = null, sleepRemainingSeconds = null) }
            return
        }
        val totalSeconds = minutes * 60
        _state.update { it.copy(sleepTimerMinutes = minutes, sleepRemainingSeconds = totalSeconds) }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining -= 1
                _state.update { it.copy(sleepRemainingSeconds = remaining) }
            }
            if (remaining <= 0) {
                pause()
                _state.update { it.copy(sleepTimerMinutes = null, sleepRemainingSeconds = null) }
            }
        }
    }

    fun setFocusTaskTitle(title: String) {
        _state.update { it.copy(focusTaskTitle = title) }
    }

    fun playChime() {
        audioEngine.playFocusCompleteChime()
    }

    fun generateAndPlayFresh(mood: com.example.model.MoodCategory) {
        val (freshTrack, freshMix) = ProceduralTrackGenerator.generate(mood)
        updateMixLevels(freshMix)
        val currentGenerated = _state.value.tracks.filter { it.id.startsWith("gen_") }.take(9)
        val updatedTracks = listOf(freshTrack) + currentGenerated + TrackCatalog.tracks
        val updatedQueue = listOf(freshTrack) + _state.value.queue.filterNot { it.id == freshTrack.id }
        _state.update { it.copy(tracks = updatedTracks) }
        playTrack(freshTrack, newQueue = updatedQueue)
    }

    fun applySoundProfile(profile: UserSoundProfile, autoPlay: Boolean = true) {
        val spec = ProceduralTrackGenerator.generateForProfile(profile)
        audioEngine.setEarSafeGain(profile.comfortLevel.masterGain)
        audioEngine.applyEqProfile(spec.eqProfile)
        audioEngine.updateMixLevels(spec.mixLevels)

        val currentGenerated = _state.value.tracks
            .filter { it.id.startsWith("gen_") && it.id != spec.track.id }
            .take(8)
        val updatedTracks = listOf(spec.track) + currentGenerated + TrackCatalog.tracks

        val prioritizedCatalog = TrackCatalog.tracks.sortedByDescending { candidate ->
            var score = 0
            if (candidate.mood == profile.workType.defaultMood) score += 2
            if (candidate.recipe.voice in profile.style.voices) score += 2
            if (candidate.recipe.bpm in profile.workType.preferredBpmRange) score += 1
            score
        }
        val curatedQueue = listOf(spec.track) + prioritizedCatalog

        _state.update {
            it.copy(
                hasCompletedOnboarding = true,
                soundProfile = profile,
                eqProfile = spec.eqProfile,
                mixLevels = spec.mixLevels,
                tracks = updatedTracks,
                queue = curatedQueue
            )
        }

        scope.launch {
            prefsRepo.saveSoundProfile(profile, completedOnboarding = true)
            prefsRepo.setEqProfile(spec.eqProfile)
            prefsRepo.setMixLevels(spec.mixLevels)
        }

        if (autoPlay) {
            playTrack(spec.track, newQueue = curatedQueue)
        }
    }

    fun skipOnboarding() {
        _state.update { it.copy(hasCompletedOnboarding = true) }
        scope.launch { prefsRepo.setOnboardingSkipped() }
    }

    fun startFocusTimer(minutes: Int?) {
        focusTimerJob?.cancel()
        if (minutes == null) {
            _state.update { it.copy(focusTimerMinutes = null, focusRemainingSeconds = null) }
            return
        }
        val totalSeconds = minutes * 60
        _state.update { it.copy(focusTimerMinutes = minutes, focusRemainingSeconds = totalSeconds) }
        if (!_state.value.isPlaying) {
            togglePlayPause()
        }
        focusTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining -= 1
                _state.update { it.copy(focusRemainingSeconds = remaining) }
            }
            if (remaining <= 0) {
                audioEngine.playFocusCompleteChime()
                prefsRepo.incrementFocusSessionsCompleted()
                if (_state.value.focusAutoPauseOnEnd && _state.value.isPlaying) {
                    pause()
                }
                _state.update { it.copy(focusTimerMinutes = null, focusRemainingSeconds = null) }
            }
        }
    }

    fun toggleFocusAutoPause(enabled: Boolean) {
        _state.update { it.copy(focusAutoPauseOnEnd = enabled) }
    }

    private fun onTrackCompleted() {
        val s = _state.value
        when (s.repeatMode) {
            RepeatMode.ONE -> s.currentTrack?.let { playTrack(it, s.queue) }
            RepeatMode.ALL -> skipNext()
            RepeatMode.OFF -> {
                val queue = s.queue
                val idx = queue.indexOfFirst { it.id == s.currentTrack?.id }
                if (idx >= 0 && idx + 1 < queue.size) {
                    playTrack(queue[idx + 1], queue)
                } else {
                    pause()
                    _state.update { it.copy(positionMs = 0) }
                }
            }
        }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            var tickCounter = 0
            while (isActive && _state.value.isPlaying) {
                val pos = audioEngine.getCurrentPositionMs()
                val dur = audioEngine.getDurationMs().coerceAtLeast(_state.value.durationMs)
                _state.update { it.copy(positionMs = pos, durationMs = dur) }
                delay(250L)
                tickCounter += 1
                if (tickCounter % 4 == 0) {
                    listenedSecondsAccumulator += 1
                    if (listenedSecondsAccumulator >= 60) {
                        listenedSecondsAccumulator -= 60
                        prefsRepo.incrementListenedMinutes(1)
                    }
                }
            }
        }
    }

    private fun startForegroundServiceNotification() {
        val intent = Intent(appContext, PulsePlaybackService::class.java)
        runCatching {
            ContextCompat.startForegroundService(appContext, intent)
            isServiceActive = true
        }
    }

    private fun requestAudioFocus(): Boolean {
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
            audioManager.requestAudioFocus(audioFocusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
            audioManager.abandonAudioFocusRequest(audioFocusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusChangeListener)
        }
    }

    private fun registerNoisyReceiverIfNeeded() {
        if (!noisyReceiverRegistered) {
            runCatching {
                val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                ContextCompat.registerReceiver(
                    appContext,
                    becomingNoisyReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                noisyReceiverRegistered = true
            }
        }
    }

    private fun unregisterNoisyReceiverIfNeeded() {
        if (noisyReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(becomingNoisyReceiver) }
            noisyReceiverRegistered = false
        }
    }

    companion object {
        @Volatile
        private var instance: PlaybackCoordinator? = null

        fun getInstance(context: Context): PlaybackCoordinator {
            return instance ?: synchronized(this) {
                instance ?: PlaybackCoordinator(context.applicationContext).also { instance = it }
            }
        }
    }
}
