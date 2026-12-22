package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AmbientMixLevels
import com.example.model.AtmosphereChoice
import com.example.model.EqProfile
import com.example.model.RepeatMode
import com.example.model.SoundStylePreference
import com.example.model.UserSoundProfile
import com.example.model.VolumeComfortLevel
import com.example.model.WorkFocusType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pulsePlayDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pulseplay_prefs"
)

data class StoredPlaybackPrefs(
    val likedTrackIds: Set<String> = emptySet(),
    val recentTrackIds: List<String> = emptyList(),
    val eqProfile: EqProfile = EqProfile.BALANCED,
    val mixLevels: AmbientMixLevels = AmbientMixLevels(),
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val totalMinutesListened: Int = 0,
    val focusSessionsCompleted: Int = 0,
    val hasCompletedOnboarding: Boolean = false,
    val soundProfile: UserSoundProfile = UserSoundProfile()
)

class UserPrefsRepository(private val context: Context) {

    private object Keys {
        val LIKED_IDS = stringSetPreferencesKey("liked_track_ids")
        val RECENT_IDS = stringPreferencesKey("recent_track_ids_csv")
        val EQ_PROFILE = stringPreferencesKey("eq_profile")
        val MUSIC_VOLUME = floatPreferencesKey("mix_music_volume")
        val RAIN_VOLUME = floatPreferencesKey("mix_rain_volume")
        val VINYL_VOLUME = floatPreferencesKey("mix_vinyl_volume")
        val OCEAN_VOLUME = floatPreferencesKey("mix_ocean_volume")
        val FIRE_VOLUME = floatPreferencesKey("mix_fireplace_volume")
        val ALPHA_PULSE = booleanPreferencesKey("mix_alpha_pulse")
        val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val TOTAL_MINUTES = intPreferencesKey("total_minutes_listened")
        val FOCUS_SESSIONS = intPreferencesKey("focus_sessions_completed")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val PROFILE_WORK = stringPreferencesKey("profile_work_type")
        val PROFILE_STYLE = stringPreferencesKey("profile_sound_style")
        val PROFILE_COMFORT = stringPreferencesKey("profile_volume_comfort")
        val PROFILE_ATMOS = stringPreferencesKey("profile_atmosphere")
    }

    val prefsFlow: Flow<StoredPlaybackPrefs> = context.pulsePlayDataStore.data.map { prefs ->
        val liked = prefs[Keys.LIKED_IDS] ?: setOf("t_midnight_signal", "t_aurora_drift")
        val recentCsv = prefs[Keys.RECENT_IDS].orEmpty()
        val recent = if (recentCsv.isBlank()) emptyList() else recentCsv.split(",").filter { it.isNotBlank() }
        val eq = prefs[Keys.EQ_PROFILE]?.let { name ->
            EqProfile.entries.find { it.name == name }
        } ?: EqProfile.BALANCED
        val mixLevels = AmbientMixLevels(
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.85f,
            rainVolume = prefs[Keys.RAIN_VOLUME] ?: 0f,
            vinylVolume = prefs[Keys.VINYL_VOLUME] ?: 0f,
            oceanVolume = prefs[Keys.OCEAN_VOLUME] ?: 0f,
            fireplaceVolume = prefs[Keys.FIRE_VOLUME] ?: 0f,
            alphaFocusPulse = prefs[Keys.ALPHA_PULSE] ?: false
        )
        val shuffle = prefs[Keys.SHUFFLE] ?: false
        val repeat = prefs[Keys.REPEAT_MODE]?.let { name ->
            RepeatMode.entries.find { it.name == name }
        } ?: RepeatMode.ALL

        val workType = prefs[Keys.PROFILE_WORK]?.let { n ->
            WorkFocusType.entries.find { it.name == n }
        } ?: WorkFocusType.DEEP_WORK
        val style = prefs[Keys.PROFILE_STYLE]?.let { n ->
            SoundStylePreference.entries.find { it.name == n }
        } ?: SoundStylePreference.WARM_LOFI
        val comfort = prefs[Keys.PROFILE_COMFORT]?.let { n ->
            VolumeComfortLevel.entries.find { it.name == n }
        } ?: VolumeComfortLevel.RELAXED_NORMAL
        val atmosphere = prefs[Keys.PROFILE_ATMOS]?.let { n ->
            AtmosphereChoice.entries.find { it.name == n }
        } ?: AtmosphereChoice.RAIN

        StoredPlaybackPrefs(
            likedTrackIds = liked,
            recentTrackIds = recent,
            eqProfile = eq,
            mixLevels = mixLevels,
            isShuffle = shuffle,
            repeatMode = repeat,
            totalMinutesListened = prefs[Keys.TOTAL_MINUTES] ?: 0,
            focusSessionsCompleted = prefs[Keys.FOCUS_SESSIONS] ?: 0,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            soundProfile = UserSoundProfile(
                workType = workType,
                style = style,
                comfortLevel = comfort,
                atmosphere = atmosphere
            )
        )
    }

