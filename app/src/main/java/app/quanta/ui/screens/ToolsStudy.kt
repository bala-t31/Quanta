package app.quanta.ui.screens

import androidx.compose.ui.text.style.TextOverflow
import app.quanta.math.Matrix
import java.math.BigInteger
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.quanta.AppContainer
import app.quanta.data.AppSettings
import app.quanta.math.CalcError
import app.quanta.math.Engine
import app.quanta.math.Format
import app.quanta.math.FormatOptions
import app.quanta.math.Num
import app.quanta.math.Solvers
import app.quanta.ui.components.*
import app.quanta.ui.theme.Q
import app.quanta.ui.theme.QType
import app.quanta.util.rememberHaptics

/** Fraction where that's nicer (2/3), decimal otherwise. */
private fun nice(n: Num, s: AppSettings): String =
    if (n is Num.Rat && !n.isInteger) {
        val f = Format.fraction(n)
        val d = Format.short(n, 6, FormatOptions(indian = s.indianGrouping))
        if (f != null && f.second.length <= 5) "${f.first}/${f.second}  ≈ $d" else d
    } else Format.short(n, 6, FormatOptions(indian = s.indianGrouping))

// ---------- equations ----------

@Composable
fun EquationTool(s: AppSettings, onBack: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(0) }
    val v = List(12) { i -> field("eq$mode-$i") }
    val fmt = FormatOptions(indian = s.indianGrouping)
    SheetPage("Equations", onBack) {
        item { SegmentedControl(listOf("ax²", "ax³", "x, y", "x, y, z"), mode, { mode = it }) }
        when (mode) {
            0, 1 -> {
                val names = if (mode == 0) listOf("a", "b", "c") else listOf("a", "b", "c", "d")
                item { Equation(if (mode == 0) "ax² + bx + c = 0" else "ax³ + bx² + cx + d = 0") }
                names.chunked(2).forEachIndexed { r, pair ->
                    item(key = "in$mode$r") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEachIndexed { j, n ->
                                val st = v[r * 2 + j]
                                NumberField(n, st.value, { st.value = it }, Modifier.weight(1f), keyboard = SignedKeys)
                            }
                        }
                    }
                }
                val k = names.indices.map { num(v[it].value) }
                if (k.all { it != null }) {
                    val co = k.filterNotNull()
                    if (mode == 0) {
                        val (r, err) = attempt { Solvers.quadratic(co[0], co[1], co[2], fmt) }
                        if (r != null) {
                            item { HeroResult("Roots", (r.exact.ifEmpty { r.decimal }).joinToString(" , "), sub = r.nature) }
                            results("r", buildList {
                                r.decimal.forEachIndexed { i, d -> add("x${if (r.decimal.size > 1) "₁₂"[i].toString() else ""}" to d) }
                                add("Discriminant (b² − 4ac)" to nice(r.discriminant, s))
                                add("Sum of roots (−b/a)" to nice(-co[1] / co[0], s))
                                add("Product of roots (c/a)" to nice(co[2] / co[0], s))
                                add("Vertex" to "(${Format.short(r.vertex.first, 4, fmt)}, ${Format.short(r.vertex.second, 4, fmt)})")
                            })
                        } else item { ErrorText(err ?: "") }
                    } else {
                        val (r, err) = attempt { Solvers.cubic(co[0].toDouble(), co[1].toDouble(), co[2].toDouble(), co[3].toDouble(), fmt) }
                        if (r != null) results("r", r.mapIndexed { i, x -> "x${"₁₂₃"[i]}" to x }) else item { ErrorText(err ?: "") }
                    }
                }
            }
            else -> {
                val n = if (mode == 2) 2 else 3
                val names = listOf("x", "y", "z").take(n)
                item { Equation(if (n == 2) "ax + by = c" else "ax + by + cz = d") }
                for (r in 0 until n) item(key = "sys$mode$r") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (j in 0..n) {
                            val st = v[r * (n + 1) + j]
                            NumberField(if (j < n) names[j] else "=", st.value, { st.value = it }, Modifier.weight(1f), keyboard = SignedKeys)
                        }
                    }
                }
                val g = (0 until n * (n + 1)).map { num(v[it].value) }
                if (g.all { it != null }) {
                    val a = g.filterNotNull()
                    val (sol, err) = attempt { Solvers.linear((0 until n).map { r -> a.subList(r * (n + 1), r * (n + 1) + n) }, (0 until n).map { r -> a[r * (n + 1) + n] }) }
                    if (sol != null) results("r", names.mapIndexed { i, name -> name to nice(sol[i], s) })
                    else item { ErrorText(err ?: "No unique solution: the equations are parallel or the same.") }
                }
            }
        }
        item { Note("Fractions like 2/3 work in every box.") }
    }
}

