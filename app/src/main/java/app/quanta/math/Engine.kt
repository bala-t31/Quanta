package app.quanta.math

import java.math.BigDecimal
import java.math.BigInteger
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Quanta's expression engine.
 *
 * Understands what the keypad types (×, ÷, −, ², ³, ⁻¹, √, ∛, ˣ√, !, %, π, e, E, Ans,
 * nCr, nPr, mod, sin⁻¹ as "asin", …) and plain typing (*, /, -, sqrt, pi). Rules match a
 * school scientific calculator:
 *  - −2² = −4, 2^3^2 = 2^9, implicit multiplication binds tighter than ÷ (1÷2π = 1/(2π))
 *  - a + b% = a + a·b/100, a − b% likewise; a × b% = a·b/100; b% alone = b/100
 *  - unclosed brackets are closed for you
 * Exact {n/d} and {r:double} literals let the app insert previous results losslessly.
 */
object Engine {

    data class Context(
        val degrees: Boolean = true,
        val vars: Map<String, Num> = emptyMap(),
    )

    // ---------- public API ----------

    fun evaluate(expr: String, ctx: Context = Context()): Num = parse(expr, ctx.vars.keys).eval(ctx)

    fun evaluateOrNull(expr: String, ctx: Context = Context()): Num? =
        runCatching { evaluate(expr, ctx) }.getOrNull()

    /** Parses once; evaluate many times (graphs, solvers). */
    fun parse(expr: String, variables: Set<String> = emptySet()): Node {
        val tokens = Lexer(expr, variables).lex()
        if (tokens.size <= 1) throw CalcError("Syntax error")
        return Parser(tokens).parseAll()
    }

    /** Exact literal for inserting a result back into an expression. */
    fun literal(n: Num): String = when (n) {
        is Num.Rat -> "{${n.n}/${n.d}}"
        is Num.Real -> "{r:${n.v}}"
    }

    val FUNCTIONS = setOf(
        "sin", "cos", "tan", "asin", "acos", "atan",
        "sinh", "cosh", "tanh", "asinh", "acosh", "atanh",
        "log", "ln", "log2", "sqrt", "cbrt", "abs", "exp", "root", "logb",
        "floor", "ceil", "round",
    )
    private val CONSTANTS = setOf("π", "pi", "e", "Ans", "Ran#")
    private val WORD_OPS = setOf("nCr", "nPr", "mod")

    // ---------- lexer ----------

    private sealed interface Tok {
        data class NumLit(val value: Num) : Tok
        data class Id(val name: String) : Tok
        data class Op(val op: String) : Tok
        data object LParen : Tok
        data object RParen : Tok
        data object Comma : Tok
        data object End : Tok
    }

    private class Lexer(private val s: String, variables: Set<String>) {
        private val names: List<String> = (FUNCTIONS + CONSTANTS + WORD_OPS + variables)
            .sortedByDescending { it.length }
        private val out = ArrayList<Tok>()
        private var i = 0

        fun lex(): List<Tok> {
            while (i < s.length) {
                val c = s[i]
                when {
                    c.isWhitespace() -> i++
                    c.isDigit() || c == '.' -> number()
                    c == 'E' && (i + 1 < s.length && (s[i + 1].isDigit() || s[i + 1] == '−' || s[i + 1] == '-' || s[i + 1] == '+')) -> number()
                    c == '{' -> literal()
                    c == '(' -> { out += Tok.LParen; i++ }
                    c == ')' -> { out += Tok.RParen; i++ }
                    c == ',' -> { out += Tok.Comma; i++ }
                    s.startsWith("ˣ√", i) -> { out += Tok.Op("xroot"); i += 2 }
                    s.startsWith("⁻¹", i) -> { out += Tok.Op("inv"); i += 2 }
                    c == '+' -> { out += Tok.Op("+"); i++ }
                    c == '-' || c == '−' -> { out += Tok.Op("-"); i++ }
                    c == '*' || c == '×' || c == '·' -> { out += Tok.Op("*"); i++ }
                    c == '/' || c == '÷' -> { out += Tok.Op("/"); i++ }
                    c == '^' -> { out += Tok.Op("^"); i++ }
                    c == '!' -> { out += Tok.Op("!"); i++ }
                    c == '%' -> { out += Tok.Op("%"); i++ }
                    c == '²' -> { out += Tok.Op("sq"); i++ }
                    c == '³' -> { out += Tok.Op("cube"); i++ }
                    c == '√' -> { out += Tok.Id("sqrt"); i++ }
                    c == '∛' -> { out += Tok.Id("cbrt"); i++ }
                    c == 'π' -> { out += Tok.Id("π"); i++ }
                    s.startsWith("log2(", i) -> { out += Tok.Id("log2"); i += 4 }
                    isNameChar(c) -> identifier()
                    else -> throw CalcError("Syntax error")
                }
            }
            out += Tok.End
            return out
        }

