package app.quanta.math

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.floor

/** Something went wrong while calculating. [message] is shown to the user as-is. */
class CalcError(message: String) : Exception(message)

/**
 * A number in Quanta. Arithmetic stays exact ([Rat]) as long as it can —
 * so 0.1 + 0.2 is exactly 3/10 and 1/3 × 3 is exactly 1. Transcendental
 * functions (sin, ln, …) produce [Real] doubles.
 */
sealed class Num {

    abstract fun toDouble(): Double
    abstract val isZero: Boolean
    abstract val isNegative: Boolean

    /** Exact rational n/d, always normalised: d > 0, gcd(n, d) = 1. */
    class Rat private constructor(val n: BigInteger, val d: BigInteger) : Num() {
        override fun toDouble(): Double =
            if (d == BigInteger.ONE) n.toDouble()
            else BigDecimal(n).divide(BigDecimal(d), MathContext.DECIMAL64).toDouble()

        override val isZero: Boolean get() = n.signum() == 0
        override val isNegative: Boolean get() = n.signum() < 0
        val isInteger: Boolean get() = d == BigInteger.ONE

        fun toBigDecimal(mc: MathContext = MC): BigDecimal =
            if (d == BigInteger.ONE) BigDecimal(n) else BigDecimal(n).divide(BigDecimal(d), mc)

        override fun equals(other: Any?): Boolean = other is Rat && other.n == n && other.d == d
        override fun hashCode(): Int = n.hashCode() * 31 + d.hashCode()
        override fun toString(): String = if (d == BigInteger.ONE) n.toString() else "$n/$d"

        companion object {
            fun of(n: BigInteger, d: BigInteger = BigInteger.ONE): Num {
                if (d.signum() == 0) throw CalcError("Can't divide by 0")
                var nn = n
                var dd = d
                if (dd.signum() < 0) { nn = nn.negate(); dd = dd.negate() }
                val g = nn.gcd(dd)
                if (g > BigInteger.ONE) { nn = nn.divide(g); dd = dd.divide(g) }
                // Keep sizes sane: absurdly long fractions turn into doubles.
                if (nn.bitLength() > MAX_BITS || dd.bitLength() > MAX_BITS) {
                    val v = BigDecimal(nn).divide(BigDecimal(dd), MathContext.DECIMAL64).toDouble()
                    return Real.of(v)
                }
                return Rat(nn, dd)
            }

            fun of(n: Long, d: Long = 1): Num = of(BigInteger.valueOf(n), BigInteger.valueOf(d))

            fun of(bd: BigDecimal): Num {
                val s = bd.stripTrailingZeros()
                return if (s.scale() <= 0) of(s.toBigIntegerExact())
                else of(s.unscaledValue(), BigInteger.TEN.pow(s.scale()))
            }
        }
    }

    /** An approximate (double) value. */
    class Real private constructor(val v: Double) : Num() {
        override fun toDouble(): Double = v
        override val isZero: Boolean get() = v == 0.0
        override val isNegative: Boolean get() = v < 0
        override fun toString(): String = v.toString()

        companion object {
            fun of(v: Double): Real {
                if (v.isNaN()) throw CalcError("Math error")
                if (v.isInfinite()) throw CalcError("Too large")
                return Real(if (v == -0.0) 0.0 else v)
            }
        }
    }

    // ---------- arithmetic ----------

    operator fun plus(o: Num): Num {
        val a = this
        return if (a is Rat && o is Rat) Rat.of(a.n * o.d + o.n * a.d, a.d * o.d) else Real.of(toDouble() + o.toDouble())
    }

    operator fun minus(o: Num): Num {
        val a = this
        return if (a is Rat && o is Rat) Rat.of(a.n * o.d - o.n * a.d, a.d * o.d) else Real.of(toDouble() - o.toDouble())
    }

    operator fun times(o: Num): Num {
        val a = this
        return if (a is Rat && o is Rat) Rat.of(a.n * o.n, a.d * o.d) else Real.of(toDouble() * o.toDouble())
    }

    operator fun div(o: Num): Num {
        if (o.isZero) throw CalcError("Can't divide by 0")
        val a = this
        return if (a is Rat && o is Rat) Rat.of(a.n * o.d, a.d * o.n) else Real.of(toDouble() / o.toDouble())
    }

