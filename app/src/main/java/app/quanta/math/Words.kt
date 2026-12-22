package app.quanta.math

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/** Numbers in words: "One lakh fifty thousand rupees", in the Indian or international system. */
object Words {
    private val ones = arrayOf(
        "", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
    )
    private val tens = arrayOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

    private fun below100(n: Int): String = when {
        n < 20 -> ones[n]
        n % 10 == 0 -> tens[n / 10]
        else -> tens[n / 10] + "-" + ones[n % 10]
    }

    private fun below1000(n: Int): String {
        val h = n / 100
        val r = n % 100
        return listOfNotNull(
            if (h > 0) ones[h] + " hundred" else null,
            if (r > 0) below100(r) else null,
        ).joinToString(" ")
    }

    /** Whole-number words. Indian: crore, lakh, thousand. International: billion, million, thousand. */
    fun integer(value: BigInteger, indian: Boolean = true): String {
        if (value.signum() == 0) return "zero"
        if (value.signum() < 0) return "minus " + integer(value.negate(), indian)
        val parts = ArrayList<String>()
        if (indian) {
            // Above 99 crore, the crore count itself is read out ("one thousand crore").
            val crore = BigInteger.valueOf(10_000_000L)
            val qr = value.divideAndRemainder(crore)
            if (qr[0].signum() > 0) parts += integer(qr[0], true) + " crore"
            var rest = qr[1].toLong()
            val lakh = rest / 100_000; rest %= 100_000
            val thousand = rest / 1000; rest %= 1000
            if (lakh > 0) parts += below100(lakh.toInt()) + " lakh"
            if (thousand > 0) parts += below100(thousand.toInt()) + " thousand"
            if (rest > 0) parts += below1000(rest.toInt())
        } else {
            val scales = listOf("", " thousand", " million", " billion", " trillion", " quadrillion", " quintillion")
            var v = value
            var i = 0
            val chunks = ArrayList<String>()
            val k = BigInteger.valueOf(1000)
            while (v.signum() > 0 && i < scales.size) {
                val qr = v.divideAndRemainder(k)
                val c = qr[1].toInt()
                if (c > 0) chunks += below1000(c) + scales[i]
                v = qr[0]
                i++
            }
            if (v.signum() > 0) return value.toString()
            parts += chunks.asReversed()
        }
        return parts.joinToString(" ")
    }

    /** "₹1,50,000.50" → "One lakh fifty thousand rupees and fifty paise". */
    fun rupees(amount: BigDecimal, indian: Boolean = true): String {
        val a = amount.setScale(2, RoundingMode.HALF_UP)
        val whole = a.toBigInteger()
        val paise = a.subtract(BigDecimal(whole)).abs().movePointRight(2).toInt()
        val r = integer(whole, indian) + if (whole == BigInteger.ONE) " rupee" else " rupees"
        val text = if (paise > 0) "$r and ${below100(paise)} paise" else r
        return text.replaceFirstChar { it.uppercase() } + " only"
    }

    /** Plain words for any number, with decimals read digit by digit ("point two five"). */
    fun number(amount: BigDecimal, indian: Boolean = true): String {
        val whole = amount.toBigInteger()
        val base = integer(whole, indian).let { if (amount.signum() < 0 && whole.signum() == 0) "minus $it" else it }
        val s = amount.abs().stripTrailingZeros().toPlainString()
        val dot = s.indexOf('.')
        val text = if (dot < 0) base else {
            val digits = s.substring(dot + 1).map { if (it == '0') "zero" else ones[it - '0'] }
            "$base point ${digits.joinToString(" ")}"
        }
        return text.replaceFirstChar { it.uppercase() }
    }
}