@Composable
private fun Equation(text: String) {
    Text(text, style = QType.title, color = Q.colors.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
}

// ---------- matrices ----------

@Composable
fun MatrixTool(s: AppSettings, onBack: () -> Unit) {
    var size by rememberSaveable { mutableStateOf(2) }
    val a = List(9) { field("ma$it") }
    val b = List(9) { field("mb$it") }
    fun read(m: List<MutableState<String>>): Matrix? {
        val cells = (0 until size * size).map { num(m[it].value) }
        if (cells.any { it == null }) return null
        return cells.filterNotNull().chunked(size)
    }
    SheetPage("Matrices", onBack) {
        item { SegmentedControl(listOf("2 × 2", "3 × 3"), size - 2, { size = it + 2 }) }
        item { MatrixInput("A", a, size) }
        item { MatrixInput("B (optional)", b, size) }
        val ma = read(a); val mb = read(b)
        if (ma != null) {
            val det = Solvers.det(ma)
            item { HeroResult("Determinant of A", nice(det, s)) }
            item { MatrixCard("A⁻¹", Solvers.inverse(ma), "A is singular (|A| = 0), so it has no inverse.") }
            item { MatrixCard("Aᵀ", Solvers.transpose(ma)) }
            item { MatrixCard("A²", Solvers.multiply(ma, ma)) }
            results("rank", listOf("Rank of A" to "${Solvers.rank(ma)}"))
            if (mb != null) {
                item { MatrixCard("A × B", Solvers.multiply(ma, mb)) }
                item { MatrixCard("B × A", Solvers.multiply(mb, ma)) }
                item { MatrixCard("A + B", Solvers.add(ma, mb)) }
                item { MatrixCard("A − B", Solvers.add(ma, mb, -1)) }
                results("detb", listOf("Determinant of B" to nice(Solvers.det(mb), s)))
            }
        } else item { Note("Fill in every box of A. Add B to multiply, add and subtract.") }
    }
}

@Composable
private fun MatrixInput(label: String, m: List<MutableState<String>>, size: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label(label)
        for (r in 0 until size) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (j in 0 until size) {
                val st = m[r * size + j]
                NumberField("${r + 1},${j + 1}", st.value, { st.value = it }, Modifier.weight(1f), keyboard = SignedKeys)
            }
        }
    }
}

