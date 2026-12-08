package com.dsovallep.senaldevida.detector

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The numbers of one 2 s window. Each function matches one in analysis/signals.py. */
object WindowMath {
    const val WINDOW_S = 2.0
    const val MIN_HZ = 0.5

    /** Each axis minus its own mean over the window, so gravity and a fixed tilt disappear. */
    fun removeMeans(axes: Array<DoubleArray>): Array<DoubleArray> = Array(axes.size) { a ->
        val mean = axes[a].average()
        DoubleArray(axes[a].size) { axes[a][it] - mean }
    }

    /** Mean power of the window, summed over the axes: power() in signals.py. */
    fun power(centered: Array<DoubleArray>): Double {
        val n = centered[0].size
        var sum = 0.0
        for (axis in centered) for (v in axis) sum += v * v
        return sum / n
    }

    /**
     * The strongest frequency at or above [MIN_HZ]: spectrum() and dominant_hz() in signals.py.
     *
     * A plain DFT is used: about 400 samples is small enough, and n need not be a power of two.
     * Only which bin is the largest matters, so the constant scale of the spectrum is left out;
     * the halving of the last bin is kept because it can change the winner.
     */
    fun dominantHz(centered: Array<DoubleArray>, fs: Double): Double {
        val n = centered[0].size
        val hann = DoubleArray(n) { 0.5 - 0.5 * cos(2 * PI * it / (n - 1)) }  // numpy's hanning
        val cosT = DoubleArray(n) { cos(2 * PI * it / n) }
        val sinT = DoubleArray(n) { sin(2 * PI * it / n) }
        var best = -1.0
        var bestK = 0
        for (k in 0..n / 2) {
            if (k * fs / n < MIN_HZ) continue
            var p = 0.0
            for (axis in centered) {
                var re = 0.0
                var im = 0.0
                var idx = 0  // (j * k) mod n, kept small so the tables can be used
                for (j in 0 until n) {
                    val v = axis[j] * hann[j]
                    re += v * cosT[idx]
                    im -= v * sinT[idx]
                    idx += k
                    if (idx >= n) idx -= n
                }
                p += re * re + im * im
            }
            if (n % 2 == 0 && k == n / 2) p /= 2
            if (p > best) { best = p; bestK = k }  // ">" keeps the first maximum, like argmax
        }
        return bestK * fs / n
    }

    /** Median as numpy computes it: the mean of the two middle values when the count is even. */
    fun median(values: DoubleArray): Double {
        val s = values.sortedArray()
        val h = s.size / 2
        return if (s.size % 2 == 1) s[h] else (s[h - 1] + s[h]) / 2
    }
}
