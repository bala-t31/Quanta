package app.quanta.math

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs

/** How numbers are shown. */
data class FormatOptions(
    /** 12,34,567 (Indian) vs 1,234,567 (international). */
    val indian: Boolean = true,
    /** Fixed decimal places, or -1 for automatic. */
    val decimals: Int = -1,
    /** Significant digits in automatic mode. */
    val sig: Int = 12,
    /** Group digits at all. */
    val grouping: Boolean = true,
)

object Format {

    const val MINUS = '−'

    /**
     * Display string for [n]. Large and tiny numbers use "E" notation ("1.5E−7");
     * the UI draws that as ×10⁻⁷.
     */
    fun number(n: Num, o: FormatOptions = FormatOptions()): String {
        val bd = toBigDecimal(n) ?: return "0"
        return decimal(bd, o)
    }

    fun toBigDecimal(n: Num): BigDecimal? {
        val bd = when (n) {
            is Num.Rat -> n.toBigDecimal(MathContext(40, RoundingMode.HALF_EVEN))
            // Round away binary noise first: 0.30000000000000004 → 0.3.
            is Num.Real -> BigDecimal(n.v).round(MathContext(15, RoundingMode.HALF_EVEN))
        }
        return if (bd.signum() == 0) null else bd
    }

    fun decimal(value: BigDecimal, o: FormatOptions = FormatOptions()): String {
        if (value.signum() == 0) return "0"
        val a = value.abs()
        val sci = a >= BigDecimal("1E15") || (a < BigDecimal("1E-6") && o.decimals < 0) ||
            (o.decimals >= 0 && a < BigDecimal.ONE.movePointLeft(o.decimals) && a < BigDecimal("1E-6"))
        val text = if (sci) {
            scientific(value, if (o.decimals >= 0) o.decimals + 1 else minOf(o.sig, 12))
        } else {
            val r = if (o.decimals >= 0) value.setScale(o.decimals, RoundingMode.HALF_UP)
            else value.round(MathContext(o.sig, RoundingMode.HALF_EVEN)).stripTrailingZeros()
            val plain = if (o.decimals >= 0) r.toPlainString() else r.toPlainString()
            group(plain, o)
        }
        return text.replace('-', MINUS)
    }

    private fun scientific(value: BigDecimal, sig: Int): String {
        val r = value.round(MathContext(sig, RoundingMode.HALF_EVEN))
        val exp = r.precision() - r.scale() - 1
        val mantissa = r.movePointLeft(exp).stripTrailingZeros().toPlainString()
        return mantissa + "E" + exp.toString()
    }

    /** Inserts separators into the integer part. */
    fun group(plain: String, o: FormatOptions = FormatOptions()): String {
        if (!o.grouping) return plain
        val neg = plain.startsWith("-")
        val body = plain.removePrefix("-")
        val dot = body.indexOf('.')
        val int = if (dot >= 0) body.substring(0, dot) else body
        val frac = if (dot >= 0) body.substring(dot) else ""
        val grouped = if (o.indian) groupIndian(int) else groupWestern(int)
        return (if (neg) "-" else "") + grouped + frac
    }

    private fun groupWestern(s: String): String {
        if (s.length <= 3) return s
        val sb = StringBuilder()
        s.forEachIndexed { i, c ->
            if (i > 0 && (s.length - i) % 3 == 0) sb.append(',')
            sb.append(c)
        }
        return sb.toString()
    }

    private fun groupIndian(s: String): String {
        if (s.length <= 3) return s
        val last3 = s.takeLast(3)
        val rest = s.dropLast(3)
        val sb = StringBuilder()
        rest.forEachIndexed { i, c ->
            if (i > 0 && (rest.length - i) % 2 == 0) sb.append(',')
            sb.append(c)
        }
        return "$sb,$last3"
    }

    /** n/d for a fraction result, or null when the number isn't a (reasonable) fraction. */
    fun fraction(n: Num): Pair<String, String>? {
        val r: Num.Rat = when (n) {
            is Num.Rat -> n
            is Num.Real -> approximateFraction(n.v) ?: return null
        }
        if (r.isInteger) return null
        if (r.d > BigInteger.valueOf(1_000_000_000L) || r.n.abs() > BigInteger("1000000000000")) return null
        val sign = if (r.isNegative) "$MINUS" else ""
        return (sign + r.n.abs().toString()) to r.d.toString()
    }

    /** Continued-fraction approximation, accepted only if it's essentially exact. */
    fun approximateFraction(v: Double): Num.Rat? {
        if (v.isNaN() || v.isInfinite() || abs(v) > 1e12) return null
        var x = abs(v)
        var h0 = 0L; var h1 = 1L
        var k0 = 1L; var k1 = 0L
        repeat(30) {
            val a = kotlin.math.floor(x).toLong()
            val h2 = a * h1 + h0
            val k2 = a * k1 + k0
            if (k2 > 1_000_000L) return null
            h0 = h1; h1 = h2; k0 = k1; k1 = k2
            val approx = h1.toDouble() / k1.toDouble()
            if (abs(approx - abs(v)) <= 1e-12 * maxOf(1.0, abs(v))) {
                val sign = if (v < 0) -1L else 1L
                return Num.Rat.of(sign * h1, k1) as? Num.Rat
            }
            val f = x - a
            if (f < 1e-15) return null
            x = 1.0 / f
        }
        return null
    }

    /** Plain machine-readable text (for copying): full precision, no grouping. */
    fun plain(n: Num): String = when (n) {
        is Num.Rat -> {
            val bd = n.toBigDecimal(MathContext(20, RoundingMode.HALF_EVEN)).stripTrailingZeros()
            if (bd.abs() >= BigDecimal("1E20")) bd.round(MathContext(16)).toString() else bd.toPlainString()
        }
        is Num.Real -> BigDecimal(n.v).round(MathContext(15)).stripTrailingZeros().let {
            if (it.abs() >= BigDecimal("1E20") || (it.signum() != 0 && it.abs() < BigDecimal("1E-10"))) it.toString() else it.toPlainString()
        }
    }

    /** Short display used in converters and tools: up to [maxDecimals] places, grouped. */
    fun short(v: Double, maxDecimals: Int = 4, o: FormatOptions = FormatOptions()): String {
        if (v.isNaN() || v.isInfinite()) return "—"
        if (v == 0.0) return "0"
        val a = abs(v)
        if (a >= 1e15 || a < 1e-6) return scientific(BigDecimal(v), 6).replace('-', MINUS)
        val bd = BigDecimal(v).round(MathContext(15)).setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros()
        return group(bd.toPlainString(), o).replace('-', MINUS)
    }

    fun short(n: Num, maxDecimals: Int = 4, o: FormatOptions = FormatOptions()): String = when (n) {
        is Num.Rat -> {
            val bd = n.toBigDecimal()
            if (bd.abs() >= BigDecimal("1E15") || (bd.signum() != 0 && bd.abs() < BigDecimal("1E-6"))) short(n.toDouble(), maxDecimals, o)
            else if (bd.signum() == 0) "0"
            else group(bd.setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString(), o).replace('-', MINUS)
        }
        is Num.Real -> short(n.v, maxDecimals, o)
    }
}
