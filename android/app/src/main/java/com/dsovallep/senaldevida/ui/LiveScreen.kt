package com.dsovallep.senaldevida.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsovallep.senaldevida.detector.LiveDetector
import com.dsovallep.senaldevida.detector.Rule
import com.dsovallep.senaldevida.detector.Thresholds
import com.dsovallep.senaldevida.detector.WindowResult
import java.util.Locale

private val PERSON = Color(0xFF1B5E20)
private val NOBODY = Color(0xFF37474F)
private val SPANISH: Locale = Locale.forLanguageTag("es-CO")

/**
 * The detector working on the phone: one answer every 2 s, the question that decided it, and the
 * last 30 s judged as a whole, like a recording. Touching anywhere on the screen counts as a touch.
 */
@Composable
fun LiveScreen(live: LiveDetector, onExit: () -> Unit) {
    DisposableEffect(live) {
        live.open()
        onDispose { live.close() }
    }
    BackHandler(onBack = onExit)
    val state by live.state.collectAsState()
    val last = state.windows.lastOrNull()

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Detector en vivo", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            OutlinedButton(onClick = onExit) { Text("Salir") }
        }
        when {
            state.error.isNotEmpty() -> Text(state.error, color = MaterialTheme.colorScheme.error)
            last == null -> Text("Escuchando… la primera respuesta llega en unos 3 segundos.")
            else -> {
                Answer(last)
                Questions(last)
                History(state.windows)
            }
        }
        Box(Modifier.weight(1f))  // pushes the note to the bottom
        Text(
            "Toca la pantalla en cualquier parte. Nada se guarda." +
                if (state.fs > 0) " Acelerómetro a ${fmt(state.fs, 1)} Hz." else "",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun Answer(w: WindowResult) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (w.rule.human) PERSON else NOBODY, RoundedCornerShape(16.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(if (w.rule.human) "PERSONA" else "NADIE", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("${w.rule.name}: ${w.rule.reason}", color = Color.White, textAlign = TextAlign.Center)
    }
}

/** The three questions in the order the detector asks them; the one that decided is marked. */
@Composable
private fun Questions(w: WindowResult) {
    val th = Thresholds.FROZEN
    val touch = if (w.touches == 0) "sin toques" else "${w.touches} toque(s), golpe ${fmt(w.impulse, 1)} veces la calma"
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Question(w.rule == Rule.R1, "1. ¿Un toque con golpe? (umbral ${fmt(th.k, 1)})", touch)
        Question(w.rule == Rule.R2, "2. ¿Casi quieto? (potencia menor que ${fmt(th.p0, 4)})", "potencia ${fmt(w.power, 4)} m²/s⁴")
        Question(w.rule == Rule.R3 || w.rule == Rule.R4, "3. ¿Lento? (frecuencia menor que ${fmt(th.f0, 0)} Hz)", "frecuencia ${fmt(w.freqHz, 1)} Hz")
    }
}

@Composable
private fun Question(decided: Boolean, question: String, value: String) {
    val color = if (decided) Color.White else Color.Gray
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (decided) Color(0xFF263238) else Color.Transparent, RoundedCornerShape(8.dp))
            .padding(8.dp),
    ) {
        Text(if (decided) "➜ $question" else question, color = color, fontWeight = if (decided) FontWeight.Bold else null)
        Text(value, color = color)
    }
}

/** The last 15 windows (30 s) as squares, and the verdict a whole recording would get. */
@Composable
private fun History(windows: List<WindowResult>) {
    val human = windows.count { it.rule.human }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(LiveDetector.HISTORY) { i ->
                val w = windows.getOrNull(i)
                val color = when {
                    w == null -> Color(0xFF1E1E1E)
                    w.rule.human -> PERSON
                    else -> NOBODY
                }
                Box(Modifier.weight(1f).height(24.dp).background(color, RoundedCornerShape(3.dp)))
            }
        }
        val verdict = if (human * 2 >= windows.size) "PERSONA" else "NADIE"
        Text("Últimos ${windows.size * 2} s: $human de ${windows.size} ventanas con persona → $verdict")
    }
}

private fun fmt(v: Double, decimals: Int) = String.format(SPANISH, "%.${decimals}f", v)