        private fun isNameChar(c: Char) = c.isLetter() || c == '#' || c == '_' || c in '₀'..'₉'

        private fun number() {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            if (i < s.length && s[i] == 'E') {
                val save = i
                i++
                if (i < s.length && (s[i] == '-' || s[i] == '−' || s[i] == '+')) i++
                if (i < s.length && s[i].isDigit()) {
                    while (i < s.length && s[i].isDigit()) i++
                } else i = save
            }
            val text = s.substring(start, i)
            if (text.count { it == '.' } > 1 || text == ".") throw CalcError("Syntax error")
            out += Tok.NumLit(Num.parse(if (text.startsWith(".")) "0$text" else text))
        }

        private fun literal() {
            val end = s.indexOf('}', i)
            if (end < 0) throw CalcError("Syntax error")
            val body = s.substring(i + 1, end)
            i = end + 1
            val v: Num = if (body.startsWith("r:")) {
                Num.Real.of(body.removePrefix("r:").toDoubleOrNull() ?: throw CalcError("Syntax error"))
            } else {
                val parts = body.split('/')
                val n = parts[0].toBigIntegerOrNull() ?: throw CalcError("Syntax error")
                val d = parts.getOrNull(1)?.toBigIntegerOrNull() ?: BigInteger.ONE
                Num.Rat.of(n, d)
            }
            out += Tok.NumLit(v)
        }

        private fun identifier() {
            val start = i
            while (i < s.length && isNameChar(s[i]) && !s.startsWith("log2(", i)) i++
            var run = s.substring(start, i)
            // Split a run like "sinx" or "2πr" into known names, longest first.
            while (run.isNotEmpty()) {
                val name = names.firstOrNull { run.startsWith(it) }
                    ?: throw CalcError("Unknown “${run.take(1)}”")
                out += if (name in WORD_OPS) Tok.Op(name) else Tok.Id(name)
                run = run.substring(name.length)
            }
        }
    }

    // ---------- syntax tree ----------

    sealed interface Node {
        fun eval(ctx: Context): Num
        fun evalD(x: Double, ctx: DCtx): Double
    }

    /** Fast double evaluation context (graphs, solvers). [xName] is the free variable. */
    class DCtx(val degrees: Boolean, val xName: String = "x", val vars: Map<String, Double> = emptyMap())

    private class NumNode(val v: Num) : Node {
        private val d = v.toDouble()
        override fun eval(ctx: Context) = v
        override fun evalD(x: Double, ctx: DCtx) = d
    }

    private class VarNode(val name: String) : Node {
        override fun eval(ctx: Context): Num = when (name) {
            "π", "pi" -> Num.Real.of(Math.PI)
            "e" -> Num.Real.of(Math.E)
            "Ran#" -> Num.Rat.of((Math.random() * 1000).toLong(), 1000)
            else -> ctx.vars[name] ?: throw CalcError(if (name == "Ans") "No answer yet" else "Enter $name")
        }

