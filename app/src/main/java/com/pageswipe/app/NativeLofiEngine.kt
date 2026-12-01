package com.pageswipe.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure native Android PCM synthesis engine for warm, low-passed lofi music.
 * Generates Rhodes-style electric piano seventh chords, a soft muted bass pulse,
 * and gentle low-passed rain/vinyl warmth with zero harsh high-frequency white noise.
 */
class NativeLofiEngine {
    @Volatile var isPlaying: Boolean = false
        private set
    @Volatile var mutedForFocus: Boolean = false
    @Volatile var warmFilter: Boolean = true
    @Volatile var chordVolume: Float = 0.60f
    @Volatile var pulseVolume: Float = 0.35f
    @Volatile var rainVolume: Float = 0.22f

    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    fun start() {
        if (isPlaying) return
        isPlaying = true

        audioThread = Thread {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = maxOf(minBuf, 4096)

            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            track.play()

            // Warm lofi chord progression: Cmaj7 -> Am7 -> Fmaj7 -> G6
            val progressions = arrayOf(
                doubleArrayOf(261.63, 329.63, 392.00, 493.88),
                doubleArrayOf(220.00, 261.63, 329.63, 392.00),
                doubleArrayOf(174.61, 220.00, 261.63, 349.23),
                doubleArrayOf(196.00, 246.94, 293.66, 329.63)
            )
            val bassNotes = doubleArrayOf(130.81, 110.00, 87.31, 98.00)

            val barSamples = (sampleRate * 2.8).toInt()
            var sampleCursor = 0L
            var lpState = 0.0
            var pinkB0 = 0.0
            var pinkB1 = 0.0
            var pinkB2 = 0.0
            val rng = Random(42)

            val chunk = ShortArray(1024)

            while (isPlaying) {
                for (i in chunk.indices) {
                    val totalIdx = sampleCursor + i
                    val barIndex = ((totalIdx / barSamples) % progressions.size).toInt()
                    val posInBar = (totalIdx % barSamples).toDouble() / barSamples.toDouble()
                    val tSec = totalIdx.toDouble() / sampleRate.toDouble()

                    if (mutedForFocus) {
                        chunk[i] = 0
                        continue
                    }

                    // Smooth attack + warm exponential decay envelope
                    val attack = minOf(1.0, posInBar / 0.07)
                    val decay = exp(-posInBar * 2.1)
                    val env = attack * decay

                    // Rhodes harmonic blend (fundamental + gentle 2nd harmonic)
                    val freqs = progressions[barIndex]
                    var chordSample = 0.0
                    for (f in freqs) {
                        val phase = 2.0 * PI * f * tSec
                        chordSample += sin(phase) * 0.65 + sin(phase * 2.0) * 0.14
                    }
                    chordSample = (chordSample / freqs.size) * env * chordVolume * 0.34

                    // Soft muted sub-bass pulse on beat 1 and beat 3
                    val halfPos = (posInBar * 2.0) % 1.0
                    val bassEnv = minOf(1.0, halfPos / 0.04) * exp(-halfPos * 3.8)
                    val bassFreq = bassNotes[barIndex]
                    val bassSample = sin(2.0 * PI * bassFreq * tSec) * bassEnv * pulseVolume * 0.28

                    // Filtered pink warmth (rain/vinyl bed with zero harsh highs)
                    val white = rng.nextDouble(-1.0, 1.0)
                    pinkB0 = 0.99765 * pinkB0 + white * 0.0990460
                    pinkB1 = 0.96300 * pinkB1 + white * 0.2965164
                    pinkB2 = 0.57000 * pinkB2 + white * 1.0526913
                    val pink = (pinkB0 + pinkB1 + pinkB2 + white * 0.1848) * 0.025 * rainVolume

                    val rawMix = chordSample + bassSample + pink

                    // Single-pole low-pass warmth filter
                    val alpha = if (warmFilter) 0.14 else 0.32
                    lpState += alpha * (rawMix - lpState)

                    val clamped = lpState.coerceIn(-0.92, 0.92)
                    chunk[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }
                sampleCursor += chunk.size
                try {
                    track.write(chunk, 0, chunk.size)
                } catch (_: Throwable) {
                    break
                }
            }

            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }.apply {
            name = "PageSwipe-Lofi-Thread"
            isDaemon = true
            start()
        }
    }

    fun stop() {
        isPlaying = false
        audioThread?.interrupt()
        audioThread = null
        audioTrack = null
    }
}