@Composable
private fun MatrixCard(title: String, m: Matrix?, missing: String = "") {
    val c = Q.colors
    QCard(Modifier.fillMaxWidth(), padding = 18.dp) {
        Text(title, style = QType.bodyStrong, color = c.accent)
        Spacer(Modifier.height(8.dp))
        if (m == null) Text(missing, style = QType.caption, color = c.textSecondary)
        else m.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                row.forEach { x ->
                    val f = Format.fraction(x)
                    Text(
                        if (f != null && f.second.length <= 4) "${f.first}/${f.second}" else Format.short(x, 4),
                        style = QType.title.copy(fontSize = 18.sp), color = c.textPrimary, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

// ---------- statistics ----------

@Composable
fun StatsTool(s: AppSettings, onBack: () -> Unit) {
    var t by field("stats")
    val fmt = FormatOptions(indian = s.indianGrouping)
    fun f(v: Double) = Format.short(v, 6, fmt)
    SheetPage("Statistics", onBack) {
        item { NumberField("Numbers, separated by commas or spaces", t, { t = it }, Modifier.fillMaxWidth(), hint = "4, 8, 15, 16, 23", keyboard = KeyboardType.Text) }
        item { Note("For a frequency table, write value:frequency, e.g. 10:3, 20:5, 30:2.") }
        if (t.isNotBlank()) {
            val (r, err) = attempt { Solvers.stats(Solvers.parseValues(t)) }
            if (r != null) {
                item { HeroResult("Mean", f(r.mean), sub = "from ${f(r.n)} values") }
                results("r", listOf(
                    "Median" to f(r.median), "Mode" to if (r.modes.isEmpty()) "No mode" else r.modes.joinToString(", ") { f(it) },
                    "Standard deviation (σ)" to f(r.popSd), "Sample SD (s)" to f(r.sampleSd), "Variance (σ²)" to f(r.variance),
                    "Sum (Σx)" to f(r.sum), "Σx²" to f(r.sumSquares), "Smallest" to f(r.min), "Largest" to f(r.max),
                    "Range" to f(r.max - r.min), "Q₁" to f(r.q1), "Q₃" to f(r.q3),
                ))
            } else item { ErrorText(err ?: "") }
        }
    }
}

// ---------- complex numbers ----------

@Composable
fun ComplexTool(s: AppSettings, onBack: () -> Unit) {
    var ar by field("car"); var ai by field("cai"); var br by field("cbr"); var bi by field("cbi")
    val fmt = FormatOptions(indian = s.indianGrouping)
    fun f(v: Double) = Format.short(v, 6, fmt)
    fun read(re: String, im: String) = if (re.isBlank() && im.isBlank()) null else Solvers.Complex(dbl(re) ?: 0.0, dbl(im) ?: 0.0)
    SheetPage("Complex numbers", onBack) {
        item { Label("Z₁ = A + BI") }
        item { Pair2({ NumberField("Real", ar, { ar = it }, it, keyboard = SignedKeys) }, { NumberField("Imaginary", ai, { ai = it }, it, "i", keyboard = SignedKeys) }) }
        item { Label("Z₂") }
        item { Pair2({ NumberField("Real", br, { br = it }, it, keyboard = SignedKeys) }, { NumberField("Imaginary", bi, { bi = it }, it, "i", keyboard = SignedKeys) }) }
        val z = read(ar, ai); val w = read(br, bi)
        if (z != null) results("one", listOf(
            "Modulus |z₁|" to f(z.abs), "Argument" to "${f(z.argDegrees)}°", "Conjugate" to z.conj.format(fmt),
            "Polar form" to "${Format.short(z.abs, 3, fmt)} (cos ${Format.short(z.argDegrees, 2, fmt)}° + i sin ${Format.short(z.argDegrees, 2, fmt)}°)", "z₁²" to (z * z).format(fmt),
        ))
        if (z != null && w != null) results("two", listOf(
            "z₁ + z₂" to (z + w).format(fmt), "z₁ − z₂" to (z - w).format(fmt), "z₁ × z₂" to (z * w).format(fmt),
            "z₁ ÷ z₂" to (attempt { (z / w).format(fmt) }.first ?: "Can't divide by 0"),
        ))
    }
}

// ---------- vectors ----------

@Composable
fun VectorTool(s: AppSettings, onBack: () -> Unit) {
    val v = List(6) { field("v$it") }
    val fmt = FormatOptions(indian = s.indianGrouping)
    fun f(x: Double) = Format.short(x, 6, fmt)
    fun read(o: Int) = if ((o until o + 3).all { v[it].value.isBlank() }) null else Solvers.Vec(dbl(v[o].value) ?: 0.0, dbl(v[o + 1].value) ?: 0.0, dbl(v[o + 2].value) ?: 0.0)
    SheetPage("Vectors", onBack) {
        listOf("A", "B").forEachIndexed { r, name ->
            item(key = "l$name") { Label("VECTOR $name") }
            item(key = "v$name") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("i", "j", "k").forEachIndexed { j, n ->
                        val st = v[r * 3 + j]
                        NumberField(n, st.value, { st.value = it }, Modifier.weight(1f), keyboard = SignedKeys)
                    }
                }
            }
        }
        val a = read(0); val b = read(3)
        if (a != null) results("a", listOf("|A|" to f(a.length)))
        if (a != null && b != null) {
            val m = a.length * b.length
            results("ab", listOf(
                "A · B" to f(a.dot(b)), "A × B" to a.cross(b).format(fmt), "|A × B|" to f(a.cross(b).length),
                "Angle between" to if (m == 0.0) "—" else "${Format.short(Math.toDegrees(kotlin.math.acos((a.dot(b) / m).coerceIn(-1.0, 1.0))), 4, fmt)}°",
                "A + B" to (a + b).format(fmt), "A − B" to (a - b).format(fmt), "|B|" to f(b.length),
                "Projection of A on B" to if (b.length == 0.0) "—" else f(a.dot(b) / b.length),
            ))
        }
    }
}

// ---------- calculus ----------

@Composable
fun CalculusTool(s: AppSettings, onBack: () -> Unit) {
    var fx by field("cfx", "x^2"); var at by field("cat"); var lo by field("clo"); var hi by field("chi")
    val fmt = FormatOptions(indian = s.indianGrouping)
    SheetPage("Calculus", onBack) {
        item { NumberField("f(x)", fx, { fx = it }, Modifier.fillMaxWidth(), hint = "x^2 + sin(x)", keyboard = KeyboardType.Text) }
        val (node, err) = attempt { Engine.parse(functionText(fx), setOf("x")) }
        if (node == null) { if (fx.isNotBlank()) item { ErrorText(err ?: "") } }
        // Calculus is always in radians: d/dx sin x = cos x only holds there.
        val ctx = Engine.DCtx(degrees = false)
        val f = { x: Double -> node?.evalD(x, ctx) ?: Double.NaN }
        item { Label("DERIVATIVE AT A POINT") }
        item { NumberField("x =", at, { at = it }, Modifier.fillMaxWidth(), keyboard = SignedKeys) }
        val x0 = dbl(at)
        if (node != null && x0 != null) {
            item { HeroResult("f′(${at.trim()})", Format.short(Solvers.derivative(f, x0), 6, fmt), sub = "f(${at.trim()}) = ${Format.short(f(x0), 6, fmt)}") }
        }
        item { Label("DEFINITE INTEGRAL") }
        item { Pair2({ NumberField("From", lo, { lo = it }, it, keyboard = SignedKeys) }, { NumberField("To", hi, { hi = it }, it, keyboard = SignedKeys) }) }
        val a = dbl(lo); val b = dbl(hi)
        if (node != null && a != null && b != null) {
            val (v, e) = attempt { Solvers.integrate(f, a, b) }
            if (v != null) item { HeroResult("∫ f(x) dx", Format.short(v, 6, fmt)) } else item { ErrorText(e ?: "") }
        }
        item { Note("Angles are in radians here. Answers are numerical, for checking your working.") }
    }
}

/** Lets people type y = …, or f(x) = …. */
internal fun functionText(t: String): String = t.substringAfter('=').trim()

// ---------- factors ----------

@Composable
fun FactorsTool(onBack: () -> Unit) {
    var t by field("fac")
    val list = t.split(',', ' ').filter { it.isNotBlank() }.mapNotNull { it.toBigIntegerOrNull() }.filter { it.signum() > 0 && it.bitLength() <= 48 }.take(8)
    SheetPage("HCF, LCM & factors", onBack) {
        item { NumberField("Whole numbers, separated by commas", t, { t = it }, Modifier.fillMaxWidth(), hint = "12, 18, 30", keyboard = KeyboardType.Text) }
        if (list.size >= 2) {
            item { HeroResult("HCF (GCD)", Solvers.hcf(list).toString()) }
            item { HeroResult("LCM", Format.group(Solvers.lcm(list).toString())) }
        }
        items(list.distinct(), key = { it.toString() }) { n ->
            val f = remember(n) { Solvers.primeFactors(n) }
            QCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                ResultRow(
                    "$n",
                    if (n == BigInteger.ONE) "Neither prime nor composite"
                    else if (f.size == 1 && f[0].second == 1) "Prime"
                    else f.joinToString(" × ") { (p, k) -> if (k == 1) "$p" else "$p" + "$k".map { "⁰¹²³⁴⁵⁶⁷⁸⁹"[it - '0'] }.joinToString("") },
                )
            }
        }
    }
}
