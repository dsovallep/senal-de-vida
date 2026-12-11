package com.dsovallep.senaldevida.detector

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

class RulesTest {
    @Test
    fun thresholdsAreTheFrozenOnes() {
        val json = JSONObject(File(REPO, "analysis/reglas.json").readText())
        assertEquals(json.getDouble("k"), Thresholds.FROZEN.k, 0.0)
        assertEquals(json.getDouble("p0"), Thresholds.FROZEN.p0, 0.0)
        assertEquals(json.getDouble("f0"), Thresholds.FROZEN.f0, 0.0)
    }

    @Test
    fun rulesAreAskedInOrder() {
        val th = Thresholds.FROZEN
        // A clear impulse wins even in a still phone or next to a machine.
        assertEquals(Rule.R1, classify(th.k, 0.0, 70.0))
        assertEquals(Rule.R2, classify(0.0, th.p0 / 2, 5.0))
        assertEquals(Rule.R3, classify(0.0, 1.0, 9.5))
        assertEquals(Rule.R4, classify(0.0, 1.0, th.f0))
    }

    @Test
    fun aSineHasItsPowerAndFrequency() {
        val fs = 200.0
        val n = 400
        val wave = DoubleArray(n) { 2.0 * sin(2 * PI * 10.0 * it / fs) }
        val centered = WindowMath.removeMeans(arrayOf(wave, DoubleArray(n), DoubleArray(n) { 9.8 }))
        assertEquals(2.0, WindowMath.power(centered), 1e-9)  // amplitude² / 2
        assertEquals(10.0, WindowMath.dominantHz(centered, fs), 1e-9)
    }

    @Test
    fun medianIsNumpys() {
        assertEquals(2.0, WindowMath.median(doubleArrayOf(3.0, 1.0, 2.0)), 0.0)
        assertEquals(2.5, WindowMath.median(doubleArrayOf(4.0, 1.0, 2.0, 3.0)), 0.0)
    }

    companion object {
        /** Unit tests run inside android/app. */
        val REPO = File(System.getProperty("user.dir")).resolve("../..").canonicalFile
    }
}
