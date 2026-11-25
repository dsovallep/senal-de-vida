package com.dsovallep.senaldevida.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsovallep.senaldevida.capture.Phase
import com.dsovallep.senaldevida.capture.Scenario
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun CaptureScreen(controller: CaptureController) {
    var phase by remember { mutableStateOf(Phase.PILOT) }
    var scenario by remember { mutableStateOf(Scenario.QUIET_TABLE) }
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            val state = controller.state
            // An accidental back gesture (a pocket can make one) must not end a trial.
            BackHandler(enabled = state !is CaptureState.Idle) {}
            Box(Modifier.fillMaxSize().systemBarsPadding()) {
                when (state) {
                    CaptureState.Idle -> Setup(
                        phase, scenario, controller.nextRep(phase, scenario), controller.message,
                        onPhase = { phase = it },
                        onScenario = { scenario = it },
                        onStart = { scope.launch { controller.run(phase, scenario) } },
                    )
                    is CaptureState.Countdown -> BigText("${state.secondsLeft}", scenario.label)
                    is CaptureState.Recording ->
                        if (scenario.showTargets) Targets(state.secondsLeft)
                        else BigText("Grabando", "${state.secondsLeft} s")
                    CaptureState.Saving -> BigText("Guardando", "")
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
    onStart: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Señal de vida: captura", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Phase.entries.forEach { p ->
                FilterChip(selected = p == phase, onClick = { onPhase(p) }, label = { Text(p.label) })
            }
        }
        Scenario.entries.forEach { s ->
            Row(
                Modifier.fillMaxWidth().selectable(selected = s == scenario, onClick = { onScenario(s) }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = s == scenario, onClick = null, modifier = Modifier.padding(8.dp))
                Text(s.label + if (s.manipulated) " (sí)" else " (no)")
            }
        }
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
            Text("Grabar repetición $rep (${CaptureController.DURATION_S} s)")
        }
        if (message.isNotEmpty()) Text(message, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun BigText(title: String, subtitle: String) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, fontSize = 56.sp)
        Text(subtitle, fontSize = 20.sp)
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
