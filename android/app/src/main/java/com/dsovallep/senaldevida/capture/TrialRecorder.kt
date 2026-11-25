package com.dsovallep.senaldevida.capture

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import android.view.MotionEvent

/** Accelerometer samples. Arrays are allocated up front so recording never waits for memory. */
class AccBuffer(private val capacity: Int) {
    val sensorNs = LongArray(capacity)
    val arrivalNs = LongArray(capacity)
    val x = FloatArray(capacity)
    val y = FloatArray(capacity)
    val z = FloatArray(capacity)
    var count = 0
        private set
    var dropped = 0
        private set

    fun add(sensorTime: Long, arrival: Long, v: FloatArray) {
        if (count == capacity) { dropped++; return }
        sensorNs[count] = sensorTime
        arrivalNs[count] = arrival
        x[count] = v[0]; y[count] = v[1]; z[count] = v[2]
        count++
    }
}

class TouchSample(
    val eventNs: Long,
    val arrivalNs: Long,
    val action: String,
    val pointerId: Int,
    val x: Float,
    val y: Float,
    val pressure: Float,
    val size: Float,
)

class ProximitySample(val sensorNs: Long, val value: Float)

class Recording(
    val acc: AccBuffer,
    val touches: List<TouchSample>,
    val proximity: List<ProximitySample>,
    /** elapsedRealtime minus uptime: add it to touch times to put them on the sensor clock. */
    val clockOffsetStartNs: Long,
    val clockOffsetEndNs: Long,
    val sensorName: String,
)

/**
 * Records accelerometer, proximity and touches.
 *
 * Sensor events carry the elapsedRealtime clock and touches carry the uptime clock, so both raw
 * times are kept, together with the offset between the clocks.
 */
class TrialRecorder(context: Context) {
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val accSensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val proxSensor = sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    private var thread: HandlerThread? = null
    private var listener: SensorEventListener? = null
    private var acc = AccBuffer(0)
    private var touches = mutableListOf<TouchSample>()
    private var proximity = mutableListOf<ProximitySample>()
    private var offsetStart = 0L

    var isRecording = false
        private set

    /** Returns false if the phone refuses to start the accelerometer. */
    fun start(durationS: Int): Boolean {
        check(!isRecording) { "Already recording" }
        val sensor = accSensor ?: return false
        val buffer = AccBuffer((durationS + 10) * MAX_EXPECTED_HZ)
        val prox = mutableListOf<ProximitySample>()
        acc = buffer
        proximity = prox
        touches = mutableListOf()
        offsetStart = clockOffsetNs()

        val sensorListener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                if (e.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    buffer.add(e.timestamp, SystemClock.elapsedRealtimeNanos(), e.values)
                } else {
                    prox.add(ProximitySample(e.timestamp, e.values[0]))
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        // A thread of its own keeps the screen drawing from delaying the samples.
        val t = HandlerThread("sensors", Process.THREAD_PRIORITY_URGENT_DISPLAY).apply { start() }
        val handler = Handler(t.looper)
        if (!sensors.registerListener(sensorListener, sensor, SensorManager.SENSOR_DELAY_FASTEST, 0, handler)) {
            t.quit()
            return false
        }
        proxSensor?.let {
            sensors.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_NORMAL, handler)
        }
        thread = t
        listener = sensorListener
        isRecording = true
        return true
    }

    /** Must be called from the main thread, where touches arrive. */
    fun onTouch(e: MotionEvent) {
        if (!isRecording) return
        val action = when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> "down"
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> "up"
            MotionEvent.ACTION_CANCEL -> "cancel"
            else -> return
        }
        val i = e.actionIndex
        val eventNs =
            if (Build.VERSION.SDK_INT >= 34) e.eventTimeNanos else e.eventTime * 1_000_000L
        touches.add(
            TouchSample(
                eventNs, System.nanoTime(), action, e.getPointerId(i),
                e.getX(i), e.getY(i), e.getPressure(i), e.getSize(i),
            )
        )
    }

    fun stop(): Recording {
        check(isRecording) { "Not recording" }
        isRecording = false
        sensors.unregisterListener(listener)
        // Wait for the sensor thread so nobody writes to the buffers after this point.
        thread?.run { quitSafely(); join() }
        thread = null
        listener = null
        return Recording(
            acc, touches, proximity, offsetStart, clockOffsetNs(), accSensor?.name.orEmpty(),
        )
    }

    // System.nanoTime() is the uptime clock on Android, with nanosecond resolution.
    private fun clockOffsetNs() = SystemClock.elapsedRealtimeNanos() - System.nanoTime()

    private companion object {
        const val MAX_EXPECTED_HZ = 600
    }
}
