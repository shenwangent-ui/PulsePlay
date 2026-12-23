package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState as PlatformPlaybackState
import android.os.Build
import android.os.IBinder
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground MediaPlayback Service providing system media notification,
 * lock-screen controls via MediaSession, and resilient background playback.
 */
class PulsePlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var coordinator: PlaybackCoordinator
    private lateinit var mediaSession: MediaSession
    private var stateObserverJob: Job? = null
    private var isStartedForeground = false

    override fun onCreate() {
        super.onCreate()
        coordinator = PlaybackCoordinator.getInstance(applicationContext)
        createNotificationChannel()

        mediaSession = MediaSession(this, "PulsePlaySession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = coordinator.togglePlayPause()
                override fun onPause() = coordinator.togglePlayPause()
                override fun onSkipToNext() = coordinator.skipNext()
                override fun onSkipToPrevious() = coordinator.skipPrevious()
                override fun onSeekTo(pos: Long) = coordinator.seekTo(pos.toInt())
                override fun onStop() = coordinator.stopFromNotification()
            })
            isActive = true
        }

        stateObserverJob = serviceScope.launch {
            var lastTrackId: String? = null
            var lastPlaying: Boolean? = null
            coordinator.state.collect { state ->
                val trackId = state.currentTrack?.id
                val playing = state.isPlaying
                if (trackId != lastTrackId || playing != lastPlaying) {
                    lastTrackId = trackId
                    lastPlaying = playing
                    updateMediaSession(state)
                    publishNotification(state)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> coordinator.togglePlayPause()
            ACTION_NEXT -> coordinator.skipNext()
            ACTION_PREV -> coordinator.skipPrevious()
            ACTION_STOP -> {
                coordinator.stopFromNotification()
                return START_NOT_STICKY
            }
            ACTION_REFRESH -> {
                val state = coordinator.state.value
                updateMediaSession(state)
                publishNotification(state)
                return START_STICKY
            }
        }

        val state = coordinator.state.value
        updateMediaSession(state)
        val notification = buildNotification(state)
        if (!isStartedForeground) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isStartedForeground = true
        } else {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, notification)
        }
        return START_STICKY
    }

    private fun updateMediaSession(state: PlaybackState) {
        val track = state.currentTrack
        if (track != null) {
            val artBitmap = runCatching {
                BitmapFactory.decodeResource(resources, track.coverRes)
            }.getOrNull()

            val metadata = MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, track.moodTagTh)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, state.durationMs.toLong())
                .apply {
                    if (artBitmap != null) {
                        putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artBitmap)
                    }
                }
                .build()
            mediaSession.setMetadata(metadata)
        }

        val actions = PlatformPlaybackState.ACTION_PLAY_PAUSE or
            PlatformPlaybackState.ACTION_PLAY or
            PlatformPlaybackState.ACTION_PAUSE or
            PlatformPlaybackState.ACTION_SKIP_TO_NEXT or
            PlatformPlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlatformPlaybackState.ACTION_SEEK_TO or
            PlatformPlaybackState.ACTION_STOP

        val playbackState = PlatformPlaybackState.Builder()
            .setActions(actions)
            .setState(
                if (state.isPlaying) PlatformPlaybackState.STATE_PLAYING else PlatformPlaybackState.STATE_PAUSED,
                state.positionMs.toLong(),
                if (state.isPlaying) 1.0f else 0.0f
            )
            .build()
        mediaSession.setPlaybackState(playbackState)
    }

    private fun publishNotification(state: PlaybackState) {
        val notification = buildNotification(state)
        if (state.isPlaying && !isStartedForeground) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isStartedForeground = true
        } else {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(state: PlaybackState): Notification {
        val track = state.currentTrack
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevAction = Notification.Action.Builder(
            Icon.createWithResource(this, android.R.drawable.ic_media_previous),
            getString(R.string.cd_previous),
            serviceActionIntent(ACTION_PREV, 1)
        ).build()

        val playPauseAction = Notification.Action.Builder(
            Icon.createWithResource(
                this,
                if (state.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            ),
            getString(if (state.isPlaying) R.string.cd_pause else R.string.cd_play),
            serviceActionIntent(ACTION_PLAY_PAUSE, 2)
        ).build()

        val nextAction = Notification.Action.Builder(
            Icon.createWithResource(this, android.R.drawable.ic_media_next),
            getString(R.string.cd_next),
            serviceActionIntent(ACTION_NEXT, 3)
        ).build()

        val stopAction = Notification.Action.Builder(
            Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
            getString(R.string.cd_close),
            serviceActionIntent(ACTION_STOP, 4)
        ).build()

        val largeIcon = track?.let {
            runCatching { BitmapFactory.decodeResource(resources, it.coverRes) }.getOrNull()
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(R.drawable.ic_stat_pulseplay)
            .setContentTitle(track?.title ?: getString(R.string.app_name))
            .setContentText(track?.let { "${it.artist} • ${it.moodTagTh}" } ?: getString(R.string.featured_subtitle))
            .setLargeIcon(largeIcon)
            .setContentIntent(contentPendingIntent)
            .setOngoing(state.isPlaying)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .addAction(stopAction)
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    private fun serviceActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, PulsePlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stateObserverJob?.cancel()
        serviceScope.cancel()
        mediaSession.isActive = false
        mediaSession.release()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "pulseplay_playback"
        private const val NOTIFICATION_ID = 1042

        const val ACTION_PLAY_PAUSE = "com.example.audio.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.audio.ACTION_NEXT"
        const val ACTION_PREV = "com.example.audio.ACTION_PREV"
        const val ACTION_STOP = "com.example.audio.ACTION_STOP"
        const val ACTION_REFRESH = "com.example.audio.ACTION_REFRESH"

        fun updateOrDowngrade(context: Context) {
            val intent = Intent(context, PulsePlaybackService::class.java).apply {
                action = ACTION_REFRESH
            }
            runCatching { context.startService(intent) }
        }

        fun stopService(context: Context) {
            runCatching { context.stopService(Intent(context, PulsePlaybackService::class.java)) }
        }
    }
}
