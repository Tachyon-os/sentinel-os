package dev.tachyon.sentinel.data

import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

enum class VizStyle { BARS, MIRROR, WAVE, RING, PULSE, DOTS }

/** BEAT follows the music's playback with no permission; LIVE reads the real sound (microphone permission). */
enum class VizSource { BEAT, LIVE }

enum class VizGain(val k: Float) { LOW(.7f), MID(1f), HIGH(1.4f) }

/** ACCENT bars, TEXT-colored bars, or DUAL: text color with accent peaks. */
enum class VizColor { ACCENT, TEXT, DUAL }

/** Levels when no real audio is read: a 128 BPM kick in the lows, shimmer in the highs; near flat when paused. */
fun beatLevels(t: Double, n: Int, playing: Boolean): FloatArray = FloatArray(n) { i ->
    if (!playing) return@FloatArray .06f
    val kick = exp(-((t * 128 / 60) % 1.0) * 4).toFloat()
    val low = (1f - i.toFloat() / n).pow(1.5f)
    val shimmer = ((sin(t * (3 + i * .7) + i * 1.3) + 1) / 2).toFloat() * .35f
    (.12f + .6f * kick * low + shimmer).coerceIn(0f, 1f)
}

/**
 * Android's Visualizer FFT (bytes: r0, r[n/2], then re/im pairs) folded into [n] log-spaced bands, 0..1.
 * Log spacing gives bass and voice their own bands instead of crowding them into the first few.
 */
fun fftToBands(fft: ByteArray, n: Int, gain: Float = 1f): FloatArray {
    val bins = fft.size / 2
    val mag = FloatArray(bins) { k -> if (k == 0) kotlin.math.abs(fft[0].toFloat()) else hypot(fft[2 * k].toFloat(), fft[2 * k + 1].toFloat()) }
    val top = ln(bins.toDouble())
    return FloatArray(n) { b ->
        val from = exp(top * b / n).toInt().coerceIn(1, bins - 1); val to = exp(top * (b + 1) / n).toInt().coerceIn(from + 1, bins)
        val peak = (from until to).maxOf { mag[it] }
        (ln(1f + peak) / ln(1f + 128f) * gain).coerceIn(0f, 1f)
    }
}

/** True when the read audio has nothing in it: zeros or a whisper of noise, never real music. */
fun isSilent(bands: FloatArray) = bands.all { it < .2f }

/** Fast rise, slow fall, so bars snap up with a hit and settle back down. */
fun smooth(prev: FloatArray, next: FloatArray, rise: Float = .6f, fall: Float = .15f): FloatArray =
    FloatArray(next.size) { i -> val p = prev.getOrElse(i) { 0f }; p + (next[i] - p) * if (next[i] > p) rise else fall }
