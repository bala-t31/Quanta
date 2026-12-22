package app.quanta.math

import java.math.BigInteger
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sqrt

typealias Matrix = List<List<Num>>

private val TWO: BigInteger = BigInteger.valueOf(2)

/** Maths behind the Tools tab. Pure Kotlin, no Android. */
object Solvers {

    // ---------- equations ----------

    data class QuadraticResult(
        val discriminant: Num,
        val nature: String,
        /** Each root in its nicest exact form when coefficients are whole numbers. */
        val exact: List<String>,
        val decimal: List<String>,
        val vertex: Pair<Double, Double>,
    )

    fun quadratic(a: Num, b: Num, c: Num, fmt: FormatOptions = FormatOptions()): QuadraticResult {
        if (a.isZero) throw CalcError("a can't be 0 (that's a linear equation)")
        val d = b * b - Num.Rat.of(4) * a * c
        val dd = d.toDouble()
        val two_a = Num.Rat.of(2) * a
        val nature = when {
            dd > 0 -> if (isPerfectSquare(d)) "Two distinct real roots (rational)" else "Two distinct real roots (irrational)"
            dd == 0.0 -> "Two equal real roots"
            else -> "No real roots — two complex roots"
        }
        val exact = ArrayList<String>()
        val dec = ArrayList<String>()
        val bd = b.toDouble()
        val ad = two_a.toDouble()
        if (dd >= 0) {
            val sq = d.pow(Num.Rat.of(1, 2))
            if (sq is Num.Rat) {
                val r1 = (-b + sq) / two_a
                val r2 = (-b - sq) / two_a
                exact += pretty(r1, fmt); if (dd > 0) exact += pretty(r2, fmt)
                dec += Format.number(r1, fmt); if (dd > 0) dec += Format.number(r2, fmt)
            } else {
                surd(b, d, two_a)?.let { exact += it }
                val s = sqrt(dd)
                dec += Format.short((-bd + s) / ad, 6, fmt)
                dec += Format.short((-bd - s) / ad, 6, fmt)
            }
        } else {
            val re = -bd / ad
            val im = sqrt(-dd) / abs(ad)
            surd(b, d, two_a)?.let { exact += it }
            dec += "${Format.short(re, 6, fmt)} + ${Format.short(im, 6, fmt)}i"
            dec += "${Format.short(re, 6, fmt)} − ${Format.short(im, 6, fmt)}i"
        }
        val vx = -bd / ad
        val vy = a.toDouble() * vx * vx + bd * vx + c.toDouble()
        return QuadraticResult(d, nature, exact, dec, vx to vy)
    }

    private fun isPerfectSquare(d: Num): Boolean = d.pow(Num.Rat.of(1, 2)) is Num.Rat

    private fun pretty(n: Num, fmt: FormatOptions): String =
        Format.fraction(n)?.let { "${it.first}/${it.second}" } ?: Format.number(n, fmt)

    /** (−b ± k√m) / 2a in lowest terms, for whole-number coefficients. "i" when D < 0. */
    private fun surd(b: Num, d: Num, twoA: Num): String? {
        val bi = b.intValueOrNull() ?: return null
        val di = d.intValueOrNull() ?: return null
        var den = twoA.intValueOrNull() ?: return null
        val neg = di.signum() < 0
        var m = di.abs()
        var k = BigInteger.ONE
        var f = TWO
        while (f * f <= m && f < BigInteger.valueOf(100_000)) {
            val f2 = f * f
            while (m.mod(f2).signum() == 0) { m /= f2; k *= f }
            f += BigInteger.ONE
        }
        var nb = bi.negate()
        if (den.signum() < 0) { den = den.negate(); nb = nb.negate() }
        val g = nb.gcd(k).gcd(den)
        if (g > BigInteger.ONE) { nb /= g; k /= g; den /= g }
        val root = (if (k == BigInteger.ONE) "" else "$k") + (if (m == BigInteger.ONE) "" else "√$m") + (if (neg) "i" else "")
        val rootText = if (root.isEmpty()) "1" else root
        val top = if (nb.signum() == 0) "±$rootText" else "${nb.toString().replace('-', '−')} ± $rootText"
        return if (den == BigInteger.ONE) top else "($top) / $den"
    }