    suspend fun saveSoundProfile(profile: UserSoundProfile, completedOnboarding: Boolean = true) {
        context.pulsePlayDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = completedOnboarding
            prefs[Keys.PROFILE_WORK] = profile.workType.name
            prefs[Keys.PROFILE_STYLE] = profile.style.name
            prefs[Keys.PROFILE_COMFORT] = profile.comfortLevel.name
            prefs[Keys.PROFILE_ATMOS] = profile.atmosphere.name
        }
    }

    suspend fun setOnboardingSkipped() {
        context.pulsePlayDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = true
        }
    }

    suspend fun toggleLike(trackId: String) {
        context.pulsePlayDataStore.edit { prefs ->
            val current = prefs[Keys.LIKED_IDS] ?: setOf("t_midnight_signal", "t_aurora_drift")
            val updated = if (trackId in current) current - trackId else current + trackId
            prefs[Keys.LIKED_IDS] = updated
        }
    }

    suspend fun recordRecent(trackId: String) {
        context.pulsePlayDataStore.edit { prefs ->
            val currentCsv = prefs[Keys.RECENT_IDS].orEmpty()
            val current = if (currentCsv.isBlank()) emptyList() else currentCsv.split(",").filter { it.isNotBlank() }
            val updated = (listOf(trackId) + current.filterNot { it == trackId }).take(12)
            prefs[Keys.RECENT_IDS] = updated.joinToString(",")
        }
    }

    suspend fun setEqProfile(profile: EqProfile) {
        context.pulsePlayDataStore.edit { prefs ->
            prefs[Keys.EQ_PROFILE] = profile.name
        }
    }

    suspend fun setMixLevels(levels: AmbientMixLevels) {
        context.pulsePlayDataStore.edit { prefs ->
            prefs[Keys.MUSIC_VOLUME] = levels.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.RAIN_VOLUME] = levels.rainVolume.coerceIn(0f, 1f)
            prefs[Keys.VINYL_VOLUME] = levels.vinylVolume.coerceIn(0f, 1f)
            prefs[Keys.OCEAN_VOLUME] = levels.oceanVolume.coerceIn(0f, 1f)
            prefs[Keys.FIRE_VOLUME] = levels.fireplaceVolume.coerceIn(0f, 1f)
            prefs[Keys.ALPHA_PULSE] = levels.alphaFocusPulse
        }
    }

    suspend fun setShuffle(enabled: Boolean) {
        context.pulsePlayDataStore.edit { prefs ->
            prefs[Keys.SHUFFLE] = enabled
        }
    }

    suspend fun setRepeatMode(mode: RepeatMode) {
        context.pulsePlayDataStore.edit { prefs ->
            prefs[Keys.REPEAT_MODE] = mode.name
        }
    }

    suspend fun incrementListenedMinutes(minutes: Int = 1) {
        if (minutes <= 0) return
        context.pulsePlayDataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_MINUTES] ?: 0
            prefs[Keys.TOTAL_MINUTES] = current + minutes
        }
    }

    suspend fun incrementFocusSessionsCompleted() {
        context.pulsePlayDataStore.edit { prefs ->
            val current = prefs[Keys.FOCUS_SESSIONS] ?: 0
            prefs[Keys.FOCUS_SESSIONS] = current + 1
        }
    }
}