        override fun evalD(x: Double, ctx: DCtx): Double = when (name) {
            "π", "pi" -> Math.PI
            "e" -> Math.E
            "Ran#" -> Math.random()
            ctx.xName -> x
            else -> ctx.vars[name] ?: Double.NaN
        }
    }

    private class Neg(val a: Node) : Node {
        override fun eval(ctx: Context) = -a.eval(ctx)
        override fun evalD(x: Double, ctx: DCtx) = -a.evalD(x, ctx)
    }

    private class Pct(val a: Node) : Node {
        override fun eval(ctx: Context) = a.eval(ctx) / Num.HUNDRED
        override fun evalD(x: Double, ctx: DCtx) = a.evalD(x, ctx) / 100.0
    }

    private class Bin(val op: String, val a: Node, val b: Node) : Node {
        override fun eval(ctx: Context): Num {
            val l = a.eval(ctx)
            // a ± b% means "a plus/minus b percent of a".
            if ((op == "+" || op == "-") && b is Pct) {
                val p = l * b.a.eval(ctx) / Num.HUNDRED
                return if (op == "+") l + p else l - p
            }
            val r = b.eval(ctx)
            return when (op) {
                "+" -> l + r
                "-" -> l - r
                "*" -> l * r
                "/" -> l / r
                "^" -> l.pow(r)
                "xroot" -> {
                    if (l.isZero) throw CalcError("Math error")
                    r.pow(Num.ONE / l)
                }
                "mod" -> mod(l, r)
                "nCr" -> combinations(l, r, choose = true)
                "nPr" -> combinations(l, r, choose = false)
                else -> throw CalcError("Syntax error")
            }
        }

        override fun evalD(x: Double, ctx: DCtx): Double {
            val l = a.evalD(x, ctx)
            if ((op == "+" || op == "-") && b is Pct) {
                val p = l * b.a.evalD(x, ctx) / 100.0
                return if (op == "+") l + p else l - p
            }
            val r = b.evalD(x, ctx)
            return when (op) {
                "+" -> l + r
                "-" -> l - r
                "*" -> l * r
                "/" -> l / r
                "^" -> powD(l, r)
                "xroot" -> powD(r, 1.0 / l)
                "mod" -> l - r * floor(l / r)
                "nCr", "nPr" -> runCatching {
                    combinations(Num.Real.of(l), Num.Real.of(r), op == "nCr").toDouble()
                }.getOrDefault(Double.NaN)
                else -> Double.NaN
            }
        }
    }

    private class Post(val op: String, val a: Node) : Node {
        override fun eval(ctx: Context): Num {
            val v = a.eval(ctx)
            return when (op) {
                "sq" -> v * v
                "cube" -> v * v * v
                "inv" -> Num.ONE / v
                "!" -> factorial(v)
                else -> throw CalcError("Syntax error")
            }
        }

        override fun evalD(x: Double, ctx: DCtx): Double {
            val v = a.evalD(x, ctx)
            return when (op) {
                "sq" -> v * v
                "cube" -> v * v * v
                "inv" -> 1.0 / v
                "!" -> if (v < 0 && v == floor(v)) Double.NaN else gamma(v + 1)
                else -> Double.NaN
            }
        }
    }