    /** Real and complex roots of ax³ + bx² + cx + d = 0, as display strings. */
    fun cubic(a: Double, b: Double, c: Double, d: Double, fmt: FormatOptions = FormatOptions()): List<String> {
        if (a == 0.0) throw CalcError("a can't be 0")
        val p = b / a; val q = c / a; val r = d / a
        // Depressed cubic t³ + At + B = 0 with x = t − p/3.
        val aa = q - p * p / 3
        val bb = 2 * p * p * p / 27 - p * q / 3 + r
        val disc = bb * bb / 4 + aa * aa * aa / 27
        val shift = -p / 3
        fun f(x: Double) = Format.short(clean(x), 6, fmt)
        return when {
            abs(disc) < 1e-12 -> {
                val u = cbrt(-bb / 2)
                listOf(f(2 * u + shift), f(-u + shift)).distinct()
            }
            disc > 0 -> {
                val u = cbrt(-bb / 2 + sqrt(disc))
                val v = cbrt(-bb / 2 - sqrt(disc))
                val re = -(u + v) / 2 + shift
                val im = abs(sqrt(3.0) / 2 * (u - v))
                listOf(f(u + v + shift), "${f(re)} + ${f(im)}i", "${f(re)} − ${f(im)}i")
            }
            else -> {
                val m = 2 * sqrt(-aa / 3)
                val theta = acos((3 * bb / (aa * m)).coerceIn(-1.0, 1.0)) / 3
                (0..2).map { k -> m * cos(theta - 2 * Math.PI * k / 3) + shift }.sorted().map { f(it) }
            }
        }
    }

    private fun clean(x: Double) = if (abs(x) < 1e-11) 0.0 else x

    /** Solves an n×n linear system exactly. Returns null when there's no unique solution. */
    fun linear(m: List<List<Num>>, rhs: List<Num>): List<Num>? {
        val n = m.size
        val a = Array(n) { i -> Array(n + 1) { j -> if (j < n) m[i][j] else rhs[i] } }
        for (col in 0 until n) {
            val pivot = (col until n).firstOrNull { !a[it][col].isZero } ?: return null
            if (pivot != col) { val t = a[pivot]; a[pivot] = a[col]; a[col] = t }
            val pv = a[col][col]
            for (j in col..n) a[col][j] = a[col][j] / pv
            for (i in 0 until n) if (i != col && !a[i][col].isZero) {
                val factor = a[i][col]
                for (j in col..n) a[i][j] = a[i][j] - factor * a[col][j]
            }
        }
        return (0 until n).map { a[it][n] }
    }

    // ---------- matrices ----------

    fun det(m: Matrix): Num {
        val n = m.size
        val a = Array(n) { i -> Array(n) { j -> m[i][j] } }
        var det: Num = Num.ONE
        for (col in 0 until n) {
            val pivot = (col until n).firstOrNull { !a[it][col].isZero } ?: return Num.ZERO
            if (pivot != col) { val t = a[pivot]; a[pivot] = a[col]; a[col] = t; det = -det }
            det = det * a[col][col]
            for (i in col + 1 until n) {
                val factor = a[i][col] / a[col][col]
                for (j in col until n) a[i][j] = a[i][j] - factor * a[col][j]
            }
        }
        return det
    }

    fun inverse(m: Matrix): Matrix? {
        val n = m.size
        val a = Array(n) { i -> Array(2 * n) { j -> if (j < n) m[i][j] else if (j - n == i) Num.ONE else Num.ZERO } }
        for (col in 0 until n) {
            val pivot = (col until n).firstOrNull { !a[it][col].isZero } ?: return null
            if (pivot != col) { val t = a[pivot]; a[pivot] = a[col]; a[col] = t }
            val pv = a[col][col]
            for (j in 0 until 2 * n) a[col][j] = a[col][j] / pv
            for (i in 0 until n) if (i != col && !a[i][col].isZero) {
                val factor = a[i][col]
                for (j in 0 until 2 * n) a[i][j] = a[i][j] - factor * a[col][j]
            }
        }
        return (0 until n).map { i -> (0 until n).map { j -> a[i][n + j] } }
    }

