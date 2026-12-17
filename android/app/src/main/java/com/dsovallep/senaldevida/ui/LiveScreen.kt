package com.dsovallep.senaldevida.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.dsovallep.senaldevida.detector.LiveDetector
import com.dsovallep.senaldevida.detector.Rule
import com.dsovallep.senaldevida.detector.Thresholds
import com.dsovallep.senaldevida.detector.WindowResult
import java.util.Locale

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

    val context = LocalContext.current
    val trace = remember { MotionTrace() }
    LifecycleStartEffect(trace) {
        val reader = MotionTraceReader(context, trace).apply { start() }
        onStopOrDispose { reader.stop() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .markTouches(trace)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Header(onExit)
        if (state.error.isNotEmpty()) {
            Text(state.error, color = Palette.OrangeLight, fontSize = 18.sp)
            return@Column
        }
        Answer(last, Modifier.weight(1f))
        MotionChart(trace)
        Questions(last)
        History(state.windows)
        Text(
            "Toca la pantalla en cualquier parte. Nada se guarda." +
                if (state.fs > 0) " ${fmt(state.fs, 1)} Hz" else "",
            color = Palette.Muted,
            fontSize = 12.sp,
        )
    }
}

/** Notes each touch for the chart. It looks before any button and consumes nothing. */
private fun Modifier.markTouches(trace: MotionTrace) = pointerInput(trace) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes
                .filter { it.changedToDownIgnoreConsumed() }
                .forEach {
                    // Same change of clock as LiveDetector.onTouch: from uptime to the sensor clock.
                    val offset = SystemClock.elapsedRealtimeNanos() - System.nanoTime()
                    trace.addTouch(it.uptimeMillis * 1_000_000L + offset)
                }
        }
    }
}

@Composable
private fun Header(onExit: () -> Unit) {
    val blink by rememberInfiniteTransition(label = "live").animateFloat(
        initialValue = 1f, targetValue = 0.25f, label = "blink",
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).graphicsLayer { alpha = blink }.background(Palette.Orange, CircleShape))
        Text("Detector en vivo", Modifier.weight(1f).padding(start = 10.dp), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = onExit) { Text("Salir", color = Color.White) }
    }
}

/** The big answer. Its color glides from one answer to the other; null = no answer yet. */
@Composable
private fun Answer(w: WindowResult?, modifier: Modifier) {
    val human = w?.rule?.human
    val from by animateColorAsState(human?.let(Palette::answer) ?: Palette.Card, tween(500), label = "from")
    val to by animateColorAsState(human?.let(Palette::answerDark) ?: Palette.Card, tween(500), label = "to")
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(Brush.verticalGradient(listOf(from, to)), cornerRadius = CornerRadius(28.dp.toPx()))
            }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            human,
            transitionSpec = {
                (fadeIn(tween(350, 100)) + scaleIn(tween(350, 100), initialScale = 0.85f)) togetherWith fadeOut(tween(150))
            },
            label = "answer",
        ) {
            val word = when (it) {
                true -> "PERSONA"
                false -> "NADIE"
                null -> "Escuchando…"
            }
            Text(word, color = Color.White, fontSize = if (it == null) 36.sp else 64.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
        Crossfade(w?.rule, animationSpec = tween(350), label = "reason") {
            Text(
                it?.reason ?: "La primera respuesta llega en unos 3 segundos",
                Modifier.fillMaxWidth(),
                color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center,
            )
        }
    }
}

/** The four questions in the order the detector asks them; the first "yes" decides. */
@Composable
private fun Questions(w: WindowResult?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Rule.entries.forEach { Question(it, w) }
    }
}

@Composable
private fun Question(rule: Rule, w: WindowResult?) {
    val decided = w?.rule == rule
    val asked = w != null && rule <= w.rule
    val background by animateColorAsState(
        if (decided) Palette.answerDark(rule.human) else Palette.Card, tween(400), label = "card",
    )
    val strength by animateFloatAsState(if (asked || w == null) 1f else 0.45f, tween(400), label = "strength")
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = strength }
            .drawBehind { drawRoundRect(background, cornerRadius = CornerRadius(14.dp.toPx())) }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(30.dp).background(if (decided) Color.White else Palette.Navy, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${rule.ordinal + 1}", fontWeight = FontWeight.Bold,
                color = if (decided) Palette.answerDark(rule.human) else Palette.Muted,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(question(rule), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp)
            Text(
                when {
                    w == null -> " "
                    asked -> measured(rule, w)
                    else -> "no hizo falta preguntar"
                },
                color = if (decided) Color.White else Palette.Muted, fontSize = 13.sp, lineHeight = 16.sp,
            )
        }
        if (asked) {
            Text(if (decided) "SÍ" else "no", color = if (decided) Color.White else Palette.Muted,
                fontSize = if (decided) 20.sp else 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun question(rule: Rule) = when (rule) {
    Rule.R1 -> "¿Hubo un toque con sacudida?"
    Rule.R2 -> "¿Está casi quieto?"
    Rule.R3 -> "¿Se mueve lento?"
    Rule.R4 -> "¿Vibra rápido?"
}

/** The number each question looks at, next to its threshold. */
private fun measured(rule: Rule, w: WindowResult): String {
    val th = Thresholds.FROZEN
    return when (rule) {
        Rule.R1 -> if (w.touches == 0) "sin toques" else
            "${w.touches} ${if (w.touches == 1) "toque" else "toques"} · sacudida ${fmt(w.impulse, 1)} (mínimo ${fmt(th.k, 1)})"
        Rule.R2 -> "potencia ${fmt(w.power, 4)} (límite ${fmt(th.p0, 4)})"
        // Both questions are only asked when question 2 said no, so the power is always p0 or more.
        Rule.R3 -> "${fmt(w.freqHz, 1)} Hz (menos de ${fmt(th.f0, 0)} Hz)\n${enoughPower(w, th)}"
        Rule.R4 -> "${fmt(w.freqHz, 1)} Hz (${fmt(th.f0, 0)} Hz o más)\n${enoughPower(w, th)}"
    }
}

private fun enoughPower(w: WindowResult, th: Thresholds) = "potencia ${fmt(w.power, 4)} (${fmt(th.p0, 4)} o más)"

/** The last 15 windows (30 s) as blocks, and the verdict a whole recording would get. */
@Composable
private fun History(windows: List<WindowResult>) {
    val human = windows.count { it.rule.human }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(LiveDetector.HISTORY) { i ->
                val color = windows.getOrNull(i)?.let { Palette.answer(it.rule.human) } ?: Palette.Card
                Box(Modifier.weight(1f).height(16.dp).background(color, RoundedCornerShape(4.dp)))
            }
        }
        val verdict = human * 2 >= windows.size
        Row {
            Text(
                if (windows.isEmpty()) "Últimos 30 s" else "Últimos ${windows.size * 2} s: $human de ${windows.size} con persona",
                Modifier.weight(1f), color = Palette.Muted, fontSize = 14.sp,
            )
            if (windows.isNotEmpty()) {
                Text(if (verdict) "PERSONA" else "NADIE", color = Palette.answerLight(verdict), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

internal fun fmt(v: Double, decimals: Int) = String.format(SPANISH, "%.${decimals}f", v)
