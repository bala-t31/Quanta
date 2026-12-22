package app.quanta.science

enum class ElementKind(val label: String) {
    Alkali("Alkali metal"), AlkalineEarth("Alkaline earth metal"), Transition("Transition metal"),
    PostTransition("Post-transition metal"), Metalloid("Metalloid"), Nonmetal("Reactive nonmetal"),
    Halogen("Halogen"), Noble("Noble gas"), Lanthanide("Lanthanide"), Actinide("Actinide"),
}

data class Element(
    val z: Int,
    val symbol: String,
    val name: String,
    /** Standard atomic weight (or mass number of the most stable isotope for radioactive ones). */
    val mass: Double,
    val period: Int,
    /** 1–18, or 0 for the f-block rows. */
    val group: Int,
    /** Grid position: row 1–7 main table, 9–10 the f-block rows. */
    val row: Int,
    val col: Int,
    val kind: ElementKind,
    val radioactiveMass: Boolean,
)

object Elements {
    // symbol, name, mass. Bracketed masses (radioactive) are marked with a leading '*'.
    private const val DATA = """
H,Hydrogen,1.008;He,Helium,4.0026;Li,Lithium,6.94;Be,Beryllium,9.0122;B,Boron,10.81;C,Carbon,12.011;N,Nitrogen,14.007;O,Oxygen,15.999;F,Fluorine,18.998;Ne,Neon,20.180;
Na,Sodium,22.990;Mg,Magnesium,24.305;Al,Aluminium,26.982;Si,Silicon,28.085;P,Phosphorus,30.974;S,Sulfur,32.06;Cl,Chlorine,35.45;Ar,Argon,39.948;
K,Potassium,39.098;Ca,Calcium,40.078;Sc,Scandium,44.956;Ti,Titanium,47.867;V,Vanadium,50.942;Cr,Chromium,51.996;Mn,Manganese,54.938;Fe,Iron,55.845;Co,Cobalt,58.933;Ni,Nickel,58.693;Cu,Copper,63.546;Zn,Zinc,65.38;Ga,Gallium,69.723;Ge,Germanium,72.630;As,Arsenic,74.922;Se,Selenium,78.971;Br,Bromine,79.904;Kr,Krypton,83.798;
Rb,Rubidium,85.468;Sr,Strontium,87.62;Y,Yttrium,88.906;Zr,Zirconium,91.224;Nb,Niobium,92.906;Mo,Molybdenum,95.95;Tc,Technetium,*98;Ru,Ruthenium,101.07;Rh,Rhodium,102.91;Pd,Palladium,106.42;Ag,Silver,107.87;Cd,Cadmium,112.41;In,Indium,114.82;Sn,Tin,118.71;Sb,Antimony,121.76;Te,Tellurium,127.60;I,Iodine,126.90;Xe,Xenon,131.29;
Cs,Caesium,132.91;Ba,Barium,137.33;La,Lanthanum,138.91;Ce,Cerium,140.12;Pr,Praseodymium,140.91;Nd,Neodymium,144.24;Pm,Promethium,*145;Sm,Samarium,150.36;Eu,Europium,151.96;Gd,Gadolinium,157.25;Tb,Terbium,158.93;Dy,Dysprosium,162.50;Ho,Holmium,164.93;Er,Erbium,167.26;Tm,Thulium,168.93;Yb,Ytterbium,173.05;Lu,Lutetium,174.97;
Hf,Hafnium,178.49;Ta,Tantalum,180.95;W,Tungsten,183.84;Re,Rhenium,186.21;Os,Osmium,190.23;Ir,Iridium,192.22;Pt,Platinum,195.08;Au,Gold,196.97;Hg,Mercury,200.59;Tl,Thallium,204.38;Pb,Lead,207.2;Bi,Bismuth,208.98;Po,Polonium,*209;At,Astatine,*210;Rn,Radon,*222;
Fr,Francium,*223;Ra,Radium,*226;Ac,Actinium,*227;Th,Thorium,232.04;Pa,Protactinium,231.04;U,Uranium,238.03;Np,Neptunium,*237;Pu,Plutonium,*244;Am,Americium,*243;Cm,Curium,*247;Bk,Berkelium,*247;Cf,Californium,*251;Es,Einsteinium,*252;Fm,Fermium,*257;Md,Mendelevium,*258;No,Nobelium,*259;Lr,Lawrencium,*262;
Rf,Rutherfordium,*267;Db,Dubnium,*268;Sg,Seaborgium,*269;Bh,Bohrium,*270;Hs,Hassium,*269;Mt,Meitnerium,*278;Ds,Darmstadtium,*281;Rg,Roentgenium,*282;Cn,Copernicium,*285;Nh,Nihonium,*286;Fl,Flerovium,*289;Mc,Moscovium,*290;Lv,Livermorium,*293;Ts,Tennessine,*294;Og,Oganesson,*294
"""

    private val periodEnds = intArrayOf(2, 10, 18, 36, 54, 86, 118)
    private val metalloids = setOf("B", "Si", "Ge", "As", "Sb", "Te")
    private val nonmetals = setOf("H", "C", "N", "O", "P", "S", "Se")
    private val halogens = setOf("F", "Cl", "Br", "I", "At", "Ts")