    fun transpose(m: Matrix): Matrix = m[0].indices.map { j -> m.indices.map { i -> m[i][j] } }

    fun add(a: Matrix, b: Matrix, sign: Int = 1): Matrix =
        a.indices.map { i -> a[i].indices.map { j -> if (sign > 0) a[i][j] + b[i][j] else a[i][j] - b[i][j] } }

    fun multiply(a: Matrix, b: Matrix): Matrix {
        if (a[0].size != b.size) throw CalcError("Columns of A must equal rows of B")
        return a.indices.map { i ->
            b[0].indices.map { j ->
                var s: Num = Num.ZERO
                for (k in b.indices) s = s + a[i][k] * b[k][j]
                s
            }
        }
    }

    fun rank(m: Matrix): Int {
        val rows = m.size
        val cols = m[0].size
        val a = Array(rows) { i -> Array(cols) { j -> m[i][j] } }
        var rank = 0
        for (col in 0 until cols) {
            if (rank == rows) break
            val pivot = (rank until rows).firstOrNull { !a[it][col].isZero } ?: continue
            val t = a[pivot]; a[pivot] = a[rank]; a[rank] = t
            for (i in rank + 1 until rows) {
                val factor = a[i][col] / a[rank][col]
                for (j in col until cols) a[i][j] = a[i][j] - factor * a[rank][j]
            }
            rank++
        }
        return rank
    }

    // ---------- statistics ----------

    data class Stats(
        val n: Double, val sum: Double, val mean: Double, val median: Double, val modes: List<Double>,
        val popSd: Double, val sampleSd: Double, val variance: Double, val min: Double, val max: Double,
        val q1: Double, val q3: Double, val sumSquares: Double,
    )

    /** Values with frequencies (all 1 for a plain list). */
    fun stats(values: List<Pair<Double, Double>>): Stats {
        if (values.isEmpty()) throw CalcError("Enter some numbers")
        val n = values.sumOf { it.second }
        if (n <= 0) throw CalcError("Frequencies must be positive")
        val sum = values.sumOf { it.first * it.second }
        val mean = sum / n
        val sumSq = values.sumOf { it.first * it.first * it.second }
        val variance = values.sumOf { (it.first - mean) * (it.first - mean) * it.second } / n
        val sampleVar = if (n > 1) variance * n / (n - 1) else Double.NaN
        val sorted = values.sortedBy { it.first }
        fun quantile(q: Double): Double {
            // Position in the expanded data (inclusive method).
            val pos = q * (n - 1)
            val lo = kotlin.math.floor(pos)
            val frac = pos - lo
            fun valueAt(index: Double): Double {
                var acc = 0.0
                for ((x, f) in sorted) { acc += f; if (index < acc) return x }
                return sorted.last().first
            }
            val a = valueAt(lo)
            val b = valueAt(lo + 1)
            return a + (b - a) * frac
        }
        val maxF = values.groupBy { it.first }.mapValues { e -> e.value.sumOf { it.second } }
        val top = maxF.values.maxOrNull() ?: 0.0
        val modes = if (maxF.size > 1 && maxF.values.all { it == top }) emptyList() else maxF.filterValues { it == top }.keys.sorted()
        return Stats(
            n, sum, mean, quantile(0.5), modes, sqrt(variance), sqrt(sampleVar), variance,
            sorted.first().first, sorted.last().first, quantile(0.25), quantile(0.75), sumSq,
        )
    }

    /** "4, 8 15:3 16" → values; "x:f" means x appears f times. */
    fun parseValues(text: String): List<Pair<Double, Double>> =
        text.split(',', ' ', '\n', ';', '\t').filter { it.isNotBlank() }.map { token ->
            val parts = token.split(':', '×', 'x')
            val x = parts[0].replace('−', '-').toDoubleOrNull() ?: throw CalcError("“$token” isn't a number")
            val f = parts.getOrNull(1)?.toDoubleOrNull() ?: 1.0
            x to f
        }

    // ---------- complex & vectors ----------

