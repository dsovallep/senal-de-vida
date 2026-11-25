package com.dsovallep.senaldevida.dsp

/** How regularly the sensor was really sampled, computed from its own timestamps. */
data class SamplingStats(val count: Int, val meanHz: Double, val maxGapMs: Double) {
    companion object {
        fun of(timestampsNs: LongArray, count: Int = timestampsNs.size): SamplingStats {
            if (count < 2) return SamplingStats(count, 0.0, 0.0)
            var maxGap = 0L
            for (i in 1 until count) maxGap = maxOf(maxGap, timestampsNs[i] - timestampsNs[i - 1])
            val spanNs = timestampsNs[count - 1] - timestampsNs[0]
            val meanHz = if (spanNs > 0) (count - 1) * 1e9 / spanNs else 0.0
            return SamplingStats(count, meanHz, maxGap / 1e6)
        }
    }
}
