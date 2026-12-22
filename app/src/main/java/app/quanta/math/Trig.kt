package app.quanta.math

import kotlin.math.abs

/**
 * Trigonometry that gets the textbook angles exactly right in degrees:
 * sin 30° = 0.5 (not 0.49999999999999994), tan 90° is an error, sin⁻¹ 0.5 = 30°.
 */
internal object Trig {

    private val R360 = Num.Rat.of(360)

    /** Angle reduced to [0, 360) when it's an exact number of degrees, else null. */
    private fun exactDegrees(x: Num): Num.Rat? {
        if (x !is Num.Rat) return null
        val turns = Engine.floorBig(x / R360)
        return (x - R360 * Num.Rat.of(turns)) as? Num.Rat
    }

    private fun intDeg(r: Num.Rat): Int? = if (r.isInteger && r.n.bitLength() < 16) r.n.toInt() else null

    private val HALF = Num.Rat.of(1, 2)

    fun sin(x: Num, deg: Boolean): Num {
        if (x.isZero) return Num.ZERO
        if (deg) {
            val r = exactDegrees(x)
            if (r != null) {
                when (intDeg(r)) {
                    0, 180 -> return Num.ZERO
                    30, 150 -> return HALF
                    90 -> return Num.ONE
                    210, 330 -> return -HALF
                    270 -> return -Num.ONE
                }
                return clean(kotlin.math.sin(Math.toRadians(r.toDouble())))
            }
            return clean(kotlin.math.sin(Math.toRadians(x.toDouble())))
        }
        return clean(kotlin.math.sin(x.toDouble()))
    }

    fun cos(x: Num, deg: Boolean): Num {
        if (x.isZero) return Num.ONE
        if (deg) {
            val r = exactDegrees(x)
            if (r != null) {
                when (intDeg(r)) {
                    0 -> return Num.ONE
                    60, 300 -> return HALF
                    90, 270 -> return Num.ZERO
                    120, 240 -> return -HALF
                    180 -> return -Num.ONE
                }
                return clean(kotlin.math.cos(Math.toRadians(r.toDouble())))
            }
            return clean(kotlin.math.cos(Math.toRadians(x.toDouble())))
        }
        return clean(kotlin.math.cos(x.toDouble()))
    }

    fun tan(x: Num, deg: Boolean): Num {
        if (x.isZero) return Num.ZERO
        if (deg) {
            val r = exactDegrees(x)
            if (r != null) {
                when (intDeg(r)) {
                    0, 180 -> return Num.ZERO
                    45, 225 -> return Num.ONE
                    135, 315 -> return -Num.ONE
                    90, 270 -> throw CalcError("Math error")
                }
                return Num.Real.of(kotlin.math.tan(Math.toRadians(r.toDouble())))
            }
            val rad = Math.toRadians(x.toDouble())
            if (abs(kotlin.math.cos(rad)) < 1e-12) throw CalcError("Math error")
            return Num.Real.of(kotlin.math.tan(rad))
        }
        val v = x.toDouble()
        if (abs(kotlin.math.cos(v)) < 1e-12) throw CalcError("Math error")
        return clean(kotlin.math.tan(v))
    }

    fun asin(x: Num, deg: Boolean): Num {
        val v = x.toDouble()
        if (v < -1 || v > 1) throw CalcError("Math error")
        if (deg && x is Num.Rat) {
            when (x) {
                Num.ZERO -> return Num.ZERO
                HALF -> return Num.Rat.of(30)
                -HALF -> return Num.Rat.of(-30)
                Num.ONE -> return Num.Rat.of(90)
                -Num.ONE -> return Num.Rat.of(-90)
            }
        }
        val r = kotlin.math.asin(v)
        return Num.Real.of(if (deg) Math.toDegrees(r) else r)
    }

    fun acos(x: Num, deg: Boolean): Num {
        val v = x.toDouble()
        if (v < -1 || v > 1) throw CalcError("Math error")
        if (deg && x is Num.Rat) {
            when (x) {
                Num.ONE -> return Num.ZERO
                HALF -> return Num.Rat.of(60)
                Num.ZERO -> return Num.Rat.of(90)
                -HALF -> return Num.Rat.of(120)
                -Num.ONE -> return Num.Rat.of(180)
            }
        }
        val r = kotlin.math.acos(v)
        return Num.Real.of(if (deg) Math.toDegrees(r) else r)
    }

    fun atan(x: Num, deg: Boolean): Num {
        if (deg && x is Num.Rat) {
            when (x) {
                Num.ZERO -> return Num.ZERO
                Num.ONE -> return Num.Rat.of(45)
                -Num.ONE -> return Num.Rat.of(-45)
            }
        }
        val r = kotlin.math.atan(x.toDouble())
        return Num.Real.of(if (deg) Math.toDegrees(r) else r)
    }

    /** sin π comes out as 1.2e−16; that's 0. */
    private fun clean(v: Double): Num = Num.Real.of(if (abs(v) < 1e-14) 0.0 else v)
}