    operator fun unaryMinus(): Num {
        val a = this
        return when (a) {
            is Rat -> Rat.of(a.n.negate(), a.d)
            is Real -> Real.of(-a.v)
        }
    }

    fun abs(): Num = if (isNegative) -this else this

    fun pow(e: Num): Num {
        val a = this
        if (a is Rat && e is Rat) {
            exactPow(a, e)?.let { return it }
        }
        val b = toDouble()
        val x = e.toDouble()
        if (b == 0.0 && x < 0) throw CalcError("Can't divide by 0")
        if (b < 0 && x != floor(x)) {
            // Odd roots of negatives are real: (−8)^(1/3) = −2.
            val inv = 1.0 / x
            if (abs(inv - Math.rint(inv)) < 1e-9 && Math.rint(inv).toLong() % 2L != 0L) {
                return Real.of(-Math.pow(-b, x))
            }
            throw CalcError("Math error")
        }
        return Real.of(Math.pow(b, x))
    }

    /** Integer value if this is a whole number, else null. */
    fun intValueOrNull(): BigInteger? {
        val a = this
        return when (a) {
            is Rat -> if (a.isInteger) a.n else null
            is Real -> if (a.v == floor(a.v) && abs(a.v) < 9e15) BigInteger.valueOf(a.v.toLong()) else null
        }
    }

    companion object {
        val MC = MathContext(40, RoundingMode.HALF_EVEN)
        private const val MAX_BITS = 6000
        // Lazy: Rat extends Num, so building one while Num itself is loading would crash.
        val ZERO: Num by lazy { Rat.of(0) }
        val ONE: Num by lazy { Rat.of(1) }
        val HUNDRED: Num by lazy { Rat.of(100) }

        /** Parses a plain decimal literal such as "12.5", ".5", "3E−4". */
        fun parse(s: String): Num {
            val clean = s.replace('−', '-').replace("ᴇ", "E")
            val t = if (clean.startsWith("E") || clean.startsWith("e")) "1$clean" else clean
            val bd = runCatching { BigDecimal(t) }.getOrElse { throw CalcError("Syntax error") }
            return Rat.of(bd)
        }

        private fun exactPow(b: Rat, e: Rat): Num? {
            if (e.isInteger) {
                val k = e.n
                if (k.signum() == 0) return ONE
                if (b.isZero) return if (k.signum() > 0) ZERO else throw CalcError("Can't divide by 0")
                if (k.abs() > BigInteger.valueOf(100_000)) return null
                val ki = k.abs().toInt()
                val bits = maxOf(b.n.bitLength(), b.d.bitLength()).toLong() * ki
                if (bits > 20_000) return null
                val num = b.n.pow(ki)
                val den = b.d.pow(ki)
                return if (k.signum() > 0) Rat.of(num, den) else Rat.of(den, num)
            }
            // Fractional exponent p/q: exact only if the root comes out exact.
            val q = e.d
            if (q > BigInteger.valueOf(12)) return null
            val qi = q.toInt()
            val negative = b.isNegative
            if (negative && qi % 2 == 0) throw CalcError("Math error")
            val rn = nthRootExact(b.n.abs(), qi) ?: return null
            val rd = nthRootExact(b.d, qi) ?: return null
            val root = Rat.of(if (negative) rn.negate() else rn, rd) as? Rat ?: return null
            return exactPow(root, Rat.of(e.n) as Rat)
        }

        /** Exact integer k-th root, or null if [x] isn't a perfect k-th power. */
        fun nthRootExact(x: BigInteger, k: Int): BigInteger? {
            if (x.signum() == 0) return BigInteger.ZERO
            val r = nthRootFloor(x, k)
            return if (r.pow(k) == x) r else null
        }

        fun nthRootFloor(x: BigInteger, k: Int): BigInteger {
            if (x.signum() == 0) return BigInteger.ZERO
            if (k == 1) return x
            // Newton's method from a guess above the root.
            val kb = BigInteger.valueOf(k.toLong())
            var r = BigInteger.ONE.shiftLeft(x.bitLength() / k + 1)
            while (true) {
                val next = (r.multiply(BigInteger.valueOf((k - 1).toLong())) + x.divide(r.pow(k - 1))).divide(kb)
                if (next >= r) break
                r = next
            }
            while (r.pow(k) > x) r -= BigInteger.ONE
            while ((r + BigInteger.ONE).pow(k) <= x) r += BigInteger.ONE
            return r
        }
    }
}
