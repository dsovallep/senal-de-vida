package com.dsovallep.senaldevida.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MotionTraceTest {
    private val step = 5_000_000L  // 200 samples per second

    private fun points(trace: MotionTrace): List<Pair<Long, Float>> {
        val found = ArrayList<Pair<Long, Float>>()
        trace.forEachPoint(0, 5_000_000_000L) { time, v -> found += time to v }
        return found
    }

    @Test
    fun `gravity alone draws a flat line`() {
        val trace = MotionTrace()
        for (i in 0 until 400) trace.addSample(i * step, 0f, 0f, 9.8f)
        val drawn = points(trace)
        assertTrue(drawn.size > 50)
        assertTrue(drawn.all { it.second < 1e-4f })
    }

    @Test
    fun `a knock is drawn at its own time and full height`() {
        val trace = MotionTrace()
        for (i in 0 until 400) trace.addSample(i * step, if (i == 200) 5.1f else 0f, 0f, 9.8f)
        val (time, height) = points(trace).maxBy { it.second }
        assertTrue(abs(time - 200 * step) <= MotionTrace.BIN_NS)
        assertEquals(5.1f * 50 / 51, height, 1e-3f)  // the knock minus its share of the average
    }

    @Test
    fun `old points are forgotten when their slot is used again`() {
        val trace = MotionTrace()
        val later = MotionTrace.BINS * MotionTrace.BIN_NS
        for (i in 0 until 100) trace.addSample(i * step, i % 2f, 0f, 9.8f)
        for (i in 0 until 100) trace.addSample(later + i * step, 0f, 0f, 9.8f)
        assertTrue(points(trace).none { it.first in 130_000_000L..250_000_000L })
    }

    @Test
    fun `times before the clock starts draw nothing`() {
        MotionTrace().forEachPoint(-8_000_000_000L, 0) { _, _ -> throw AssertionError("nothing to draw") }
    }

    @Test
    fun `only touches inside the span are drawn`() {
        val trace = MotionTrace()
        listOf(1L, 5L, 9L).forEach(trace::addTouch)
        assertEquals(listOf(5L), trace.touchesBetween(2, 8))
    }
}
