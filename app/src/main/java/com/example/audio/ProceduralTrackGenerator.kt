package com.example.audio

import com.example.R
import com.example.model.AmbientMixLevels
import com.example.model.AtmosphereChoice
import com.example.model.EqProfile
import com.example.model.MoodCategory
import com.example.model.SoundStylePreference
import com.example.model.SynthRecipe
import com.example.model.SynthVoice
import com.example.model.Track
import com.example.model.UserSoundProfile
import com.example.model.VolumeComfortLevel
import com.example.model.WorkFocusType
import kotlin.random.Random

data class ProfileSessionSpec(
    val track: Track,
    val mixLevels: AmbientMixLevels,
    val eqProfile: EqProfile
)

/**
 * Generates fresh, harmonically sound procedural tracks and atmosphere mixes on-device
 * so users never run out of new soundscapes while working under stress.
 */
object ProceduralTrackGenerator {

    private val progressions = listOf(
        // Warm Major 7th / Minor 7th lo-fi turnaround
        listOf(listOf(0, 4, 7, 11), listOf(9, 12, 16, 19), listOf(5, 9, 12, 16), listOf(7, 11, 14, 17)),
        // Melancholic minor 9th chill
        listOf(listOf(0, 3, 7, 10), listOf(5, 8, 12, 15), listOf(2, 5, 9, 12), listOf(7, 10, 14, 17)),
        // Floating Sus2 / Add9 focus
        listOf(listOf(0, 2, 7, 12), listOf(5, 7, 12, 16), listOf(9, 11, 16, 19), listOf(7, 9, 14, 19)),
        // Deep calm ambient fourths
        listOf(listOf(0, 7, 12, 16), listOf(5, 12, 17, 21), listOf(7, 12, 14, 19), listOf(0, 4, 7, 14))
    )

    private val poeticPrefixes = listOf(
        "Silent", "Amber", "Misty", "Calm", "Velvet", "Clear", "Soft", "Lunar", "Still", "Gentle"
    )
    private val poeticNouns = listOf(
        "Breeze", "Horizon", "Lantern", "Drift", "Sanctuary", "Rain", "Pulse", "Harbor", "Cloud", "Focus"
    )

    fun generate(mood: MoodCategory, seed: Int = Random.nextInt()): Pair<Track, AmbientMixLevels> {
        val rng = Random(seed)
        val resolvedMood = if (mood == MoodCategory.ALL) MoodCategory.FOCUS else mood

        val (voicePool, bpmRange, coverRes, mixLevels) = when (resolvedMood) {
            MoodCategory.FOCUS -> Quad(
                listOf(SynthVoice.NIGHT_PLUCK, SynthVoice.ACOUSTIC_HARP, SynthVoice.LOFI_RHODES),
                76..92,
                R.drawable.img_hero_stage,
                AmbientMixLevels(musicVolume = 0.85f, rainVolume = 0.28f, alphaFocusPulse = true)
            )
            MoodCategory.CHILL -> Quad(
                listOf(SynthVoice.LOFI_RHODES, SynthVoice.CHILL_BASS, SynthVoice.ACOUSTIC_HARP),
                70..84,
                R.drawable.img_cover_lofi,
                AmbientMixLevels(musicVolume = 0.82f, rainVolume = 0.35f, vinylVolume = 0.22f)
            )
            MoodCategory.ELECTRONIC -> Quad(
                listOf(SynthVoice.SYNTHWAVE_ARP, SynthVoice.NIGHT_PLUCK),
                98..116,
                R.drawable.img_cover_synth,
                AmbientMixLevels(musicVolume = 0.88f, alphaFocusPulse = true)
            )
            MoodCategory.RELAX -> Quad(
                listOf(SynthVoice.AMBIENT_PAD, SynthVoice.WARM_PIANO_DRONE, SynthVoice.ACOUSTIC_HARP),
                56..68,
                R.drawable.img_cover_ambient,
                AmbientMixLevels(musicVolume = 0.72f, oceanVolume = 0.48f, fireplaceVolume = 0.18f)
            )
            MoodCategory.NIGHT -> Quad(
                listOf(SynthVoice.WARM_PIANO_DRONE, SynthVoice.LOFI_RHODES, SynthVoice.CHILL_BASS),
                64..76,
                R.drawable.img_cover_lofi,
                AmbientMixLevels(musicVolume = 0.78f, vinylVolume = 0.24f, fireplaceVolume = 0.38f)
            )
            MoodCategory.ALL -> Quad(
                listOf(SynthVoice.LOFI_RHODES),
                72..82,
                R.drawable.img_hero_stage,
                AmbientMixLevels()
            )
        }

        val voice = voicePool[rng.nextInt(voicePool.size)]
        val bpm = rng.nextInt(bpmRange.first, bpmRange.last + 1)
        val rootMidi = rng.nextInt(50, 62)
        val prog = progressions[rng.nextInt(progressions.size)]
        val durationSec = listOf(900, 1200, 1500)[rng.nextInt(3)]
        val title = "${poeticPrefixes[rng.nextInt(poeticPrefixes.size)]} ${poeticNouns[rng.nextInt(poeticNouns.size)]}"

        val track = Track(
            id = "gen_${resolvedMood.name.lowercase()}_${seed and 0xFFFF}",
            title = title,
            artist = "PulsePlay Live Studio",
            mood = resolvedMood,
            moodTagTh = "${resolvedMood.labelTh} • แต่งสด ${durationSec / 60} นาที",
            descriptionTh = "สุ่มแต่งทำนองและคอร์ดใหม่เฉพาะรอบนี้เพื่อลดความจำเจระหว่างทำงาน",
            coverRes = coverRes,
            durationSec = durationSec,
            isTrending = false,
            recipe = SynthRecipe(
                rootMidi = rootMidi,
                chordProgression = prog,
                bpm = bpm,
                voice = voice,
                durationSec = durationSec
            )
        )

        return track to mixLevels
    }