    private class Func(val name: String, val args: List<Node>) : Node {
        override fun eval(ctx: Context): Num {
            val v = args.map { it.eval(ctx) }
            fun one(): Num {
                if (v.size != 1) throw CalcError("$name needs 1 value")
                return v[0]
            }
            return when (name) {
                "sin" -> Trig.sin(one(), ctx.degrees)
                "cos" -> Trig.cos(one(), ctx.degrees)
                "tan" -> Trig.tan(one(), ctx.degrees)
                "asin" -> Trig.asin(one(), ctx.degrees)
                "acos" -> Trig.acos(one(), ctx.degrees)
                "atan" -> Trig.atan(one(), ctx.degrees)
                "sinh" -> real(kotlin.math.sinh(one().toDouble()))
                "cosh" -> real(kotlin.math.cosh(one().toDouble()))
                "tanh" -> real(kotlin.math.tanh(one().toDouble()))
                "asinh" -> real(kotlin.math.asinh(one().toDouble()))
                "acosh" -> one().let { if (it.toDouble() < 1) throw CalcError("Math error") else real(kotlin.math.acosh(it.toDouble())) }
                "atanh" -> one().let { if (abs(it.toDouble()) >= 1) throw CalcError("Math error") else real(kotlin.math.atanh(it.toDouble())) }
                "log" -> if (v.size == 2) logBase(v[1], v[0]) else logBase(one(), Num.Rat.of(10))
                "logb" -> if (v.size == 2) logBase(v[1], v[0]) else throw CalcError("logb needs base, value")
                "ln" -> one().let { if (it is Num.Rat && it == Num.ONE) Num.ZERO else positive(it) { d -> ln(d) } }
                "log2" -> logBase(one(), Num.Rat.of(2))
                "sqrt" -> one().let { if (it.isNegative) throw CalcError("Math error") else it.pow(Num.Rat.of(1, 2)) }
                "cbrt" -> one().pow(Num.Rat.of(1, 3))
                "root" -> if (v.size == 2) v[1].pow(Num.ONE / v[0]) else throw CalcError("root needs n, value")
                "abs" -> one().abs()
                "exp" -> one().let { if (it.isZero) Num.ONE else real(kotlin.math.exp(it.toDouble())) }
                "floor" -> Num.Rat.of(floorBig(one()))
                "ceil" -> (-one()).let { Num.Rat.of(floorBig(it).negate()) }
                "round" -> Num.Rat.of(floorBig(one() + Num.Rat.of(1, 2)))
                else -> throw CalcError("Unknown $name")
            }
        }

        override fun evalD(x: Double, ctx: DCtx): Double {
            val v = DoubleArray(args.size) { args[it].evalD(x, ctx) }
            val a = if (v.isNotEmpty()) v[0] else Double.NaN
            val toRad = if (ctx.degrees) Math.PI / 180 else 1.0
            return when (name) {
                "sin" -> kotlin.math.sin(a * toRad)
                "cos" -> kotlin.math.cos(a * toRad)
                "tan" -> kotlin.math.tan(a * toRad)
                "asin" -> kotlin.math.asin(a) / toRad
                "acos" -> kotlin.math.acos(a) / toRad
                "atan" -> kotlin.math.atan(a) / toRad
                "sinh" -> kotlin.math.sinh(a)
                "cosh" -> kotlin.math.cosh(a)
                "tanh" -> kotlin.math.tanh(a)
                "asinh" -> kotlin.math.asinh(a)
                "acosh" -> kotlin.math.acosh(a)
                "atanh" -> kotlin.math.atanh(a)
                "log" -> if (v.size == 2) ln(v[1]) / ln(v[0]) else kotlin.math.log10(a)
                "logb" -> if (v.size == 2) ln(v[1]) / ln(v[0]) else Double.NaN
                "ln" -> ln(a)
                "log2" -> ln(a) / ln(2.0)
                "sqrt" -> sqrt(a)
                "cbrt" -> Math.cbrt(a)
                "root" -> if (v.size == 2) powD(v[1], 1.0 / v[0]) else Double.NaN
                "abs" -> abs(a)
                "exp" -> kotlin.math.exp(a)
                "floor" -> floor(a)
                "ceil" -> kotlin.math.ceil(a)
                "round" -> floor(a + 0.5)
                else -> Double.NaN
            }
        }
    }

    private class Mul(val a: Node, val b: Node) : Node {
        override fun eval(ctx: Context) = a.eval(ctx) * b.eval(ctx)
        override fun evalD(x: Double, ctx: DCtx) = a.evalD(x, ctx) * b.evalD(x, ctx)
    }

    // ---------- parser ----------

