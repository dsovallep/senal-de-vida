package com.dsovallep.senaldevida.detector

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue

/** What the live screen shows. [windows] holds the most recent answers, oldest first. */
data class LiveState(
    val fs: Double = 0.0,
    val windows: List<WindowResult> = emptyList(),
    val error: String = "",
)

/**
 * Runs the frozen rules on the phone, on the accelerometer as it arrives.
 *
 * The sensor thread does all the work; touches arrive on the main thread and wait in a queue.
 * Nothing is saved: this is for showing the detector working, not for collecting data.
 */
class LiveDetector(context: Context) {
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val accSensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val _state = MutableStateFlow(LiveState())
    val state: StateFlow<LiveState> = _state.asStateFlow()

    private var wanted = false  // the live screen is open
    @Volatile private var session: Session? = null  // read on the sensor thread too

    fun open() {
        wanted = true
        start()
    }

    fun close() {
        wanted = false
        stop()
    }

    /** The app left the screen: the sensor stops, and starts again fresh when it comes back. */
    fun onBackground() = stop()

    fun onForeground() {
        if (wanted) start()
    }

    /** Must be called from the main thread, where touches arrive. */
    fun onTouch(e: MotionEvent) {
        val s = session ?: return
        if (e.actionMasked != MotionEvent.ACTION_DOWN && e.actionMasked != MotionEvent.ACTION_POINTER_DOWN) return
        val uptimeNs = if (Build.VERSION.SDK_INT >= 34) e.eventTimeNanos else e.eventTime * 1_000_000L
        // Touches use the uptime clock and sensors the elapsedRealtime clock (see TrialRecorder).
        s.touches.add(uptimeNs + SystemClock.elapsedRealtimeNanos() - System.nanoTime())
    }

    private fun start() {
        if (session != null) return
        val sensor = accSensor ?: return fail("Este teléfono no tiene acelerómetro")
        val s = Session()
        val thread = HandlerThread("live", Process.THREAD_PRIORITY_URGENT_DISPLAY).apply { start() }
        if (!sensors.registerListener(s, sensor, SensorManager.SENSOR_DELAY_FASTEST, 0, Handler(thread.looper))) {
            thread.quit()
            return fail("El acelerómetro no respondió")
        }
        s.thread = thread
        session = s
        _state.value = LiveState()
    }

    private fun stop() {
        val s = session ?: return
        session = null
        sensors.unregisterListener(s)
        s.thread?.run { quitSafely(); join() }
    }

    private fun fail(message: String) {
        _state.value = LiveState(error = message)
    }

    /** One run of the sensor, from start to stop. A new one starts with no history. */
    private inner class Session : SensorEventListener {
        var thread: HandlerThread? = null
        val touches = ConcurrentLinkedQueue<Long>()  // sensor-clock nanoseconds
        private var t0 = 0L
        private var detector: StreamDetector? = null
        // The sampling rate is measured on the first second, before the detector can start.
        private val warmUp = ArrayList<DoubleArray>()
        private val earlyTouches = ArrayList<Double>()
        private val recent = ArrayDeque<WindowResult>()

        override fun onSensorChanged(e: SensorEvent) {
            if (warmUp.isEmpty() && detector == null) t0 = e.timestamp
            val time = (e.timestamp - t0) / 1e9
            while (true) {
                val touch = touches.poll() ?: break
                val touchS = (touch - t0) / 1e9
                detector?.addTouch(touchS) ?: earlyTouches.add(touchS)
            }
            val d = detector
            if (d == null) {
                warmUp += doubleArrayOf(time, e.values[0].toDouble(), e.values[1].toDouble(), e.values[2].toDouble())
                if (warmUp.size == WARM_UP_SAMPLES) startDetector()
                return
            }
            val answered = d.addSample(time, e.values[0].toDouble(), e.values[1].toDouble(), e.values[2].toDouble())
            if (answered.isNotEmpty()) publish(answered, d.fs)
        }

        private fun startDetector() {
            val span = warmUp.last()[0] - warmUp.first()[0]
            val d = StreamDetector((warmUp.size - 1) / span)
            earlyTouches.forEach(d::addTouch)
            val answered = warmUp.flatMap { d.addSample(it[0], it[1], it[2], it[3]) }
            warmUp.clear()
            earlyTouches.clear()
            detector = d
            publish(answered, d.fs)  // even with no answer yet: the screen shows the measured rate
        }

        private fun publish(answered: List<WindowResult>, fs: Double) {
            answered.forEach {
                recent.addLast(it)
                if (recent.size > HISTORY) recent.removeFirst()
            }
            if (session === this) _state.value = LiveState(fs = fs, windows = recent.toList())
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
    }

    companion object {
        const val WARM_UP_SAMPLES = 200
        /** 15 windows of 2 s: the 30 s of a recording, judged with the same ≥ 50 % rule. */
        const val HISTORY = 15
    }
}