    fun generateForProfile(profile: UserSoundProfile, seed: Int = Random.nextInt()): ProfileSessionSpec {
        val rng = Random(seed)
        val voicePool = profile.style.voices
        val voice = voicePool[rng.nextInt(voicePool.size)]
        val bpmRange = profile.workType.preferredBpmRange
        val bpm = rng.nextInt(bpmRange.first, bpmRange.last + 1)
        val rootMidi = when (profile.workType) {
            WorkFocusType.TRADING -> rng.nextInt(50, 56)
            WorkFocusType.RELAX_REST -> rng.nextInt(48, 55)
            WorkFocusType.DEEP_WORK -> rng.nextInt(52, 58)
            WorkFocusType.CREATIVE -> rng.nextInt(55, 62)
        }
        val prog = when (profile.workType) {
            WorkFocusType.TRADING -> progressions[2]
            WorkFocusType.RELAX_REST -> progressions[3]
            WorkFocusType.DEEP_WORK -> progressions[0]
            WorkFocusType.CREATIVE -> progressions[rng.nextInt(2)]
        }

        val durationSec = when (profile.workType) {
            WorkFocusType.TRADING -> 1500
            WorkFocusType.DEEP_WORK -> 1500
            WorkFocusType.CREATIVE -> 1200
            WorkFocusType.RELAX_REST -> 1200
        }

        val coverRes = when (profile.style) {
            SoundStylePreference.WARM_LOFI -> R.drawable.img_cover_lofi
            SoundStylePreference.PIANO_HARP -> R.drawable.img_hero_stage
            SoundStylePreference.SOFT_SYNTH -> R.drawable.img_cover_synth
            SoundStylePreference.PURE_AMBIENT -> R.drawable.img_cover_ambient
        }

        val baseMusicVol = when (profile.comfortLevel) {
            VolumeComfortLevel.EAR_SAFE_SOFT -> 0.72f
            VolumeComfortLevel.RELAXED_NORMAL -> 0.80f
            VolumeComfortLevel.FOCUSED_CLEAR -> 0.86f
        }

        val mixLevels = when (profile.atmosphere) {
            AtmosphereChoice.RAIN -> AmbientMixLevels(
                musicVolume = baseMusicVol,
                rainVolume = 0.36f,
                alphaFocusPulse = profile.workType.recommendAlphaPulse
            )
            AtmosphereChoice.VINYL -> AmbientMixLevels(
                musicVolume = baseMusicVol,
                vinylVolume = 0.28f,
                alphaFocusPulse = profile.workType.recommendAlphaPulse
            )
            AtmosphereChoice.OCEAN -> AmbientMixLevels(
                musicVolume = baseMusicVol * 0.94f,
                oceanVolume = 0.44f,
                alphaFocusPulse = profile.workType.recommendAlphaPulse
            )
            AtmosphereChoice.FIREPLACE -> AmbientMixLevels(
                musicVolume = baseMusicVol * 0.95f,
                fireplaceVolume = 0.40f,
                alphaFocusPulse = profile.workType.recommendAlphaPulse
            )
            AtmosphereChoice.NONE -> AmbientMixLevels(
                musicVolume = baseMusicVol,
                alphaFocusPulse = profile.workType.recommendAlphaPulse
            )
        }

        val title = when (profile.workType) {
            WorkFocusType.TRADING -> "Steady Chart ${poeticNouns[rng.nextInt(poeticNouns.size)]}"
            WorkFocusType.DEEP_WORK -> "Deep Flow ${poeticNouns[rng.nextInt(poeticNouns.size)]}"
            WorkFocusType.CREATIVE -> "Bright Spark ${poeticNouns[rng.nextInt(poeticNouns.size)]}"
            WorkFocusType.RELAX_REST -> "Soft ${poeticNouns[rng.nextInt(poeticNouns.size)]} Rest"
        }

        val moodTag = "${profile.workType.labelTh} • ${profile.comfortLevel.labelTh}"
        val description = "ปรับจูนแนว${profile.style.labelTh} ผสม${profile.atmosphere.labelTh} " +
            "และคุมความดังระดับ${profile.comfortLevel.labelTh}เพื่อไม่ให้ล้าแก้วหู"

        val track = Track(
            id = "gen_profile_${profile.workType.name.lowercase()}_${seed and 0xFFFF}",
            title = title,
            artist = "PulsePlay Custom Match",
            mood = profile.workType.defaultMood,
            moodTagTh = moodTag,
            descriptionTh = description,
            coverRes = coverRes,
            durationSec = durationSec,
            isTrending = false,
            recipe = SynthRecipe(
                rootMidi = rootMidi,
                chordProgression = prog,
                bpm = bpm,
                voice = voice,
                durationSec = durationSec
            )
        )

        return ProfileSessionSpec(
            track = track,
            mixLevels = mixLevels,
            eqProfile = profile.comfortLevel.recommendedEq
        )
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
