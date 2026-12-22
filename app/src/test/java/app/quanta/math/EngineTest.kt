package app.quanta.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger

class EngineTest {
    private val ctx = Engine.Context(degrees = true, vars = mapOf("Ans" to Num.Rat.of(5), "x" to Num.Rat.of(2)))
    private fun ev(s: String, c: Engine.Context = ctx): String =
        try { Format.number(Engine.evaluate(s, c)) } catch (e: CalcError) { "ERR" }

    @Test fun exactArithmetic() {
        assertEquals("0.3", ev("0.1+0.2"))
        assertEquals("0.333333333333", ev("1÷3"))
        assertEquals("1", ev("1÷3×3"))
        assertEquals("1,23,45,67,89,000", ev("123456789×1000"))
    }

    @Test fun precedence() {
        assertEquals("−4", ev("−2²"))
        assertEquals("512", ev("2^3^2"))
        assertEquals("14", ev("2(3+4)"))
        assertEquals("6", ev("3x"))
        assertEquals("6", ev("Ans+1"))
        assertEquals("5", ev("(2+3"))
        assertEquals("43", ev("4²+3³"))
        assertEquals("0.5", ev("2^(−1)"))
    }

    @Test fun percent() {
        assertEquals("220", ev("200+10%"))
        assertEquals("180", ev("200−10%"))
        assertEquals("5", ev("50×10%"))
        assertEquals("0.1", ev("10%"))
    }

    @Test fun trigDegrees() {
        assertEquals("0.5", ev("sin(30)"))
        assertEquals("0.5", ev("cos(60)"))
        assertEquals("1", ev("tan(45)"))
        assertEquals("ERR", ev("tan(90)"))
        assertEquals("30", ev("asin(0.5)"))
        assertEquals("0", ev("sin(π)", ctx.copy(degrees = false)))
    }

    @Test fun rootsPowersLogs() {
        assertEquals("4", ev("√(16)"))
        assertEquals("1.41421356237", ev("√(2)"))
        assertEquals("−2", ev("∛(−8)"))
        assertEquals("3", ev("3ˣ√27"))
        assertEquals("2", ev("4^(0.5)"))
        assertEquals("3", ev("log(1000)"))
        assertEquals("1", ev("ln(e)"))
        assertEquals("3", ev("log2(8)"))
        assertEquals("ERR", ev("√(−1)"))
        assertEquals("ERR", ev("1÷0"))
    }

    @Test fun combinatorics() {
        assertEquals("120", ev("5!"))
        assertEquals("10", ev("5nCr2"))
        assertEquals("20", ev("5nPr2"))
        assertEquals("1", ev("10 mod 3"))
        assertEquals("0.886226925453", ev("0.5!"))
    }

    @Test fun notation() {
        assertEquals("2,000", ev("2E3"))
        assertEquals("1.5E−7", ev("1.5E−7"))
        assertEquals("1E17", ev("100000000000000000"))
    }

    @Test fun fractions() {
        assertEquals("1" to "2", Format.fraction(Engine.evaluate("1÷3+1÷6")))
        assertEquals("1" to "2", Format.fraction(Engine.evaluate("sin(30)")))
    }

    @Test fun literalsRoundTrip() {
        val v = Engine.evaluate("1÷7")
        assertEquals(v, Engine.evaluate(Engine.literal(v) + "×1"))
    }

    @Test fun words() {
        assertEquals("One lakh fifty thousand rupees and fifty paise only", Words.rupees(BigDecimal("150000.50")))
        assertEquals("one hundred twenty-three crore forty-five lakh sixty-seven thousand eight hundred ninety", Words.integer(BigInteger("1234567890")))
        assertTrue(Words.integer(BigInteger("1234567890"), false).startsWith("one billion"))
    }

    @Test fun grouping() {
        assertEquals("−1,234,567.5", Format.decimal(BigDecimal("-1234567.5"), FormatOptions(indian = false)))
        assertEquals("12,34,567", Format.decimal(BigDecimal("1234567")))
    }

    @Test fun solvers() {
        val r = Solvers.quadratic(Num.Rat.of(1), Num.Rat.of(-3), Num.Rat.of(2))
        assertEquals(listOf("2", "1"), r.exact)
        val s = Solvers.quadratic(Num.Rat.of(1), Num.Rat.of(2), Num.Rat.of(-1))
        assertEquals(listOf("−1 ± √2"), s.exact)
        val lin = Solvers.linear(listOf(listOf(Num.Rat.of(2), Num.Rat.of(1)), listOf(Num.Rat.of(1), Num.Rat.of(-1))), listOf(Num.Rat.of(5), Num.Rat.of(1)))!!
        assertEquals(listOf(Num.Rat.of(2), Num.Rat.of(1)), lin)
        assertEquals(3, Solvers.sigFigs("0.00450"))
        assertEquals(2, Solvers.sigFigs("1200"))
        assertEquals(10.0, Solvers.solveFormula("v = u + a*t", "t", mapOf("v" to 20.0, "u" to 0.0, "a" to 2.0)), 1e-9)
        assertEquals(2.0, Solvers.solveFormula("c^2 = a^2 + b^2", "a", mapOf("c" to Math.sqrt(8.0), "b" to 2.0)), 1e-9)
        assertEquals(3.313e-19, Solvers.solveFormula("E = 6.62607015E−34*ν", "E", mapOf("ν" to 5e14)), 1e-21)
        assertEquals(5e14, Solvers.solveFormula("E = 6.62607015E−34*ν", "ν", mapOf("E" to 3.313035e-19)), 1e9)
        assertEquals(15.0, Solvers.solveFormula("1/f = 1/v − 1/u", "v", mapOf("f" to 10.0, "u" to -30.0)), 1e-6)
        for (f in app.quanta.science.Formulas.all) {
            val known = f.vars.drop(1).associate { it.symbol to 2.0 }
            if (f.title != "Pythagoras" && !f.pretty.startsWith("1/") && !f.pretty.contains("₁V₁")) Solvers.solveFormula(f.equation, f.vars[0].symbol, known)
        }
        assertEquals(listOf("1", "2", "3"), Solvers.cubic(1.0, -6.0, 11.0, -6.0))
    }

    @Test fun chemistry() {
        assertEquals(98.07, app.quanta.science.Chemistry.molarMass("H2SO4").mass, 0.01)
        assertEquals(249.68, app.quanta.science.Chemistry.molarMass("CuSO4·5H2O").mass, 0.02)
        assertEquals(74.09, app.quanta.science.Chemistry.molarMass("Ca(OH)2").mass, 0.01)
        assertEquals(118, app.quanta.science.Elements.all.size)
    }
}
