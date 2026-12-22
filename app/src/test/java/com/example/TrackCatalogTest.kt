package com.example

import com.example.audio.ProceduralTrackGenerator
import com.example.model.AtmosphereChoice
import com.example.model.EqProfile
import com.example.model.MixerPreset
import com.example.model.MoodCategory
import com.example.model.SoundStylePreference
import com.example.model.TrackCatalog
import com.example.model.UserSoundProfile
import com.example.model.VolumeComfortLevel
import com.example.model.WorkFocusType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackCatalogTest {

    @Test
    fun catalog_hasUniqueIdsAndValidDurations() {
        val ids = TrackCatalog.tracks.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(TrackCatalog.tracks.size >= 14)
        TrackCatalog.tracks.forEach { track ->
            assertTrue("Expected long-form session >= 15 min", track.durationSec >= 900)
            assertTrue(track.recipe.chordProgression.isNotEmpty())
        }
    }

    @Test
    fun playlists_referenceValidTracks() {
        TrackCatalog.playlists.forEach { playlist ->
            assertTrue(playlist.trackIds.isNotEmpty())
            playlist.trackIds.forEach { id ->
                assertNotNull("Missing track $id", TrackCatalog.findTrack(id))
            }
        }
    }

    @Test
    fun mixerPresets_haveValidBounds() {
        MixerPreset.entries.forEach { preset ->
            val l = preset.levels
            assertTrue(l.musicVolume in 0f..1f)
            assertTrue(l.rainVolume in 0f..1f)
            assertTrue(l.vinylVolume in 0f..1f)
            assertTrue(l.oceanVolume in 0f..1f)
            assertTrue(l.fireplaceVolume in 0f..1f)
        }
    }

    @Test
    fun proceduralGenerator_createsValidTracksAcrossAllMoods() {
        MoodCategory.entries.forEachIndexed { idx, mood ->
            val (track, mix) = ProceduralTrackGenerator.generate(mood, seed = 1000 + idx)
            assertTrue(track.title.isNotBlank())
            assertTrue(track.durationSec >= 900)
            assertTrue(track.recipe.chordProgression.isNotEmpty())
            assertTrue(mix.musicVolume in 0f..1f)
        }
    }

    @Test
    fun proceduralGenerator_tailorsTrackAndSafeAudioToUserProfile() {
        val tradingProfile = UserSoundProfile(
            workType = WorkFocusType.TRADING,
            style = SoundStylePreference.PIANO_HARP,
            comfortLevel = VolumeComfortLevel.EAR_SAFE_SOFT,
            atmosphere = AtmosphereChoice.RAIN
        )
        val spec = ProceduralTrackGenerator.generateForProfile(tradingProfile, seed = 42)
        assertTrue(spec.track.recipe.bpm in WorkFocusType.TRADING.preferredBpmRange)
        assertTrue(spec.track.recipe.voice in SoundStylePreference.PIANO_HARP.voices)
        assertEquals(EqProfile.WARM, spec.eqProfile)
        assertTrue(spec.mixLevels.rainVolume > 0f)
        assertTrue(spec.mixLevels.alphaFocusPulse)

        WorkFocusType.entries.forEachIndexed { wIdx, work ->
            SoundStylePreference.entries.forEachIndexed { sIdx, style ->
                val profile = UserSoundProfile(
                    workType = work,
                    style = style,
                    comfortLevel = VolumeComfortLevel.RELAXED_NORMAL,
                    atmosphere = AtmosphereChoice.OCEAN
                )
                val generated = ProceduralTrackGenerator.generateForProfile(profile, seed = 500 + wIdx * 10 + sIdx)
                assertTrue(generated.track.recipe.bpm in work.preferredBpmRange)
                assertTrue(generated.track.recipe.voice in style.voices)
                assertEquals(work.defaultMood, generated.track.mood)
                assertTrue(generated.mixLevels.oceanVolume > 0f)
            }
        }
    }
}
