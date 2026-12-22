package app.quanta.calc

/**
 * One keypress worth of expression: what the engine reads ([value]) and what the
 * display shows ([display]). "asin(" shows as "sin⁻¹(", "^(" opens a superscript.
 */
data class Tok(val value: String, val display: String = value) {
    /** Opens a raised exponent group ("^(", "10^(", "e^("). */
    val opensSuperscript: Boolean get() = value.endsWith("^(")
    val opens: Int get() = value.count { it == '(' }
    val closes: Int get() = value.count { it == ')' }
    val isDigitLike: Boolean get() = value.length == 1 && (value[0].isDigit() || value == ".")
    val isLiteral: Boolean get() = value.startsWith("{")

    companion object {
        fun digit(d: String) = Tok(d)
        val DOT = Tok(".")
        val PLUS = Tok("+")
        val MINUS = Tok("−")
        val TIMES = Tok("×")
        val DIVIDE = Tok("÷")
        val LPAREN = Tok("(")
        val RPAREN = Tok(")")
        val POW = Tok("^(", "")
        val SQUARE = Tok("²")
        val CUBE = Tok("³")
        val INV = Tok("⁻¹")
        val FACT = Tok("!")
        val PERCENT = Tok("%")
        val SQRT = Tok("√(")
        val CBRT = Tok("∛(")
        val XROOT = Tok("ˣ√(")
        val PI = Tok("π")
        val E = Tok("e")
        val EXP = Tok("E", "ᴇ")
        val ANS = Tok("Ans")
        val MEM = Tok("M")
        val NCR = Tok("nCr", "C")
        val NPR = Tok("nPr", "P")
        val MOD = Tok("mod", " mod ")
        val RAN = Tok("Ran#")
        val TEN_POW = Tok("10^(", "10")
        val E_POW = Tok("e^(", "e")
        val SIN = Tok("sin(")
        val COS = Tok("cos(")
        val TAN = Tok("tan(")
        val ASIN = Tok("asin(", "sin⁻¹(")
        val ACOS = Tok("acos(", "cos⁻¹(")
        val ATAN = Tok("atan(", "tan⁻¹(")
        val SINH = Tok("sinh(")
        val COSH = Tok("cosh(")
        val TANH = Tok("tanh(")
        val LOG = Tok("log(")
        val LN = Tok("ln(")
        val LOG2 = Tok("log2(", "log₂(")
        val ABS = Tok("abs(")

        /** Tokens that continue the previous answer when typed right after "=". */
        val OPERATORS = setOf("+", "−", "×", "÷", "^(", "²", "³", "⁻¹", "!", "%", "nCr", "nPr", "mod", "ˣ√(")

        fun encode(tokens: List<Tok>): String =
            tokens.joinToString("\u001F") { it.value + "\u001E" + it.display }

        fun decode(s: String): List<Tok> =
            if (s.isEmpty()) emptyList()
            else s.split('\u001F').map {
                val p = it.split('\u001E')
                Tok(p[0], p.getOrElse(1) { p[0] })
            }

        fun engineText(tokens: List<Tok>): String = tokens.joinToString("") { it.value }
    }
}

/** A run of display text at a superscript level (0 = baseline). */
data class Segment(val text: String, val level: Int, val isCursor: Boolean = false)

data class Rendered(
    val segments: List<Segment>,
    /** Character offset in the joined text where each token starts; last entry = total length. */
    val tokenStarts: List<Int>,
)

object Render {
    const val CURSOR = "\u200A"

    /**
     * Lays out tokens as display segments. Exponent groups are raised and their
     * own brackets hidden, so 2^(3+1) reads as 2³⁺¹ — just like a textbook.
     */
    fun layout(tokens: List<Tok>, cursor: Int?): Rendered {
        val segs = ArrayList<Segment>()
        val starts = ArrayList<Int>()
        var depth = 0
        val supStack = ArrayList<Int>()
        var offset = 0
        fun add(text: String, level: Int) {
            if (text.isEmpty()) return
            val last = segs.lastOrNull()
            if (last != null && !last.isCursor && last.level == level) segs[segs.size - 1] = last.copy(text = last.text + text)
            else segs += Segment(text, level)
            offset += text.length
        }
        tokens.forEachIndexed { i, t ->
            if (cursor == i) segs += Segment(CURSOR, supStack.size.coerceAtMost(2), isCursor = true)
            starts += offset
            val level = supStack.size.coerceAtMost(2)
            when {
                t.opensSuperscript -> {
                    add(t.display, level)
                    supStack += depth
                    depth += t.opens
                }
                t.value == ")" -> {
                    depth -= 1
                    if (supStack.isNotEmpty() && depth == supStack.last()) {
                        supStack.removeAt(supStack.size - 1)
                    } else add(")", level)
                }
                else -> {
                    add(t.display, level)
                    depth += t.opens - t.closes
                }
            }
        }
        if (cursor == tokens.size) segs += Segment(CURSOR, supStack.size.coerceAtMost(2), isCursor = true)
        starts += offset
        return Rendered(segs, starts)
    }

    /** Token boundary closest to a tapped character offset (offsets exclude the cursor). */
    fun boundaryAt(rendered: Rendered, charOffset: Int): Int {
        val s = rendered.tokenStarts
        var best = s.size - 1
        var bestDist = Int.MAX_VALUE
        s.forEachIndexed { i, start ->
            val d = kotlin.math.abs(start - charOffset)
            if (d < bestDist) { bestDist = d; best = i }
        }
        return best
    }
}
