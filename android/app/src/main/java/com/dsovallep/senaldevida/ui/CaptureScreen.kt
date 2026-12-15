package com.dsovallep.senaldevida.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsovallep.senaldevida.capture.DiscardReason
import com.dsovallep.senaldevida.capture.Phase
import com.dsovallep.senaldevida.capture.Scenario
import com.dsovallep.senaldevida.capture.Verdict
import com.dsovallep.senaldevida.detector.LiveDetector
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun CaptureScreen(controller: CaptureController, live: LiveDetector) {
    var showLive by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf(Phase.PILOT) }
    var scenario by remember { mutableStateOf(Scenario.QUIET_TABLE) }
    val scope = rememberCoroutineScope()

    AppTheme {
        Surface(Modifier.fillMaxSize().background(Palette.Background), color = Color.Transparent, contentColor = Color.White) {
            val state = controller.state
            // An accidental back gesture (a pocket can make one) must not end a trial.
            BackHandler(enabled = state !is CaptureState.Idle) {}
            Box(Modifier.fillMaxSize().systemBarsPadding()) {
                // The button that opens it is only on the idle screen, so it never runs during a recording.
                if (showLive) LiveScreen(live, onExit = { showLive = false })
                else when (state) {
                    CaptureState.Idle -> Setup(
                        phase, scenario, controller.nextRep(phase, scenario), controller.message,
                        onPhase = { phase = it },
                        onScenario = { scenario = it },
                        onLive = { showLive = true },
                        onStart = { scope.launch { controller.run(phase, scenario) } },
                    )
                    is CaptureState.Countdown -> WithBanner(phase, scenario) {
                        BigText("${state.secondsLeft}", scenario.instruction) {
                            OutlinedButton(onClick = controller::cancelCountdown) { Text("Cancelar") }
                        }
                    }
                    is CaptureState.Recording -> WithBanner(phase, scenario) {
                        if (scenario.showTargets) Targets(state.secondsLeft)
                        else BigText("Grabando", "${state.secondsLeft} s")
                    }
                    CaptureState.Saving -> WithBanner(phase, scenario) { BigText("Guardando", "") }
                    is CaptureState.Review -> WithBanner(phase, scenario) {
                        ReviewForm(state.summary, controller.message, controller::review)
                    }
                }
            }
        }
    }
}

@Composable
private fun Setup(
    phase: Phase,
    scenario: Scenario,
    rep: Int,
    message: String,
    onPhase: (Phase) -> Unit,
    onScenario: (Scenario) -> Unit,
    onLive: () -> Unit,
    onStart: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Title()
        LiveButton(onLive)
        Column(
            Modifier.fillMaxWidth().background(Palette.Card, RoundedCornerShape(20.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Grabar una prueba", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Phase.entries.forEach { p ->
                    FilterChip(selected = p == phase, onClick = { onPhase(p) }, label = { Text(p.label) })
                }
            }
            Scenario.entries.forEach { s ->
                Choice(s.label, s == scenario, tag = { PersonTag(s.manipulated) }) { onScenario(s) }
            }
            OutlinedButton(onClick = onStart, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text("Grabar «${scenario.label}», repetición $rep", color = Color.White, textAlign = TextAlign.Center)
            }
        }
        if (message.isNotEmpty()) Text(message, color = Palette.Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Title() {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(width = 200.dp, height = 56.dp)) {
            // A calm line with one knock in it: what a touch looks like to the accelerometer.
            val points = listOf(0f to .5f, .36f to .5f, .42f to .3f, .47f to .95f, .54f to .02f, .6f to .68f, .65f to .5f, 1f to .5f)
            val pulse = Path()
            points.forEachIndexed { i, (x, y) ->
                if (i == 0) pulse.moveTo(x * size.width, y * size.height) else pulse.lineTo(x * size.width, y * size.height)
            }
            val fade = Brush.horizontalGradient(listOf(Color.Transparent, Palette.Orange, Palette.Orange, Color.Transparent))
            drawPath(pulse, fade, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Text("Señal de vida", fontSize = 38.sp, fontWeight = FontWeight.Black)
        Text("¿Hay alguien usando este teléfono?", color = Palette.Muted, fontSize = 17.sp)
    }
}

@Composable
private fun LiveButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text("Detector en vivo", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Una respuesta cada 2 segundos", fontSize = 15.sp)
        }
        Text("›", fontSize = 36.sp)
    }
}