    private class Parser(val t: List<Tok>) {
        var p = 0
        val peek: Tok get() = t[p]
        fun next(): Tok = t[p++]
        fun isOp(vararg ops: String): Boolean = (peek as? Tok.Op)?.op in ops

        fun parseAll(): Node {
            val n = expr()
            // Stray closing brackets at the end are ignored; anything else is an error.
            while (peek == Tok.RParen) next()
            if (peek != Tok.End) throw CalcError("Syntax error")
            return n
        }

        fun expr(): Node {
            var left = mult()
            while (isOp("+", "-")) {
                val op = (next() as Tok.Op).op
                left = Bin(op, left, mult())
            }
            return left
        }

        fun mult(): Node {
            var left = implicit()
            while (isOp("*", "/", "mod")) {
                val op = (next() as Tok.Op).op
                left = Bin(op, left, implicit())
            }
            return left
        }

        /** "2π", "3(4)", "2sin(30)" — juxtaposition multiplies, and binds tighter than ÷. */
        fun implicit(): Node {
            var left = comb()
            while (startsPrimary()) left = Mul(left, comb())
            return left
        }

        fun startsPrimary(): Boolean = peek is Tok.NumLit || peek == Tok.LParen || peek is Tok.Id

        fun comb(): Node {
            var left = unary()
            while (isOp("nCr", "nPr")) {
                val op = (next() as Tok.Op).op
                left = Bin(op, left, unary())
            }
            return left
        }

        fun unary(): Node {
            if (isOp("-")) { next(); return Neg(unary()) }
            if (isOp("+")) { next(); return unary() }
            return power()
        }

        fun power(): Node {
            val base = postfix()
            if (isOp("^")) { next(); return Bin("^", base, unary()) }
            if (isOp("xroot")) { next(); return Bin("xroot", base, unary()) }
            return base
        }

        fun postfix(): Node {
            var n = primary()
            while (true) {
                n = when {
                    isOp("!") -> { next(); Post("!", n) }
                    isOp("sq") -> { next(); Post("sq", n) }
                    isOp("cube") -> { next(); Post("cube", n) }
                    isOp("inv") -> { next(); Post("inv", n) }
                    isOp("%") -> { next(); Pct(n) }
                    else -> return n
                }
            }
        }

        fun primary(): Node {
            return when (val k = next()) {
                is Tok.NumLit -> NumNode(k.value)
                Tok.LParen -> {
                    if (peek == Tok.RParen) throw CalcError("Syntax error")
                    val e = expr()
                    if (peek == Tok.RParen) next() else if (peek != Tok.End) throw CalcError("Syntax error")
                    e
                }
                is Tok.Id -> {
                    if (k.name in FUNCTIONS) {
                        if (peek == Tok.LParen) {
                            next()
                            val args = ArrayList<Node>()
                            if (peek == Tok.RParen) throw CalcError("Syntax error")
                            args += expr()
                            while (peek == Tok.Comma) { next(); args += expr() }
                            if (peek == Tok.RParen) next() else if (peek != Tok.End) throw CalcError("Syntax error")
                            Func(k.name, args)
                        } else {
                            if (peek == Tok.End) throw CalcError("Syntax error")
                            Func(k.name, listOf(power()))
                        }
                    } else VarNode(k.name)
                }
                else -> throw CalcError("Syntax error")
            }
        }
    }

    // ---------- helpers ----------

    private fun real(d: Double): Num = Num.Real.of(d)

    private inline fun positive(x: Num, f: (Double) -> Double): Num {
        if (x.isNegative || x.isZero) throw CalcError("Math error")
        return real(f(x.toDouble()))
    }

    private fun logBase(x: Num, base: Num): Num {
        if (x.isNegative || x.isZero || base.isNegative || base.isZero || base == Num.ONE) throw CalcError("Math error")
        // Exact when x is an integer power of an integer base: log₁₀ 1000 = 3, log₂ 1/8 = −3.
        if (x is Num.Rat && base is Num.Rat && base.isInteger) {
            exactLog(x, base.n)?.let { return Num.Rat.of(it.toLong()) }
        }
        return real(ln(x.toDouble()) / ln(base.toDouble()))
    }

