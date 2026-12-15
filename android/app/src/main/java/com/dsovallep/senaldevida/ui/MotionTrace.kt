package com.dsovallep.senaldevida.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.HandlerThread
import com.dsovallep.senaldevida.detector.StreamDetector
import kotlin.math.sqrt

/**
 * The last seconds of movement and the touches in them, ready to draw.
 *
 * It only feeds the little chart: the detector has its own reader and never sees this class. The
 * movement is the same quantity the detector uses (acceleration minus its 51-sample centred
 * average), so the spikes on screen are the ones it measures. All times are in nanoseconds on the
 * sensor clock.
 *
 * Samples arrive on one thread and the screen reads on another, hence the locks.
 */
class MotionTrace {
    private val window = ArrayDeque<Sample>()
    private val peaks = FloatArray(BINS)
    private val binOf = LongArray(BINS) { -1 }  // which bin each slot holds now
    private val touches = ArrayDeque<Long>()

    private class Sample(val time: Long, val x: Float, val y: Float, val z: Float)

    @Synchronized
    fun addSample(time: Long, x: Float, y: Float, z: Float) {
        window.addLast(Sample(time, x, y, z))
        if (window.size < StreamDetector.BASELINE_SAMPLES) return
        val middle = window[StreamDetector.HALF]
        val dx = middle.x - window.sumOf { it.x.toDouble() } / window.size
        val dy = middle.y - window.sumOf { it.y.toDouble() } / window.size
        val dz = middle.z - window.sumOf { it.z.toDouble() } / window.size
        window.removeFirst()

        // Each bin keeps its largest value, so a short knock is never lost between two pixels.
        val bin = middle.time / BIN_NS
        val slot = (bin % BINS).toInt()
        val movement = sqrt(dx * dx + dy * dy + dz * dz).toFloat()
        peaks[slot] = if (binOf[slot] == bin) maxOf(peaks[slot], movement) else movement
        binOf[slot] = bin
    }

    @Synchronized
    fun addTouch(time: Long) {
        touches.addLast(time)
        if (touches.size > MAX_TOUCHES) touches.removeFirst()
    }

    /** Calls [draw] with the time and height of every point between the two times, oldest first. */
    @Synchronized
    fun forEachPoint(from: Long, to: Long, draw: (time: Long, movement: Float) -> Unit) {
        // Before the first frame the chart has no clock yet and asks for times below zero.
        for (bin in from.coerceAtLeast(0) / BIN_NS..to / BIN_NS) {
            val slot = (bin % BINS).toInt()
            if (binOf[slot] == bin) draw(bin * BIN_NS + BIN_NS / 2, peaks[slot])
        }
    }

    @Synchronized
    fun touchesBetween(from: Long, to: Long): List<Long> = touches.filter { it in from..to }

    @Synchronized
    fun clear() {
        window.clear()
        touches.clear()
        binOf.fill(-1)
    }

    companion object {
        const val BIN_NS = 20_000_000L
        const val BINS = 512  // about 10 s, more than the chart shows
        private const val MAX_TOUCHES = 100
    }
}

/** Feeds a [MotionTrace] from the accelerometer while the chart is on screen. */
class MotionTraceReader(context: Context, private val trace: MotionTrace) : SensorEventListener {
    private val sensors = context.getSystemService(SensorManager::class.java)
    private var thread: HandlerThread? = null

    fun start() {
        if (thread != null) return
        val sensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        trace.clear()
        val t = HandlerThread("chart").apply { start() }
        sensors.registerListener(this, sensor, SensorManager.SENSOR_DELAY_FASTEST, 0, Handler(t.looper))
        thread = t
    }

    fun stop() {
        sensors.unregisterListener(this)
        thread?.quitSafely()
        thread = null
    }

    override fun onSensorChanged(e: SensorEvent) =
        trace.addSample(e.timestamp, e.values[0], e.values[1], e.values[2])

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
}