/** Says whether a scenario has a person in it, with the color that means that everywhere. */
@Composable
private fun PersonTag(human: Boolean) {
    Text(
        if (human) "persona" else "nadie",
        Modifier.background(Palette.answerDark(human), CircleShape).padding(horizontal = 10.dp, vertical = 2.dp),
        color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
    )
}

/** Keeps the current scenario in sight, so a wrong choice is noticed in time. */
@Composable
private fun WithBanner(phase: Phase, scenario: Scenario, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Palette.answerDark(scenario.manipulated))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(scenario.label, fontSize = 26.sp, color = Color.White, textAlign = TextAlign.Center)
            Text(
                "${phase.label} · manipulación: ${if (scenario.manipulated) "SÍ" else "NO"}",
                color = Color.White,
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

/**
 * Choosing and confirming are separate steps: a tap still aimed at a circle when the recording
 * ends must not save a verdict by accident.
 */
@Composable
private fun ReviewForm(summary: String, error: String, onConfirm: (Verdict) -> Unit) {
    var selected by remember { mutableStateOf<Verdict?>(null) }
    var note by remember { mutableStateOf("") }
    val other = Verdict.Discarded(DiscardReason.OTHER)
    val verdict = if (selected == other) other.copy(note = note) else selected

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(summary, style = MaterialTheme.typography.bodyMedium)
        Choice("Salió bien", selected == Verdict.Good) { selected = Verdict.Good }
        Text("Descartar, por un error al grabar:", Modifier.padding(top = 8.dp))
        DiscardReason.entries.forEach { reason ->
            val option = Verdict.Discarded(reason)
            Choice(reason.label, selected == option) { selected = option }
        }
        if (selected == other) {
            OutlinedTextField(
                note, { note = it }, Modifier.fillMaxWidth(), label = { Text("¿Qué pasó?") },
            )
        }
        Button(
            onClick = { verdict?.let(onConfirm) },
            modifier = Modifier.fillMaxWidth(),
            enabled = verdict?.isComplete == true,
        ) { Text("Confirmar") }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, tag: @Composable () -> Unit = {}, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(8.dp))
        Text(label, Modifier.weight(1f))
        tag()
    }
}

@Composable
private fun BigText(title: String, subtitle: String, extra: @Composable () -> Unit = {}) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, fontSize = 56.sp)
        Text(subtitle, Modifier.padding(16.dp), fontSize = 20.sp, textAlign = TextAlign.Center)
        extra()
    }
}

/**
 * Circles to tap. Their position and the pause between them are random, so the touches do not
 * follow a fixed rhythm that could line up with the accelerometer by chance.
 */
@Composable
private fun Targets(secondsLeft: Int) {
    var round by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(round) {
        delay(Random.nextLong(400, 1400))
        visible = true
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fx = remember(round) { Random.nextFloat() }
        val fy = remember(round) { Random.nextFloat() }
        Text("$secondsLeft s", Modifier.align(Alignment.TopCenter).padding(8.dp))
        if (visible) {
            Box(
                Modifier
                    .offset((maxWidth - 88.dp) * fx, 48.dp + (maxHeight - 136.dp) * fy)
                    .size(88.dp)
                    .background(Color(0xFF4FC3F7), CircleShape)
                    .pointerInput(round) {
                        // Plain gesture detection: unlike a button, it plays no click sound.
                        detectTapGestures(onPress = { visible = false; round++ })
                    }
            )
        }
    }
}
