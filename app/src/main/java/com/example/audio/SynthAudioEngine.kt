package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.AmbientMixLevels
import com.example.model.EqProfile
import com.example.model.SynthVoice
import com.example.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Real-time streaming procedural audio engine using Android AudioTrack.
 * Mixes evolving long-form music with 4 simultaneous ambient layers (Rain, Vinyl, Ocean, Fireplace),
 * optional Alpha focus pulse, and real-time software EQ filters with zero cache storage.
 */
class SynthAudioEngine(@Suppress("UNUSED_PARAMETER") context: Context) {

    private val sampleRate = 22050
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val trackLock = Any()

    private var audioTrack: AudioTrack? = null
    private var streamJob: Job? = null

    private val activeTrackRef = AtomicReference<Track?>(null)
    private val eqProfileRef = AtomicReference(EqProfile.BALANCED)
    private val mixLevelsRef = AtomicReference(AmbientMixLevels())

    private val isPlayingFlag = AtomicBoolean(false)
    private val currentSamplePos = AtomicLong(0L)
    private val totalSamplesRef = AtomicLong(0L)
    private val streamGeneration = AtomicInteger(0)

    @Volatile
    private var duckMultiplier: Float = 1.0f

    @Volatile
    private var earSafeGain: Float = 0.66f

    private var onTrackCompletion: (() -> Unit)? = null

    fun setOnCompletionListener(listener: () -> Unit) {
        onTrackCompletion = listener
    }

    suspend fun prepareAndPlay(track: Track, autoPlay: Boolean = true): Result<Int> =
        withContext(Dispatchers.Main) {
            runCatching {
                stopStreamInternal()
                activeTrackRef.set(track)
                val totalSamples = track.recipe.durationSec.toLong() * sampleRate
                totalSamplesRef.set(totalSamples)
                currentSamplePos.set(0L)

                if (autoPlay) {
                    startStreamInternal()
                }
                track.recipe.durationSec * 1000
            }
        }

    fun play() {
        if (activeTrackRef.get() == null) return
        if (!isPlayingFlag.get()) {
            startStreamInternal()
        }
    }

    fun pause() {
        streamGeneration.incrementAndGet()
        isPlayingFlag.set(false)
        streamJob?.cancel()
        streamJob = null
        synchronized(trackLock) {
            runCatching {
                audioTrack?.pause()
                audioTrack?.flush()
            }
        }
    }

    fun seekTo(positionMs: Int) {
        val totalSamples = totalSamplesRef.get()
        if (totalSamples <= 0L) return
        val targetSample = ((positionMs.toLong().coerceAtLeast(0L) * sampleRate) / 1000L)
            .coerceIn(0L, totalSamples - 1L)
        currentSamplePos.set(targetSample)
        synchronized(trackLock) {
            runCatching { audioTrack?.flush() }
        }
    }

    fun getCurrentPositionMs(): Int {
        val posSamples = currentSamplePos.get()
        return ((posSamples * 1000L) / sampleRate).toInt()
    }

    fun getDurationMs(): Int {
        val total = totalSamplesRef.get()
        return ((total * 1000L) / sampleRate).toInt()
    }

    fun isPlaying(): Boolean = isPlayingFlag.get()

    fun applyEqProfile(profile: EqProfile) {
        eqProfileRef.set(profile)
    }

    fun updateMixLevels(levels: AmbientMixLevels) {
        mixLevelsRef.set(levels)
    }

    fun setDucking(ducked: Boolean) {
        duckMultiplier = if (ducked) 0.32f else 1.0f
    }

    fun setEarSafeGain(gain: Float) {
        earSafeGain = gain.coerceIn(0.30f, 1.0f)
    }

