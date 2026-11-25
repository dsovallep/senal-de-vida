package com.dsovallep.senaldevida.ui

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dsovallep.senaldevida.capture.Phase
import com.dsovallep.senaldevida.capture.Scenario
import com.dsovallep.senaldevida.capture.TrialRecorder
import com.dsovallep.senaldevida.capture.TrialWriter
import com.dsovallep.senaldevida.capture.Verdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

sealed interface CaptureState {
    data object Idle : CaptureState
    data class Countdown(val secondsLeft: Int) : CaptureState
    data class Recording(val secondsLeft: Int) : CaptureState
    data object Saving : CaptureState
    /** The recording is safe on disk; only the verdict is missing. */
    data class Review(val trialId: String, val summary: String) : CaptureState
}

/** Runs one trial from start to finish: countdown, recording, saving and verdict. */
class CaptureController(val recorder: TrialRecorder, private val writer: TrialWriter) {
    var state by mutableStateOf<CaptureState>(CaptureState.Idle)
        private set
    var message by mutableStateOf("")
        private set
    private var abortMessage: String? = null

    fun nextRep(phase: Phase, scenario: Scenario) = writer.nextRep(phase, scenario)

    suspend fun run(phase: Phase, scenario: Scenario) {
        abortMessage = null
        message = ""
        for (s in scenario.countdownS downTo 1) {
            state = CaptureState.Countdown(s)
            delay(1000)
            abortMessage?.let { return finish(it) }
        }
        if (!recorder.start(DURATION_S)) return finish("El acelerómetro no respondió")
        for (s in DURATION_S downTo 1) {
            state = CaptureState.Recording(s)
            delay(1000)
            abortMessage?.let { return finish(it) }
        }
        val recording = recorder.stop()
        state = CaptureState.Saving
        val result = withContext(Dispatchers.IO) {
            runCatching { writer.write(recording, phase, scenario, DURATION_S) }
        }
        beep()
        val (id, stats) = result.getOrElse { return finish("Error al guardar: ${it.message}") }
        val touches = recording.touches.count { it.action == "down" }
        val summary = String.format(
            Locale.US, "%s\n%d muestras, %.1f Hz, hueco máx. %.1f ms, %d toques",
            id, stats.count, stats.meanHz, stats.maxGapMs, touches,
        )
        state = CaptureState.Review(id, summary)
    }

    /** Saves the verdict on the trial that was just recorded. */
    fun review(verdict: Verdict) {
        val current = state as? CaptureState.Review ?: return
        runCatching { writer.writeReview(current.trialId, verdict) }
            .onSuccess {
                val result = if (verdict is Verdict.Good) "Salió bien" else "Descartada (no se borra)"
                finish("${current.summary}\n$result")
            }
            .onFailure { message = "Error al guardar el veredicto: ${it.message}" }
    }

    /** Called when the app leaves the screen: touches would be lost, so the trial is not saved. */
    fun onBackground() = abort("Cancelada: la app pasó a segundo plano. No se guardó")

    fun cancelCountdown() {
        if (state is CaptureState.Countdown) abort("Cancelada antes de grabar")
    }

    private fun abort(reason: String) {
        if (state !is CaptureState.Countdown && state !is CaptureState.Recording) return
        abortMessage = reason
        if (recorder.isRecording) recorder.stop()
    }

    private fun finish(text: String) {
        message = text
        state = CaptureState.Idle
    }

    // Plays only after recording has stopped, so it cannot leak into the data.
    private suspend fun beep() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
            delay(400)
            tone.release()
        }
    }

    companion object {
        const val DURATION_S = 30
    }
}