    val all: List<Element> by lazy {
        DATA.replace("\n", "").split(';').filter { it.isNotBlank() }.mapIndexed { i, entry ->
            val p = entry.trim().split(',')
            val z = i + 1
            val radio = p[2].startsWith("*")
            build(z, p[0], p[1], p[2].removePrefix("*").toDouble(), radio)
        }
    }

    private val bySymbol: Map<String, Element> by lazy { all.associateBy { it.symbol } }

    fun bySymbol(s: String): Element? = bySymbol[s]

    private fun build(z: Int, sym: String, name: String, mass: Double, radio: Boolean): Element {
        val period = periodEnds.indexOfFirst { z <= it } + 1
        val start = if (period == 1) 1 else periodEnds[period - 2] + 1
        val i = z - start
        var row = period
        val group: Int
        val col: Int
        when (period) {
            1 -> { group = if (z == 1) 1 else 18; col = group }
            2, 3 -> { group = if (i < 2) i + 1 else i + 11; col = group }
            4, 5 -> { group = i + 1; col = group }
            else -> when {
                i < 2 -> { group = i + 1; col = group }
                i == 2 -> { group = 3; col = 3 }
                i <= 16 -> { group = 0; row = if (period == 6) 9 else 10; col = i }
                else -> { group = i - 13; col = group }
            }
        }
        val kind = when {
            group == 18 -> ElementKind.Noble
            sym in halogens -> ElementKind.Halogen
            sym in nonmetals -> ElementKind.Nonmetal
            sym in metalloids -> ElementKind.Metalloid
            group == 1 -> ElementKind.Alkali
            group == 2 -> ElementKind.AlkalineEarth
            (period == 6 && (i in 2..16)) -> ElementKind.Lanthanide
            (period == 7 && (i in 2..16)) -> ElementKind.Actinide
            group in 3..12 -> ElementKind.Transition
            else -> ElementKind.PostTransition
        }
        return Element(z, sym, name, mass, period, group, row, col, kind, radio)
    }
}

/** Molar mass from a formula: "H2SO4", "Ca(OH)2", "CuSO4·5H2O", "K4[Fe(CN)6]". */
object Chemistry {

    data class MolarResult(val mass: Double, val composition: List<Pair<Element, Double>>, val counts: Map<String, Double>)

    fun molarMass(formula: String): MolarResult {
        val counts = LinkedHashMap<String, Double>()
        // Hydrates and adducts: split on ·, *, or "." between groups.
        val parts = formula.replace(" ", "").split('·', '*', '•').flatMap { splitDot(it) }
        for (part in parts) {
            if (part.isEmpty()) continue
            var lead = 0
            while (lead < part.length && part[lead].isDigit()) lead++
            val mult = if (lead > 0) part.substring(0, lead).toDouble() else 1.0
            val parsed = Parser(part.substring(lead)).parse()
            parsed.forEach { (k, v) -> counts[k] = (counts[k] ?: 0.0) + v * mult }
        }
        if (counts.isEmpty()) throw IllegalArgumentException("Type a formula like H2SO4")
        var total = 0.0
        val pieces = counts.map { (sym, n) ->
            val e = Elements.bySymbol(sym) ?: throw IllegalArgumentException("Unknown element “$sym”")
            total += e.mass * n
            e to e.mass * n
        }
        return MolarResult(total, pieces.map { (e, m) -> e to m / total * 100 }, counts)
    }

    /** "CuSO4.5H2O" → ["CuSO4", "5H2O"]: a dot followed by a digit-led group. */
    private fun splitDot(s: String): List<String> {
        val i = s.indexOf('.')
        return if (i > 0 && i + 1 < s.length && s[i + 1].isDigit()) listOf(s.substring(0, i)) + splitDot(s.substring(i + 1)) else listOf(s)
    }

    private class Parser(val s: String) {
        var i = 0

        fun parse(): Map<String, Double> {
            val r = group()
            if (i < s.length) throw IllegalArgumentException("Check the formula near “${s.substring(i)}”")
            return r
        }

        private fun group(): MutableMap<String, Double> {
            val m = LinkedHashMap<String, Double>()
            while (i < s.length) {
                val c = s[i]
                when {
                    c == '(' || c == '[' || c == '{' -> {
                        i++
                        val inner = group()
                        if (i >= s.length || s[i] !in ")]}") throw IllegalArgumentException("A bracket isn't closed")
                        i++
                        val n = count()
                        inner.forEach { (k, v) -> m[k] = (m[k] ?: 0.0) + v * n }
                    }
                    c == ')' || c == ']' || c == '}' -> return m
                    c.isUpperCase() -> {
                        var j = i + 1
                        while (j < s.length && s[j].isLowerCase()) j++
                        val sym = s.substring(i, j)
                        if (Elements.bySymbol(sym) == null) throw IllegalArgumentException("Unknown element “$sym”")
                        i = j
                        val n = count()
                        m[sym] = (m[sym] ?: 0.0) + n
                    }
                    else -> throw IllegalArgumentException("Elements start with a capital letter (e.g. Na, Cl)")
                }
            }
            return m
        }

        private fun count(): Double {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] in "₀₁₂₃₄₅₆₇₈₉")) i++
            if (i == start) return 1.0
            val digits = s.substring(start, i).map { if (it in '₀'..'₉') '0' + (it - '₀') else it }.joinToString("")
            return digits.toDouble()
        }
    }
}