    fun playFocusCompleteChime() {
        engineScope.launch {
            runCatching {
                val durationSec = 1.8
                val count = (sampleRate * durationSec).toInt()
                val buf = ShortArray(count)
                val freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    var sum = 0.0
                    for ((idx, f) in freqs.withIndex()) {
                        val delayStart = idx * 0.12
                        if (t >= delayStart) {
                            val dt = t - delayStart
                            sum += sin(2.0 * PI * f * dt) * exp(-dt * 2.4) * 0.22
                        }
                    }
                    val safeChimeScale = 0.7 * earSafeGain.toDouble()
                    buf[i] = (tanh(sum) * Short.MAX_VALUE * safeChimeScale).toInt().toShort()
                }
                val chimeTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buf.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                chimeTrack.write(buf, 0, buf.size)
                chimeTrack.play()
                kotlinx.coroutines.delay(1900L)
                chimeTrack.stop()
                chimeTrack.release()
            }
        }
    }

    fun release() {
        stopStreamInternal()
        engineScope.cancel()
    }

    private fun stopStreamInternal() {
        streamGeneration.incrementAndGet()
        isPlayingFlag.set(false)
        streamJob?.cancel()
        streamJob = null
        synchronized(trackLock) {
            runCatching {
                audioTrack?.pause()
                audioTrack?.flush()
                audioTrack?.release()
            }
            audioTrack = null
        }
    }

    private fun ensureAudioTrack(): AudioTrack {
        synchronized(trackLock) {
            val existing = audioTrack
            if (existing != null && existing.state == AudioTrack.STATE_INITIALIZED) {
                return existing
            }
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val created = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = created
            return created
        }
    }

    private fun startStreamInternal() {
        val track = activeTrackRef.get() ?: return
        val generation = streamGeneration.incrementAndGet()
        val player = ensureAudioTrack()
        synchronized(trackLock) {
            runCatching { player.play() }
        }
        isPlayingFlag.set(true)

        streamJob?.cancel()
        streamJob = engineScope.launch {
            val chunkSamples = 2048
            val pcmBuffer = ShortArray(chunkSamples)
            val recipe = track.recipe
            val totalSamples = totalSamplesRef.get()
            val beatDurationSec = 60.0 / recipe.bpm
            val samplesPerBeat = (beatDurationSec * sampleRate).toInt().coerceAtLeast(1)
            val beatsPerChord = 4
            val chordList = recipe.chordProgression
            val scaleOffsets = intArrayOf(12, 14, 15, 19, 22, 24, 26)

            // Per-track deterministic signature so every track has its own unique melodic contour
            val trackHash = abs(track.id.hashCode())
            val trackMelodyStride = 1 + (trackHash % 3)
            val trackSeedOffset = trackHash % scaleOffsets.size
            val arpDirectionUp = (trackHash % 2 == 0)
            val rng = Random(track.id.hashCode() xor generation)

            var eqLowState = 0.0
            var rainLp = 0.0
            var vinylLp = 0.0
            var oceanLp1 = 0.0
            var oceanLp2 = 0.0
            var fireLp = 0.0

            while (isActive && isPlayingFlag.get() && streamGeneration.get() == generation) {
                val startSample = currentSamplePos.get()
                if (startSample >= totalSamples) {
                    isPlayingFlag.set(false)
                    withContext(Dispatchers.Main) {
                        if (streamGeneration.get() == generation) {
                            onTrackCompletion?.invoke()
                        }
                    }
                    break
                }

                val samplesToWrite = minOf(chunkSamples.toLong(), totalSamples - startSample).toInt()
                val eq = eqProfileRef.get()
                val levels = mixLevelsRef.get()
                val musicGain = levels.musicVolume.toDouble()
                val rainGain = levels.rainVolume.toDouble()
                val vinylGain = levels.vinylVolume.toDouble()
                val oceanGain = levels.oceanVolume.toDouble()
                val fireGain = levels.fireplaceVolume.toDouble()
                val useAlphaPulse = levels.alphaFocusPulse
                val duck = duckMultiplier.toDouble()
                val safeMaster = earSafeGain.toDouble()

                for (idx in 0 until samplesToWrite) {
                    val samplePos = startSample + idx
                    val t = samplePos.toDouble() / sampleRate
                    val beatIndex = (samplePos / samplesPerBeat).toInt()
                    val beatPos = (samplePos % samplesPerBeat).toDouble() / samplesPerBeat
                    val phraseIndex = beatIndex / 16
                    val chordIndex = (beatIndex / beatsPerChord) % chordList.size
                    val chord = chordList[chordIndex]
                    val chordBeatProgress = ((beatIndex % beatsPerChord) + beatPos) / beatsPerChord
                    val chordEnv = sin(PI * chordBeatProgress).pow(0.45)

                    val octaveLift = if (phraseIndex % 3 == 2) 12 else 0
                    val melodyShift = (phraseIndex * trackMelodyStride + trackSeedOffset) % scaleOffsets.size

                    var signal = 0.0

                    if (musicGain > 0.01) {
                        when (recipe.voice) {
                            SynthVoice.LOFI_RHODES -> {
                                for (interval in chord) {
                                    val freq = midiToFreq(recipe.rootMidi + interval)
                                    signal += (sin(2.0 * PI * freq * t) + 0.22 * sin(4.0 * PI * freq * t)) * 0.13
                                }
                                signal *= chordEnv
                                val bassFreq = midiToFreq(recipe.rootMidi + chord.first() - 12)
                                signal += sin(2.0 * PI * bassFreq * t) * exp(-beatPos * 3.4) * 0.27

                                if ((phraseIndex + trackHash) % 2 == 1 && beatIndex % 2 == 0) {
                                    val note = scaleOffsets[(beatIndex * trackMelodyStride + melodyShift) % scaleOffsets.size]
                                    val sparkleFreq = midiToFreq(recipe.rootMidi + note)
                                    signal += sin(2.0 * PI * sparkleFreq * t) * exp(-beatPos * 4.5) * 0.11
                                }
                                if (beatIndex % 2 == 0 && beatPos < 0.20) {
                                    val kickFreq = 92.0 * exp(-beatPos * 18.0) + 38.0
                                    signal += sin(2.0 * PI * kickFreq * t) * exp(-beatPos * 16.0) * 0.28
                                }
                                if (beatIndex % 2 == 1 && beatPos < 0.15) {
                                    signal += (rng.nextDouble() * 2.0 - 1.0) * exp(-beatPos * 24.0) * 0.09
                                }
                            }

                            SynthVoice.SYNTHWAVE_ARP -> {
                                for (interval in chord) {
                                    val freq = midiToFreq(recipe.rootMidi + interval)
                                    signal += sin(2.0 * PI * freq * t) * 0.11
                                }
                                signal *= (0.6 + 0.4 * chordEnv)
                                val rawStep = (beatPos * 4.0).toInt() % chord.size
                                val subStep = if (arpDirectionUp) rawStep else (chord.size - 1 - rawStep)
                                val subPos = (beatPos * 4.0) % 1.0
                                val arpFreq = midiToFreq(recipe.rootMidi + chord[subStep] + 12 + (octaveLift / 2))
                                val arpEnv = exp(-subPos * 4.3)
                                signal += (sin(2.0 * PI * arpFreq * t) + 0.36 * sin(4.0 * PI * arpFreq * t)) * arpEnv * 0.17
                                val bassFreq = midiToFreq(recipe.rootMidi + chord.first() - 12)
                                signal += sin(2.0 * PI * bassFreq * t) * exp(-subPos * 3.0) * 0.25
                            }

                            SynthVoice.AMBIENT_PAD -> {
                                for ((cIdx, interval) in chord.withIndex()) {
                                    val freq = midiToFreq(recipe.rootMidi + interval)
                                    val detune = 1.0 + (cIdx - 1.5) * 0.0025
                                    val shimmer = 0.5 + 0.5 * sin(2.0 * PI * 0.16 * t + cIdx)
                                    signal += sin(2.0 * PI * freq * detune * t) * (0.14 + 0.05 * shimmer)
                                }
                                signal *= chordEnv
                                if (beatIndex % 4 == (trackHash % 4)) {
                                    val bellNote = chord[(phraseIndex + beatIndex + trackSeedOffset) % chord.size] + 12
                                    val bellFreq = midiToFreq(recipe.rootMidi + bellNote)
                                    signal += sin(2.0 * PI * bellFreq * t) * exp(-chordBeatProgress * 3.8) * 0.13
                                }
                            }

                            SynthVoice.NIGHT_PLUCK -> {
                                for (interval in chord) {
                                    val freq = midiToFreq(recipe.rootMidi + interval)
                                    signal += sin(2.0 * PI * freq * t) * 0.10 * chordEnv
                                }
                                val step = (beatPos * 2.0).toInt()
                                val stepPos = (beatPos * 2.0) % 1.0
                                val noteOffset = scaleOffsets[(beatIndex * trackMelodyStride + step + melodyShift) % scaleOffsets.size]
                                val pluckFreq = midiToFreq(recipe.rootMidi + noteOffset)
                                signal += (sin(2.0 * PI * pluckFreq * t) + 0.28 * sin(6.0 * PI * pluckFreq * t)) *
                                    exp(-stepPos * 5.0) * 0.21
                                val bassFreq = midiToFreq(recipe.rootMidi + chord.first() - 12)
                                signal += sin(2.0 * PI * bassFreq * t) * 0.19
                            }

                            SynthVoice.CHILL_BASS -> {
                                for (interval in chord) {
                                    val freq = midiToFreq(recipe.rootMidi + interval)
                                    signal += sin(2.0 * PI * freq * t) * 0.12 * chordEnv
                                }
                                val bassFreq = midiToFreq(recipe.rootMidi + chord.first() - 12)
                                val subBeats = if (arpDirectionUp) 2.0 else 3.0
                                val grooveEnv = exp(-((beatPos * subBeats) % 1.0) * 3.0)
                                signal += (sin(2.0 * PI * bassFreq * t) + 0.28 * sin(4.0 * PI * bassFreq * t)) *
                                    grooveEnv * 0.27
                                if (beatIndex % 2 == 1 && beatPos < 0.14) {
                                    signal += (rng.nextDouble() * 2.0 - 1.0) * exp(-beatPos * 26.0) * 0.08
                                }
                            }

                            SynthVoice.ACOUSTIC_HARP -> {
                                val harpStep = (beatPos * 3.0).toInt()
                                val harpSubPos = (beatPos * 3.0) % 1.0
                                val idxStep = if (arpDirectionUp) harpStep else (2 - harpStep)
                                val interval = chord[(beatIndex + idxStep + trackSeedOffset) % chord.size]
                                val noteFreq = midiToFreq(recipe.rootMidi + interval + (if (harpStep == 2) 12 else 0))
                                val stringBody = sin(2.0 * PI * noteFreq * t) +
                                    0.35 * sin(4.0 * PI * noteFreq * t) * exp(-harpSubPos * 8.0)
                                signal += stringBody * exp(-harpSubPos * 3.6) * 0.24
                                val rootFreq = midiToFreq(recipe.rootMidi + chord.first() - 12)
                                signal += sin(2.0 * PI * rootFreq * t) * chordEnv * 0.14
                            }

                            SynthVoice.WARM_PIANO_DRONE -> {
                                for ((cIdx, interval) in chord.withIndex()) {
                                    val freq = midiToFreq(recipe.rootMidi + interval)
                                    val keyDecay = exp(-chordBeatProgress * (1.8 + cIdx * 0.25))
                                    signal += (sin(2.0 * PI * freq * t) + 0.14 * sin(4.0 * PI * freq * t)) *
                                        keyDecay * 0.15
                                }
                                if (beatIndex % 2 == (trackHash % 2)) {
                                    val topNote = scaleOffsets[(beatIndex * trackMelodyStride / 2 + melodyShift) % scaleOffsets.size]
                                    val topFreq = midiToFreq(recipe.rootMidi + topNote)
                                    signal += sin(2.0 * PI * topFreq * t) * exp(-beatPos * 2.4) * 0.11
                                }
                            }
                        }

                        if (useAlphaPulse) {
                            signal *= (0.90 + 0.10 * sin(2.0 * PI * 10.0 * t))
                        }

                        val fadeInSamples = (sampleRate * 1.2).toLong()
                        val fadeOutSamples = (sampleRate * 2.0).toLong()
                        val masterFade = when {
                            samplePos < fadeInSamples -> samplePos.toDouble() / fadeInSamples
                            samplePos > totalSamples - fadeOutSamples ->
                                ((totalSamples - samplePos).coerceAtLeast(0L)).toDouble() / fadeOutSamples
                            else -> 1.0
                        }
                        signal *= masterFade * musicGain
                    }

                    eqLowState += 0.12 * (signal - eqLowState)
                    val highBand = signal - eqLowState
                    val eqSignal = when (eq) {
                        EqProfile.BALANCED -> signal
                        EqProfile.BASS_BOOST -> signal + eqLowState * 0.65
                        EqProfile.WARM -> eqLowState * 1.15 + highBand * 0.45
                        EqProfile.CRISP -> eqLowState * 0.85 + highBand * 1.35
                    }

                    var ambientSum = 0.0
                    if (rainGain > 0.01) {
                        val w = rng.nextDouble() * 2.0 - 1.0
                        rainLp = rainLp * 0.86 + w * 0.14
                        val patter = if (rng.nextDouble() < 0.0022) (rng.nextDouble() - 0.5) * 0.45 else 0.0
                        ambientSum += (rainLp * 0.52 + patter) * rainGain * 0.72
                    }
                    if (vinylGain > 0.01) {
                        val w = rng.nextDouble() * 2.0 - 1.0
                        vinylLp = vinylLp * 0.92 + w * 0.08
                        val crackle = if (rng.nextDouble() < 0.0018) (rng.nextDouble() * 2.0 - 1.0) * 0.70 else 0.0
                        ambientSum += (vinylLp * 0.24 + crackle * 0.42) * vinylGain * 0.68
                    }
                    if (oceanGain > 0.01) {
                        val w = rng.nextDouble() * 2.0 - 1.0
                        val swell = 0.30 + 0.70 * (0.5 + 0.5 * sin(2.0 * PI * 0.14 * t))
                        oceanLp1 = oceanLp1 * 0.94 + w * 0.06
                        oceanLp2 = oceanLp2 * 0.90 + oceanLp1 * 0.10
                        ambientSum += oceanLp2 * swell * 1.15 * oceanGain * 0.72
                    }
                    if (fireGain > 0.01) {
                        val w = rng.nextDouble() * 2.0 - 1.0
                        fireLp = fireLp * 0.95 + w * 0.05
                        val pop = if (rng.nextDouble() < 0.0009) (rng.nextDouble() * 2.0 - 1.0) * 0.85 else 0.0
                        val rumble = sin(2.0 * PI * 42.0 * t) * 0.06
                        ambientSum += (fireLp * 0.48 + pop * 0.55 + rumble) * fireGain * 0.75
                    }

                    val mixed = tanh((eqSignal + ambientSum) * 0.85 * duck * safeMaster)
                    pcmBuffer[idx] = (mixed * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }

                if (!isActive || !isPlayingFlag.get() || streamGeneration.get() != generation) break

                val written = synchronized(trackLock) {
                    if (!isPlayingFlag.get() || streamGeneration.get() != generation) {
                        -1
                    } else {
                        runCatching {
                            player.write(pcmBuffer, 0, samplesToWrite, AudioTrack.WRITE_BLOCKING)
                        }.getOrDefault(-1)
                    }
                }

                if (written > 0) {
                    currentSamplePos.addAndGet(written.toLong())
                } else {
                    break
                }
            }
        }
    }

    private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)
}
