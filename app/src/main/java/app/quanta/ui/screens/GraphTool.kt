package app.quanta.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.quanta.data.AppSettings
import app.quanta.math.Engine
import app.quanta.math.Format
import app.quanta.ui.components.Chip
import app.quanta.ui.components.ErrorText
import app.quanta.ui.components.Note
import app.quanta.ui.components.NumberField
import app.quanta.ui.components.SheetPage
import app.quanta.ui.components.SmallGlassButton
import app.quanta.ui.components.glassSurface
import app.quanta.ui.theme.Q
import app.quanta.ui.theme.QType
import app.quanta.util.rememberHaptics
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** Plot up to three functions. Drag to move, pinch to zoom, tap a curve to read a point. */
@Composable
fun GraphTool(s: AppSettings, onBack: () -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    val measurer = rememberTextMeasurer()
    val fields = List(3) { field("graph$it", if (it == 0) "x^2 - 2" else "") }
    val colors = listOf(c.accent, Color(0xFF0A84FF), Color(0xFF30D158))
    val parsed = fields.map { f ->
        remember(f.value) { if (f.value.isBlank()) null to null else attempt { Engine.parse(functionText(f.value), setOf("x")) } }
    }
    // View: centre and units per pixel (0 until the first layout decides it).
    var cx by remember { mutableDoubleStateOf(0.0) }
    var cy by remember { mutableDoubleStateOf(0.0) }
    var span by remember { mutableDoubleStateOf(12.0) }
    var trace by remember { mutableStateOf<Pair<Int, Double>?>(null) }
    var degrees by remember { mutableStateOf(false) }
    val ctx = Engine.DCtx(degrees)
    val labelStyle = TextStyle(fontSize = 10.sp, color = c.textSecondary)

    SheetPage("Graph", onBack) {
        item(key = "plot") {
            Box(Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(26.dp)).background(c.card)) {
                Canvas(
                    Modifier.fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { centroid, pan, zoom, _ ->
                                val u = span / size.width
                                val wx = cx + (centroid.x - size.width / 2f) * u
                                val wy = cy - (centroid.y - size.height / 2f) * u
                                span = (span / zoom).coerceIn(1e-4, 1e7)
                                val u2 = span / size.width
                                cx = wx - (centroid.x - size.width / 2f) * u2 - pan.x * u2
                                cy = wy + (centroid.y - size.height / 2f) * u2 + pan.y * u2
                            }
                        }
                        .pointerInput(parsed.map { it.first }, degrees) {
                            detectTapGestures { p ->
                                val u = span / size.width
                                val x = cx + (p.x - size.width / 2f) * u
                                val y = cy - (p.y - size.height / 2f) * u
                                val nearest = parsed.indices.filter { parsed[it].first != null }
                                    .map { it to abs(parsed[it].first!!.evalD(x, ctx) - y) }.filter { !it.second.isNaN() }.minByOrNull { it.second }
                                trace = nearest?.let { it.first to x }
                                haptics.tick()
                            }
                        },
                ) {
                    val u = span / size.width
                    fun sx(x: Double) = ((x - cx) / u + size.width / 2).toFloat()
                    fun sy(y: Double) = (size.height / 2 - (y - cy) / u).toFloat()
                    val left = cx - span / 2
                    val right = cx + span / 2
                    val bottom = cy - size.height / 2 * u
                    val top = cy + size.height / 2 * u

                    // Grid at 1, 2 or 5 × 10ⁿ.
                    val raw = span / 6
                    val mag = 10.0.pow(floor(log10(raw)))
                    val step = when { raw / mag < 1.5 -> mag; raw / mag < 3.5 -> 2 * mag; raw / mag < 7.5 -> 5 * mag; else -> 10 * mag }
                    val axisY = sy(0.0).coerceIn(2f, size.height - 18.dp.toPx())
                    val axisX = sx(0.0).coerceIn(2f, size.width - 34.dp.toPx())
                    for (i in ceil(left / step).toLong()..floor(right / step).toLong()) {
                        val x = i * step
                        drawLine(if (i == 0L) c.textSecondary else c.separator, Offset(sx(x), 0f), Offset(sx(x), size.height), if (i == 0L) 1.5.dp.toPx() else 1.dp.toPx())
                        if (i != 0L && sx(x) in 0f..(size.width - 24.dp.toPx())) drawText(measurer, Format.short(x, 6), Offset(sx(x) + 3.dp.toPx(), axisY + 1.dp.toPx()), labelStyle)
                    }
                    for (i in ceil(bottom / step).toLong()..floor(top / step).toLong()) {
                        val y = i * step
                        drawLine(if (i == 0L) c.textSecondary else c.separator, Offset(0f, sy(y)), Offset(size.width, sy(y)), if (i == 0L) 1.5.dp.toPx() else 1.dp.toPx())
                        if (i != 0L && sy(y) in 0f..(size.height - 16.dp.toPx())) drawText(measurer, Format.short(y, 6), Offset(axisX + 4.dp.toPx(), sy(y) + 1.dp.toPx()), labelStyle)
                    }

                    parsed.forEachIndexed { k, (node, _) ->
                        if (node == null) return@forEachIndexed
                        val path = Path()
                        var pen = false
                        var last = 0.0
                        val stepPx = 2f
                        var px = 0f
                        while (px <= size.width) {
                            val y = node.evalD(cx + (px - size.width / 2) * u, ctx)
                            // Lift the pen at gaps and across poles such as tan 90°.
                            val jump = pen && abs(y - last) > (top - bottom) * 1.5 && (y > 0) != (last > 0)
                            if (y.isNaN() || y.isInfinite()) pen = false
                            else {
                                val py = sy(y).coerceIn(-size.height * 2, size.height * 3)
                                if (pen && !jump) path.lineTo(px, py) else path.moveTo(px, py)
                                pen = true
                                last = y
                            }
                            px += stepPx
                        }
                        drawPath(path, colors[k], style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }

                    trace?.let { (k, x) ->
                        val y = parsed[k].first?.evalD(x, ctx) ?: return@let
                        if (y.isNaN() || y.isInfinite()) return@let
                        val p = Offset(sx(x), sy(y))
                        drawCircle(colors[k].copy(alpha = 0.25f), 12.dp.toPx(), p)
                        drawCircle(colors[k], 5.dp.toPx(), p)
                    }
                }
                trace?.let { (k, x) ->
                    val y = parsed[k].first?.evalD(x, ctx)
                    if (y != null) Text(
                        "x = ${Format.short(x, 3)}   y = ${Format.short(y, 3)}",
                        style = QType.subhead, color = c.textPrimary,
                        modifier = Modifier.align(Alignment.TopCenter).padding(12.dp).glassSurface(RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
        item(key = "buttons") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallGlassButton("Reset view") { cx = 0.0; cy = 0.0; span = 12.0; trace = null }
                Chip("Radians", !degrees) { degrees = false; span = 12.0 }
                Chip("Degrees", degrees) { degrees = true; span = 720.0 }
            }
        }
        fields.forEachIndexed { i, f ->
            item(key = "f$i") {
                NumberField("y${"₁₂₃"[i]} =", f.value, { f.value = it; trace = null }, Modifier.fillMaxWidth(), hint = listOf("x^2 - 2", "sin(x)", "2x + 1")[i], keyboard = KeyboardType.Text, error = parsed[i].second != null)
            }
        }
        parsed.firstNotNullOfOrNull { it.second }?.let { e -> item(key = "err") { ErrorText(e) } }
        item(key = "note") { Note("Drag to move, pinch to zoom, tap near a curve to read a point. Try sin(x), sqrt(x), abs(x), 1/x or 2^x.") }
    }
}
