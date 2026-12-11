package com.dsovallep.senaldevida.detector

import com.dsovallep.senaldevida.detector.RulesTest.Companion.REPO
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.max

class StreamDetectorTest {
    private val fs = 200.0

    /** A phone lying still, with one bump of [bump] m/s² at [bumpS] seconds. */
    private fun feed(d: StreamDetector, seconds: Double, bumpS: Double? = null): List<WindowResult> {
        val out = ArrayList<WindowResult>()
        for (i in 0 until (seconds * fs).toInt()) {
            val time = i / fs
            val bump = if (bumpS != null && abs(time - bumpS) < 0.01) 3.0 else 0.0
            val noise = 0.01 * ((i * 7919) % 13 - 6)  // small, fixed, uneven wiggle
            out += d.addSample(time, noise, noise / 2, 9.8 + bump)
        }
        return out
    }

    @Test
    fun aTouchWithABumpIsAPerson() {
        val d = StreamDetector(fs)
        d.addTouch(3.0)
        val windows = feed(d, 10.0, bumpS = 2.99)
        assertEquals(Rule.R1, windows[1].rule)
        assertEquals(1, windows[1].touches)
        assertEquals(Rule.R2, windows[0].rule)
    }

    @Test
    fun aTouchWithoutABumpDoesNotCount() {
        val d = StreamDetector(fs)
        d.addTouch(3.0)
        assertTrue(feed(d, 10.0).none { it.rule == Rule.R1 })
    }

    @Test
    fun aTouchBeforeThereIsCalmToCompareIsLeftOut() {
        val d = StreamDetector(fs)
        d.addTouch(0.3)
        assertEquals(0, feed(d, 10.0, bumpS = 0.3)[0].touches)
    }

    @Test
    fun aWindowIsAnsweredOnlyWhenItsLastTouchCanBeMeasured() {
        val d = StreamDetector(fs)
        val windows = feed(d, 2.0 + StreamDetector.LATE_S - 0.05)
        assertTrue(windows.isEmpty())
    }

    /** Old samples are dropped as it goes; asking for one that was dropped would throw. */
    @Test
    fun keepsAnsweringForAnHour() {
        val d = StreamDetector(fs)
        assertEquals(1800, feed(d, 3600.0 + StreamDetector.LATE_S + 0.05).size)
    }

    /**
     * Every window of the 70 usable recordings must get the same rule as in Python
     * (data/ventanas_python.csv, written by analysis/export_windows.py).
     */
    @Test
    fun matchesPythonOnEveryRecording() {
        val expected = File(REPO, "data/ventanas_python.csv")
        assumeTrue("No recordings in this copy of the repository", expected.exists())
        val rows = expected.readLines().drop(1).map { it.split(",") }
        var compared = 0
        var worstImpulse = 0.0
        var worstPower = 0.0
        val wrong = ArrayList<String>()
        for ((id, windows) in rows.groupBy { it[0] }) {
            val got = run(File(REPO, "data/raw/${id.substringBefore('_')}/$id"))
            assertEquals(id, windows.size, got.size)
            for ((row, w) in windows.zip(got)) {
                compared++
                if (row[8] != w.rule.name || row[4].toInt() != w.touches) {
                    wrong += "$id #${w.index}: Python ${row[8]} ${row[4]} toques, Kotlin ${w.rule} ${w.touches}"
                }
                worstImpulse = max(worstImpulse, relative(row[5].toDouble(), w.impulse))
                worstPower = max(worstPower, relative(row[6].toDouble(), w.power))
                assertEquals("$id #${w.index}", row[7].toDouble(), w.freqHz, 1e-6)
            }
        }
        println("Compared $compared windows; worst relative difference: impulse $worstImpulse, power $worstPower")
        assertEquals(wrong.joinToString("\n"), 0, wrong.size)
        assertEquals(1050, compared)
        assertTrue(worstImpulse < 1e-6 && worstPower < 1e-6)
    }

    private fun relative(a: Double, b: Double) = if (a == b) 0.0 else abs(a - b) / max(abs(a), abs(b))

    /** Loads a recording as analysis/trials.py does and feeds it to the detector. */
    private fun run(folder: File): List<WindowResult> {
        val acc = File(folder, "acc.csv").readLines().drop(1).map { it.split(",") }
        val t0 = acc[0][0].toLong()
        val times = acc.map { (it[0].toLong() - t0) / 1e9 }
        val offset = JSONObject(File(folder, "meta.json").readText()).getLong("clock_offset_start_ns")
        val d = StreamDetector((times.size - 1) / (times.last() - times.first()))
        File(folder, "touch.csv").readLines().drop(1).map { it.split(",") }
            .filter { it[2] == "down" }
            .map { (it[0].toLong() + offset - t0) / 1e9 }
            // Python also leaves out the last 0.6 s, which only exists when a recording ends.
            .filter { it < times.last() - StreamDetector.MARGIN_S }
            .forEach(d::addTouch)
        val out = ArrayList<WindowResult>()
        acc.forEachIndexed { i, r -> out += d.addSample(times[i], r[2].toDouble(), r[3].toDouble(), r[4].toDouble()) }
        return out + d.finish()
    }
}