    data class Complex(val re: Double, val im: Double) {
        operator fun plus(o: Complex) = Complex(re + o.re, im + o.im)
        operator fun minus(o: Complex) = Complex(re - o.re, im - o.im)
        operator fun times(o: Complex) = Complex(re * o.re - im * o.im, re * o.im + im * o.re)
        operator fun div(o: Complex): Complex {
            val d = o.re * o.re + o.im * o.im
            if (d == 0.0) throw CalcError("Can't divide by 0")
            return Complex((re * o.re + im * o.im) / d, (im * o.re - re * o.im) / d)
        }
        val abs: Double get() = hypot(re, im)
        val argDegrees: Double get() = Math.toDegrees(atan2(im, re))
        val conj: Complex get() = Complex(re, -im)

        fun format(fmt: FormatOptions = FormatOptions()): String {
            val r = Format.short(clean(re), 6, fmt)
            val i = Format.short(abs(clean(im)), 6, fmt)
            return when {
                clean(im) == 0.0 -> r
                clean(re) == 0.0 -> (if (im < 0) "−" else "") + "${i}i"
                else -> "$r ${if (im < 0) "−" else "+"} ${i}i"
            }
        }
    }

    data class Vec(val x: Double, val y: Double, val z: Double) {
        operator fun plus(o: Vec) = Vec(x + o.x, y + o.y, z + o.z)
        operator fun minus(o: Vec) = Vec(x - o.x, y - o.y, z - o.z)
        fun dot(o: Vec) = x * o.x + y * o.y + z * o.z
        fun cross(o: Vec) = Vec(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
        val length: Double get() = sqrt(x * x + y * y + z * z)
        fun format(fmt: FormatOptions = FormatOptions()) =
            "${Format.short(clean(x), 4, fmt)}i ${sign(y)} ${Format.short(abs(clean(y)), 4, fmt)}j ${sign(z)} ${Format.short(abs(clean(z)), 4, fmt)}k"
        private fun sign(v: Double) = if (v < 0) "−" else "+"
    }

    // ---------- calculus & numeric solving ----------

    fun derivative(f: (Double) -> Double, x: Double): Double {
        // Richardson-extrapolated central difference.
        val h = 1e-3 * maxOf(1.0, abs(x))
        fun d(h: Double) = (f(x + h) - f(x - h)) / (2 * h)
        return (4 * d(h / 2) - d(h)) / 3
    }

    fun integrate(f: (Double) -> Double, a: Double, b: Double): Double {
        if (a == b) return 0.0
        fun simpson(a: Double, b: Double, fa: Double, fm: Double, fb: Double) = (b - a) / 6 * (fa + 4 * fm + fb)
        fun adapt(a: Double, b: Double, fa: Double, fm: Double, fb: Double, whole: Double, eps: Double, depth: Int): Double {
            val m = (a + b) / 2
            val lm = (a + m) / 2
            val rm = (m + b) / 2
            val flm = f(lm)
            val frm = f(rm)
            val left = simpson(a, m, fa, flm, fm)
            val right = simpson(m, b, fm, frm, fb)
            if (depth <= 0 || abs(left + right - whole) <= 15 * eps) return left + right + (left + right - whole) / 15
            return adapt(a, m, fa, flm, fm, left, eps / 2, depth - 1) + adapt(m, b, fm, frm, fb, right, eps / 2, depth - 1)
        }
        val fa = f(a); val fb = f(b); val fm = f((a + b) / 2)
        val r = adapt(a, b, fa, fm, fb, simpson(a, b, fa, fm, fb), 1e-10, 40)
        if (r.isNaN() || r.isInfinite()) throw CalcError("The integral doesn't converge here")
        return r
    }

    /**
     * Finds x with f(x) = 0 by scanning 80 orders of magnitude for a sign change, then
     * bisecting. Positive roots come first (lengths, masses and times usually are).
     */
    fun findRoot(f: (Double) -> Double): Double? {
        fun ok(x: Double) = !x.isNaN() && !x.isInfinite()
        val positives = (-320..320).map { Math.pow(10.0, it / 8.0) }
        for (candidates in listOf(positives, positives.map { -it })) {
            var prevX = Double.NaN
            var prevF = Double.NaN
            for (x in candidates) {
                val fx = f(x)
                if (!ok(fx)) { prevX = Double.NaN; continue }
                if (fx == 0.0) return x
                if (ok(prevX) && (prevF < 0) != (fx < 0)) bisect(f, prevX, x, prevF)?.let { return it }
                prevX = x; prevF = fx
            }
        }
        return if (f(0.0) == 0.0) 0.0 else null
    }

