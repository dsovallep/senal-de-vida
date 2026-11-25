package com.dsovallep.senaldevida.dsp

import org.junit.Assert.assertEquals
import org.junit.Test

class SamplingStatsTest {
    @Test
    fun regularSamplesGiveTheirRate() {
        val s = SamplingStats.of(LongArray(201) { it * 5_000_000L })
        assertEquals(200.0, s.meanHz, 1e-9)
        assertEquals(5.0, s.maxGapMs, 1e-9)
    }

    @Test
    fun aLostSampleShowsUpAsAGap() {
        val s = SamplingStats.of(longArrayOf(0, 5_000_000, 15_000_000))
        assertEquals(10.0, s.maxGapMs, 1e-9)
    }

    @Test
    fun onlyTheFilledPartOfTheBufferCounts() {
        val s = SamplingStats.of(longArrayOf(0, 5_000_000, 0, 0), count = 2)
        assertEquals(200.0, s.meanHz, 1e-9)
    }

    @Test
    fun tooFewSamplesGiveZero() {
        assertEquals(0.0, SamplingStats.of(longArrayOf(7)).meanHz, 0.0)
    }
}
