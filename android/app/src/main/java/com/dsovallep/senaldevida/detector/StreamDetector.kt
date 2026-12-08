package com.dsovallep.senaldevida.detector

import kotlin.math.roundToInt
import kotlin.math.sqrt

/** What the detector decided for one 2 s window, with the numbers behind the decision. */
data class WindowResult(
    val index: Int,
    val startS: Double,
    val touches: Int,
    val impulse: Double,
    val power: Double,
    val freqHz: Double,
    val rule: Rule,
)

/**
 * The detector of analysis/rules.py, fed one sample at a time instead of one finished recording.
 *
 * Times are in seconds on the sensor clock; touch times must already be on that clock. Not thread
 * safe: call everything from one thread.
 *
 * Each step matches the Python code:
 * - windows of n = round(2 fs) consecutive samples, counted from the first sample;
 * - movement = size of the acceleration minus its 51-sample centred average (movement());
 * - each touch gets the impulse ratio: peak of the movement within 100 ms of the touch over the
 *   median of the 500 ms before that (impulse_ratio()), and touches in the first 0.6 s are left
 *   out because they have no calm before them;
 * - each window keeps the strongest impulse of its touches (features()), then classify() decides.
 *
 * A window is answered once [LATE_S] seconds of samples have arrived after it, so that the
 * impulse of a touch at its very end, and the movement around it, are known.
 */
class StreamDetector(val fs: Double, private val th: Thresholds = Thresholds.FROZEN) {
    val n = (WindowMath.WINDOW_S * fs).roundToInt()

    private val t = Series()
    private val axes = Array(3) { Series() }
    private val movement = Series()
    private var firstTime = Double.NaN
    private var count = 0          // samples received
    private var nextWindow = 0     // the first window not answered yet
    private val waiting = ArrayList<Double>()      // touches whose impulse is not known yet
    private val measured = ArrayList<DoubleArray>() // [touch time, impulse]

    fun addTouch(time: Double) {
        waiting += time
    }

    fun addSample(time: Double, x: Double, y: Double, z: Double): List<WindowResult> {
        if (count == 0) firstTime = time
        t.add(time)
        axes[0].add(x); axes[1].add(y); axes[2].add(z)
        count++
        while (movement.size + HALF < count) addMovement(clampEnd = false)
        measureTouches()
        val done = ArrayList<WindowResult>()
        while (count > (nextWindow + 1) * n && t[count - 1] >= t[(nextWindow + 1) * n] + LATE_S) {
            done += answer(nextWindow, t[(nextWindow + 1) * n])
        }
        dropOldSamples()
        return done
    }

    /**
     * Answers the windows that are complete when a finished recording ends. The edges are treated
     * as in Python: the movement repeats the last sample, and the last window ends at its own
     * last sample. Only for checking against recordings; the live detector never ends this way.
     */
    fun finish(): List<WindowResult> {
        while (movement.size < count) addMovement(clampEnd = true)
        measureTouches()
        val done = ArrayList<WindowResult>()
        while ((nextWindow + 1) * n <= count) {
            val last = (nextWindow + 2) * n > count
            val end = if (last) t[(nextWindow + 1) * n - 1] else t[(nextWindow + 1) * n]
            done += answer(nextWindow, end)
        }
        return done
    }

    private fun addMovement(clampEnd: Boolean) {
        val g = movement.size
        val last = if (clampEnd) count - 1 else g + HALF
        var sum = 0.0
        for (axis in axes) {
            var mean = 0.0
            // Repeating the first (or last) sample past the edge is numpy's "edge" padding.
            for (j in g - HALF..g + HALF) mean += axis[j.coerceIn(0, last)]
            mean /= BASELINE_SAMPLES
            val d = axis[g] - mean
            sum += d * d
        }
        movement.add(sqrt(sum))
    }

    /** Computes the impulse of every waiting touch whose movement is already known. */
    private fun measureTouches() {
        if (movement.size == 0) return
        val known = t[movement.size - 1]
        val it = waiting.iterator()
        while (it.hasNext()) {
            val touch = it.next()
            when {
                touch <= firstTime + MARGIN_S -> it.remove()  // no calm before it to compare with
                known > touch + PEAK_S -> {
                    measured += doubleArrayOf(touch, impulseRatio(touch))
                    it.remove()
                }
            }
        }
    }

    private fun impulseRatio(touch: Double): Double {
        var peak = 0.0
        val calm = ArrayList<Double>()
        for (g in movement.first until movement.size) {
            val time = t[g]
            if (time >= touch - PEAK_S && time <= touch + PEAK_S) peak = maxOf(peak, movement[g])
            if (time >= touch - MARGIN_S && time < touch - PEAK_S) calm += movement[g]
        }
        if (calm.isEmpty()) return 0.0
        return peak / WindowMath.median(calm.toDoubleArray())
    }

    private fun answer(w: Int, end: Double): WindowResult {
        val start = t[w * n]
        val inside = measured.filter { it[0] >= start && it[0] < end }
        measured.removeAll { it[0] < end }
        waiting.removeAll { it < end }  // too late: the window is answered
        val centered = WindowMath.removeMeans(Array(3) { a -> DoubleArray(n) { axes[a][w * n + it] } })
        val impulse = inside.maxOfOrNull { it[1] } ?: 0.0
        val power = WindowMath.power(centered)
        val freq = WindowMath.dominantHz(centered, fs)
        nextWindow = w + 1
        return WindowResult(w, start, inside.size, impulse, power, freq, classify(impulse, power, freq, th))
    }

    /** Keeps one second before the next window: enough for the calm before its first touch. */
    private fun dropOldSamples() {
        val keep = nextWindow * n - fs.roundToInt()
        if (keep - t.first < 20 * n) return  // copy rarely, not after every sample
        t.dropBefore(keep)
        axes.forEach { it.dropBefore(keep) }
        movement.dropBefore(keep)
    }

    companion object {
        const val BASELINE_SAMPLES = 51
        const val HALF = BASELINE_SAMPLES / 2
        const val PEAK_S = 0.1
        const val MARGIN_S = 0.6
        const val LATE_S = 0.3
    }
}

/** A growing list of numbers that can forget its oldest part. Indices never change. */
private class Series {
    private var data = DoubleArray(4096)
    var first = 0
        private set
    var size = 0  // one past the last index
        private set

    operator fun get(i: Int): Double {
        require(i in first until size) { "Index $i not kept (kept $first until $size)" }
        return data[i - first]
    }

    fun add(v: Double) {
        if (size - first == data.size) data = data.copyOf(data.size * 2)
        data[size - first] = v
        size++
    }

    fun dropBefore(i: Int) {
        if (i <= first) return
        val drop = minOf(i, size) - first
        data.copyInto(data, 0, drop, size - first)
        first += drop
    }
}