    private fun bisect(f: (Double) -> Double, a0: Double, b0: Double, fa: Double): Double? {
        var a = a0
        var b = b0
        val limit = maxOf(abs(fa), abs(f(b0)))
        repeat(200) {
            val m = (a + b) / 2
            val fm = f(m)
            if (fm.isNaN()) return null
            if (fm == 0.0 || m == a || m == b) return if (abs(fm) <= limit) m else null
            if ((fm < 0) == (fa < 0)) a = m else b = m
        }
        // A pole flips sign too, but f blows up there instead of vanishing.
        val m = (a + b) / 2
        return if (abs(f(m)) <= limit) m else null
    }

    /** Solves "lhs = rhs" for [target], given the other variables. */
    fun solveFormula(equation: String, target: String, known: Map<String, Double>, degrees: Boolean = true): Double {
        val sides = equation.split('=')
        if (sides.size != 2) throw CalcError("Bad formula")
        val names = known.keys + target
        val lhs = Engine.parse(sides[0], names)
        val rhs = Engine.parse(sides[1], names)
        val ctx = Engine.DCtx(degrees, target, known)
        // "v = u + at" solved for v is just the right-hand side.
        if (sides[0].trim() == target) {
            val v = rhs.evalD(Double.NaN, ctx)
            if (!v.isNaN()) { if (v.isInfinite()) throw CalcError("Can't divide by 0"); return v }
        }
        val f = { x: Double -> lhs.evalD(x, ctx) - rhs.evalD(x, ctx) }
        val root = findRoot(f) ?: throw CalcError("No solution for these values")
        // Snap to a clean value if it's essentially one.
        val rounded = java.math.BigDecimal(root).round(java.math.MathContext(12)).toDouble()
        return if (abs(f(rounded)) <= abs(f(root)) * 10 + 1e-12) rounded else root
    }

    // ---------- number theory ----------

    fun primeFactors(n0: BigInteger): List<Pair<BigInteger, Int>> {
        var n = n0.abs()
        if (n < TWO) return emptyList()
        val out = ArrayList<Pair<BigInteger, Int>>()
        var p = TWO
        var steps = 0
        while (p * p <= n && steps < 2_000_000) {
            var k = 0
            while (n.mod(p).signum() == 0) { n /= p; k++ }
            if (k > 0) out += p to k
            p = if (p == TWO) BigInteger.valueOf(3) else p + TWO
            steps++
        }
        if (n > BigInteger.ONE) out += n to 1
        return out
    }

    fun hcf(list: List<BigInteger>): BigInteger = list.reduce { a, b -> a.gcd(b) }

    fun lcm(list: List<BigInteger>): BigInteger = list.reduce { a, b ->
        if (a.signum() == 0 || b.signum() == 0) BigInteger.ZERO else (a * b).abs() / a.gcd(b)
    }

    // ---------- significant figures ----------

    /** Counts significant figures in a typed number ("0.00450" → 3, "1200" → 2, "1200." → 4). */
    fun sigFigs(text: String): Int {
        val t = text.trim().replace(",", "").removePrefix("-").removePrefix("−").removePrefix("+")
        val mantissa = t.split('e', 'E')[0]
        if (mantissa.isEmpty() || mantissa.any { !it.isDigit() && it != '.' }) throw CalcError("Type a number")
        val digits = mantissa.replace(".", "")
        val trimmedLead = digits.trimStart('0')
        if (trimmedLead.isEmpty()) return 1
        return if (mantissa.contains('.')) trimmedLead.length else trimmedLead.trimEnd('0').length
    }

    fun roundSig(value: Double, sig: Int): String {
        if (value == 0.0) return "0"
        val bd = java.math.BigDecimal(value).round(java.math.MathContext(sig, java.math.RoundingMode.HALF_UP))
        return if (bd.abs() >= java.math.BigDecimal("1E9") || bd.abs() < java.math.BigDecimal("1E-6")) bd.toString() else bd.toPlainString()
    }
}
