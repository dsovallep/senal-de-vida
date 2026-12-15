package com.dsovallep.senaldevida.ui

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val SPAN_NS = 8_000_000_000L
// The centred average needs 25 samples (0.13 s) after each point, so the chart runs a bit late.
private const val DELAY_NS = 160_000_000L
/** Heights the chart can have, in m/s². Fixed steps keep the scale from jumping all the time. */
private val SCALES = floatArrayOf(0.5f, 1f, 2f, 5f, 10f, 20f, 50f)

/** The last 8 s of movement (blue), with an orange line at the instant of each touch. */
@Composable
fun MotionChart(trace: MotionTrace) {
    var now by remember { mutableLongStateOf(0L) }
    var top by remember { mutableFloatStateOf(SCALES[0]) }
    var target by remember { mutableFloatStateOf(SCALES[0]) }
    LaunchedEffect(trace) {
        while (true) withFrameNanos {
            val t = SystemClock.elapsedRealtimeNanos() - DELAY_NS
            var highest = 0f
            trace.forEachPoint(t - SPAN_NS, t) { _, v -> highest = maxOf(highest, v) }
            target = SCALES.firstOrNull { it >= highest } ?: SCALES.last()
            top += (target - top) * 0.15f  // glides to the new scale
            now = t
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .background(Palette.Card, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("— Movimiento", color = Palette.BlueLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("| Toque", Modifier.weight(1f), color = Palette.OrangeLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("escala: ${fmt(target.toDouble(), if (target < 1f) 1 else 0)} m/s²", color = Palette.Muted, fontSize = 12.sp)
        }
        // The state is read only while drawing, so a new frame redraws the chart and nothing else.
        Canvas(Modifier.fillMaxWidth().height(120.dp).clipToBounds()) {
            val from = now - SPAN_NS
            fun x(time: Long) = (time - from).toFloat() / SPAN_NS * size.width
            fun y(v: Float) = size.height - 1.dp.toPx() - v / top * (size.height - 6.dp.toPx())

            for (i in 1..3) {
                val gx = size.width * i / 4
                drawLine(Color.White.copy(alpha = 0.08f), Offset(gx, 0f), Offset(gx, size.height))
            }
            drawLine(Color.White.copy(alpha = 0.2f), Offset(0f, size.height), Offset(size.width, size.height))

            trace.touchesBetween(from, now).forEach { touch ->
                val tx = x(touch)
                drawLine(Palette.Orange, Offset(tx, 0f), Offset(tx, size.height), 2.dp.toPx())
                drawCircle(Palette.Orange, 5.dp.toPx(), Offset(tx, 5.dp.toPx()))
            }

            val line = Path()
            var first = Float.NaN
            var last = 0f
            trace.forEachPoint(from, now) { time, v ->
                val px = x(time)
                if (first.isNaN()) { first = px; line.moveTo(px, y(v)) } else line.lineTo(px, y(v))
                last = px
            }
            if (first.isNaN()) return@Canvas
            val area = Path().apply {
                addPath(line)
                lineTo(last, size.height)
                lineTo(first, size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(Palette.Blue.copy(alpha = 0.55f), Color.Transparent)))
            drawPath(line, Palette.BlueLight, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}