    private fun exactLog(x: Num.Rat, b: BigInteger): Int? {
        if (b <= BigInteger.ONE) return null
        fun powerOf(v: BigInteger): Int? {
            var k = 0
            var c = v
            while (c > BigInteger.ONE) {
                val qr = c.divideAndRemainder(b)
                if (qr[1].signum() != 0) return null
                c = qr[0]
                k++
            }
            return if (c == BigInteger.ONE) k else null
        }
        return when {
            x.d == BigInteger.ONE -> powerOf(x.n)
            x.n == BigInteger.ONE -> powerOf(x.d)?.let { -it }
            else -> null
        }
    }

    fun floorBig(x: Num): BigInteger = when (x) {
        is Num.Rat -> {
            val qr = x.n.divideAndRemainder(x.d)
            if (qr[1].signum() < 0) qr[0] - BigInteger.ONE else qr[0]
        }
        is Num.Real -> BigDecimal(floor(x.v)).toBigInteger()
    }

    private fun mod(a: Num, b: Num): Num {
        if (b.isZero) throw CalcError("Can't divide by 0")
        return a - b * Num.Rat.of(floorBig(a / b))
    }

    private fun factorial(v: Num): Num {
        val n = v.intValueOrNull()
        if (n == null) {
            val d = v.toDouble()
            if (d < 0 && d == floor(d)) throw CalcError("Math error")
            return real(gamma(d + 1))
        }
        if (n.signum() < 0) throw CalcError("Math error")
        if (n > BigInteger.valueOf(3000)) throw CalcError("Too large")
        var r = BigInteger.ONE
        for (i in 2..n.toInt()) r *= BigInteger.valueOf(i.toLong())
        return Num.Rat.of(r)
    }

    private fun combinations(nv: Num, rv: Num, choose: Boolean): Num {
        val n = nv.intValueOrNull() ?: throw CalcError("Math error")
        val r = rv.intValueOrNull() ?: throw CalcError("Math error")
        if (n.signum() < 0 || r.signum() < 0 || r > n) throw CalcError("Math error")
        if (n > BigInteger.valueOf(1_000_000)) throw CalcError("Too large")
        val ni = n.toLong()
        var k = r.toLong()
        if (choose && k > ni - k) k = ni - k
        var num = BigInteger.ONE
        for (i in 0 until k) num *= BigInteger.valueOf(ni - i)
        if (!choose) return Num.Rat.of(num)
        var den = BigInteger.ONE
        for (i in 2..k) den *= BigInteger.valueOf(i)
        return Num.Rat.of(num / den)
    }

    private fun powD(b: Double, e: Double): Double {
        if (b < 0 && e != floor(e)) {
            val inv = 1.0 / e
            if (abs(inv - Math.rint(inv)) < 1e-9 && Math.rint(inv).toLong() % 2L != 0L) return -Math.pow(-b, e)
        }
        return Math.pow(b, e)
    }

    /** Lanczos approximation of Γ(x). */
    fun gamma(x: Double): Double {
        if (x < 0.5) return Math.PI / (kotlin.math.sin(Math.PI * x) * gamma(1 - x))
        val g = 7.0
        val c = doubleArrayOf(
            0.99999999999980993, 676.5203681218851, -1259.1392167224028, 771.32342877765313,
            -176.61502916214059, 12.507343278686905, -0.13857109526572012,
            9.9843695780195716e-6, 1.5056327351493116e-7,
        )
        val xx = x - 1
        var a = c[0]
        val t = xx + g + 0.5
        for (i in 1 until 9) a += c[i] / (xx + i)
        return sqrt(2 * Math.PI) * Math.pow(t, xx + 0.5) * kotlin.math.exp(-t) * a
    }
}
