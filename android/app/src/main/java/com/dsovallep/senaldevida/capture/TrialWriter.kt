package com.dsovallep.senaldevida.capture

import android.os.Build
import com.dsovallep.senaldevida.dsp.SamplingStats
import org.json.JSONObject
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One trial is one folder: acc.csv, touch.csv, prox.csv, meta.json and, once judged, review.json. */
class TrialWriter(private val root: File) {

    fun nextRep(phase: Phase, scenario: Scenario): Int {
        val prefix = "${phase.id}_${scenario.id}_r"
        val last = root.list().orEmpty()
            .filter { it.startsWith(prefix) }
            .mapNotNull { it.removePrefix(prefix).substringBefore('_').toIntOrNull() }
            .maxOrNull() ?: 0
        return last + 1
    }

    fun write(r: Recording, phase: Phase, scenario: Scenario, durationS: Int): Pair<String, SamplingStats> {
        val rep = nextRep(phase, scenario)
        val now = LocalDateTime.now()
        val stamp = now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
        val id = String.format(Locale.US, "%s_%s_r%02d_%s", phase.id, scenario.id, rep, stamp)
        val stats = SamplingStats.of(r.acc.sensorNs, r.acc.count)

        // Written under a temporary name, so an interrupted save never looks like a good trial.
        val tmp = File(root, ".tmp_$id").apply { mkdirs() }
        File(tmp, "acc.csv").bufferedWriter().use { w ->
            w.write("sensor_ns,arrival_ns,x,y,z\n")
            for (i in 0 until r.acc.count) {
                w.write("${r.acc.sensorNs[i]},${r.acc.arrivalNs[i]},${r.acc.x[i]},${r.acc.y[i]},${r.acc.z[i]}\n")
            }
        }
        File(tmp, "touch.csv").bufferedWriter().use { w ->
            w.write("event_ns,arrival_ns,action,pointer_id,x,y,pressure,size\n")
            for (t in r.touches) {
                w.write("${t.eventNs},${t.arrivalNs},${t.action},${t.pointerId},${t.x},${t.y},${t.pressure},${t.size}\n")
            }
        }
        File(tmp, "prox.csv").bufferedWriter().use { w ->
            w.write("sensor_ns,value\n")
            for (p in r.proximity) w.write("${p.sensorNs},${p.value}\n")
        }
        val meta = JSONObject()
            .put("format", 1)
            .put("id", id)
            .put("phase", phase.id)
            .put("scenario", scenario.id)
            .put("manipulated", scenario.manipulated)
            .put("rep", rep)
            .put("saved_at", now.toString())
            .put("duration_s", durationS)
            .put("device", Build.MODEL)
            .put("sdk", Build.VERSION.SDK_INT)
            .put("sensor", r.sensorName)
            .put("samples", stats.count)
            .put("dropped", r.acc.dropped)
            .put("mean_hz", stats.meanHz)
            .put("max_gap_ms", stats.maxGapMs)
            .put("clock_offset_start_ns", r.clockOffsetStartNs)
            .put("clock_offset_end_ns", r.clockOffsetEndNs)
        File(tmp, "meta.json").writeText(meta.toString(2))
        check(tmp.renameTo(File(root, id))) { "Could not save $id" }
        return id to stats
    }

    /** Saves the verdict next to the recording. A discarded trial keeps all its data. */
    fun writeReview(trialId: String, verdict: Verdict) {
        require(verdict.isComplete) { "The reason needs a note" }
        val folder = File(root, trialId)
        check(folder.isDirectory) { "Unknown trial $trialId" }
        val json = JSONObject().put("reviewed_at", LocalDateTime.now().toString())
        when (verdict) {
            Verdict.Good -> json.put("verdict", "good")
            is Verdict.Discarded -> json.put("verdict", "discarded")
                .put("reason", verdict.reason.id)
                .put("note", verdict.note.trim())
        }
        val tmp = File(folder, ".review.json.tmp")
        tmp.writeText(json.toString(2))
        check(tmp.renameTo(File(folder, "review.json"))) { "Could not save the review of $trialId" }
    }
}
