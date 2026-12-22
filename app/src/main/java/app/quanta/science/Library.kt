package app.quanta.science

data class Constant(
    val symbol: String,
    val name: String,
    /** Value in engine syntax. */
    val value: String,
    val unit: String,
    /** The rounded value used in NCERT books, when it differs. */
    val school: String? = null,
)

object Constants {
    val all = listOf(
        Constant("c", "Speed of light", "299792458", "m/s", "3 × 10⁸"),
        Constant("g", "Acceleration due to gravity", "9.80665", "m/s²", "9.8"),
        Constant("G", "Gravitational constant", "6.6743E−11", "N·m²/kg²", "6.67 × 10⁻¹¹"),
        Constant("h", "Planck constant", "6.62607015E−34", "J·s", "6.626 × 10⁻³⁴"),
        Constant("ħ", "Reduced Planck constant", "1.054571817E−34", "J·s"),
        Constant("e", "Elementary charge", "1.602176634E−19", "C", "1.6 × 10⁻¹⁹"),
        Constant("mₑ", "Electron mass", "9.1093837015E−31", "kg", "9.1 × 10⁻³¹"),
        Constant("mₚ", "Proton mass", "1.67262192369E−27", "kg", "1.67 × 10⁻²⁷"),
        Constant("mₙ", "Neutron mass", "1.67492749804E−27", "kg", "1.675 × 10⁻²⁷"),
        Constant("u", "Atomic mass unit", "1.66053906660E−27", "kg", "1.66 × 10⁻²⁷"),
        Constant("Nₐ", "Avogadro constant", "6.02214076E23", "mol⁻¹", "6.022 × 10²³"),
        Constant("R", "Gas constant", "8.314462618", "J/(mol·K)", "8.314"),
        Constant("k", "Boltzmann constant", "1.380649E−23", "J/K", "1.38 × 10⁻²³"),
        Constant("F", "Faraday constant", "96485.33212", "C/mol", "96500"),
        Constant("ε₀", "Permittivity of free space", "8.8541878128E−12", "F/m", "8.854 × 10⁻¹²"),
        Constant("μ₀", "Permeability of free space", "1.25663706212E−6", "N/A²", "4π × 10⁻⁷"),
        Constant("1/4πε₀", "Coulomb constant", "8.9875517923E9", "N·m²/C²", "9 × 10⁹"),
        Constant("σ", "Stefan–Boltzmann constant", "5.670374419E−8", "W/(m²·K⁴)", "5.67 × 10⁻⁸"),
        Constant("b", "Wien's constant", "2.897771955E−3", "m·K", "2.9 × 10⁻³"),
        Constant("R∞", "Rydberg constant", "10973731.568160", "m⁻¹", "1.097 × 10⁷"),
        Constant("a₀", "Bohr radius", "5.29177210903E−11", "m", "0.529 Å"),
        Constant("Vₘ", "Molar volume at STP (273 K, 1 atm)", "22.414", "L/mol", "22.4"),
        Constant("atm", "Standard atmosphere", "101325", "Pa", "1.013 × 10⁵"),
        Constant("v", "Speed of sound in air (20 °C)", "343", "m/s"),
        Constant("Mₑ", "Mass of Earth", "5.972E24", "kg", "6 × 10²⁴"),
        Constant("Rₑ", "Radius of Earth", "6.371E6", "m", "6.4 × 10⁶"),
        Constant("M☉", "Mass of the Sun", "1.989E30", "kg", "2 × 10³⁰"),
    )
}

data class FormulaVar(val symbol: String, val name: String, val unit: String = "")

data class Formula(
    val title: String,
    val group: String,
    /** "lhs = rhs" in engine syntax over the variables' symbols. */
    val equation: String,
    /** How it's shown. */
    val pretty: String,
    val vars: List<FormulaVar>,
    val note: String? = null,
)

object Formulas {
    private fun v(s: String, n: String, u: String = "") = FormulaVar(s, n, u)

    val all = listOf(
        // ---- Physics ----
        Formula("First equation of motion", "Physics", "v = u + a*t", "v = u + at",
            listOf(v("v", "Final velocity", "m/s"), v("u", "Initial velocity", "m/s"), v("a", "Acceleration", "m/s²"), v("t", "Time", "s"))),
        Formula("Second equation of motion", "Physics", "s = u*t + a*t^2/2", "s = ut + ½at²",
            listOf(v("s", "Displacement", "m"), v("u", "Initial velocity", "m/s"), v("t", "Time", "s"), v("a", "Acceleration", "m/s²"))),
        Formula("Third equation of motion", "Physics", "v^2 = u^2 + 2*a*s", "v² = u² + 2as",
            listOf(v("v", "Final velocity", "m/s"), v("u", "Initial velocity", "m/s"), v("a", "Acceleration", "m/s²"), v("s", "Displacement", "m"))),
        Formula("Newton's second law", "Physics", "F = m*a", "F = ma",
            listOf(v("F", "Force", "N"), v("m", "Mass", "kg"), v("a", "Acceleration", "m/s²"))),
        Formula("Momentum", "Physics", "p = m*v", "p = mv",
            listOf(v("p", "Momentum", "kg·m/s"), v("m", "Mass", "kg"), v("v", "Velocity", "m/s"))),
        Formula("Work done", "Physics", "W = F*s*cos(θ)", "W = Fs cos θ",
            listOf(v("W", "Work", "J"), v("F", "Force", "N"), v("s", "Displacement", "m"), v("θ", "Angle", "°")), "θ is in degrees."),
        Formula("Kinetic energy", "Physics", "K = m*v^2/2", "K = ½mv²",
            listOf(v("K", "Kinetic energy", "J"), v("m", "Mass", "kg"), v("v", "Velocity", "m/s"))),
        Formula("Potential energy", "Physics", "U = m*g*h", "U = mgh",
            listOf(v("U", "Potential energy", "J"), v("m", "Mass", "kg"), v("g", "Gravity", "m/s²"), v("h", "Height", "m"))),
        Formula("Power", "Physics", "P = W/t", "P = W / t",
            listOf(v("P", "Power", "W"), v("W", "Work", "J"), v("t", "Time", "s"))),
        Formula("Universal gravitation", "Physics", "F = 6.6743E−11*M*m/r^2", "F = GMm / r²",
            listOf(v("F", "Force", "N"), v("M", "Mass 1", "kg"), v("m", "Mass 2", "kg"), v("r", "Distance", "m"))),
        Formula("Pressure", "Physics", "P = F/A", "P = F / A",
            listOf(v("P", "Pressure", "Pa"), v("F", "Force", "N"), v("A", "Area", "m²"))),
        Formula("Density", "Physics", "ρ = m/V", "ρ = m / V",
            listOf(v("ρ", "Density", "kg/m³"), v("m", "Mass", "kg"), v("V", "Volume", "m³"))),
        Formula("Simple pendulum", "Physics", "T = 2*π*√(L/g)", "T = 2π√(L/g)",
            listOf(v("T", "Time period", "s"), v("L", "Length", "m"), v("g", "Gravity", "m/s²"))),
        Formula("Heat absorbed", "Physics", "Q = m*c*ΔT", "Q = mcΔT",
            listOf(v("Q", "Heat", "J"), v("m", "Mass", "kg"), v("c", "Specific heat", "J/(kg·K)"), v("ΔT", "Temperature change", "K"))),
        Formula("Ohm's law", "Physics", "V = I*R", "V = IR",
            listOf(v("V", "Voltage", "V"), v("I", "Current", "A"), v("R", "Resistance", "Ω"))),
        Formula("Electric power", "Physics", "P = V*I", "P = VI",
            listOf(v("P", "Power", "W"), v("V", "Voltage", "V"), v("I", "Current", "A"))),
        Formula("Joule heating", "Physics", "H = I^2*R*t", "H = I²Rt",
            listOf(v("H", "Heat", "J"), v("I", "Current", "A"), v("R", "Resistance", "Ω"), v("t", "Time", "s"))),
        Formula("Coulomb's law", "Physics", "F = 8.9875517923E9*q*Q/r^2", "F = kqQ / r²",
            listOf(v("F", "Force", "N"), v("q", "Charge 1", "C"), v("Q", "Charge 2", "C"), v("r", "Distance", "m"))),
        Formula("Wave speed", "Physics", "v = f*λ", "v = fλ",
            listOf(v("v", "Speed", "m/s"), v("f", "Frequency", "Hz"), v("λ", "Wavelength", "m"))),
        Formula("Lens formula", "Physics", "1/f = 1/v − 1/u", "1/f = 1/v − 1/u",
            listOf(v("f", "Focal length", "cm"), v("v", "Image distance", "cm"), v("u", "Object distance", "cm")), "NCERT sign convention: u is negative for real objects."),
        Formula("Mirror formula", "Physics", "1/f = 1/v + 1/u", "1/f = 1/v + 1/u",
            listOf(v("f", "Focal length", "cm"), v("v", "Image distance", "cm"), v("u", "Object distance", "cm")), "NCERT sign convention: u is negative for real objects."),
        Formula("Snell's law", "Physics", "n = sin(i)/sin(r)", "n = sin i / sin r",
            listOf(v("n", "Refractive index"), v("i", "Angle of incidence", "°"), v("r", "Angle of refraction", "°"))),
        Formula("Mass–energy", "Physics", "E = m*299792458^2", "E = mc²",
            listOf(v("E", "Energy", "J"), v("m", "Mass", "kg"))),
        Formula("Photon energy", "Physics", "E = 6.62607015E−34*ν", "E = hν",
            listOf(v("E", "Energy", "J"), v("ν", "Frequency", "Hz"))),
        Formula("de Broglie wavelength", "Physics", "λ = 6.62607015E−34/(m*v)", "λ = h / mv",
            listOf(v("λ", "Wavelength", "m"), v("m", "Mass", "kg"), v("v", "Velocity", "m/s"))),

        // ---- Chemistry ----
        Formula("Number of moles", "Chemistry", "n = m/M", "n = m / M",
            listOf(v("n", "Moles", "mol"), v("m", "Mass", "g"), v("M", "Molar mass", "g/mol")), "Find M with the Molar mass tool."),
        Formula("Number of particles", "Chemistry", "N = n*6.02214076E23", "N = n·Nₐ",
            listOf(v("N", "Particles"), v("n", "Moles", "mol"))),
        Formula("Molarity", "Chemistry", "C = n/V", "M = n / V",
            listOf(v("C", "Molarity", "mol/L"), v("n", "Moles of solute", "mol"), v("V", "Volume of solution", "L"))),
        Formula("Dilution", "Chemistry", "M₁*V₁ = M₂*V₂", "M₁V₁ = M₂V₂",
            listOf(v("M₁", "Initial molarity", "M"), v("V₁", "Initial volume", "mL"), v("M₂", "Final molarity", "M"), v("V₂", "Final volume", "mL"))),
        Formula("Ideal gas equation", "Chemistry", "P*V = n*0.082057*T", "PV = nRT",
            listOf(v("P", "Pressure", "atm"), v("V", "Volume", "L"), v("n", "Moles", "mol"), v("T", "Temperature", "K")), "R = 0.0821 L·atm/(mol·K)."),
        Formula("pH", "Chemistry", "pH = −log(H)", "pH = −log[H⁺]",
            listOf(v("pH", "pH"), v("H", "[H⁺]", "mol/L"))),
        Formula("Half-life (first order)", "Chemistry", "t = 0.693147/k", "t½ = 0.693 / k",
            listOf(v("t", "Half-life", "s"), v("k", "Rate constant", "s⁻¹"))),

        // ---- Maths ----
        Formula("Area of a circle", "Maths", "A = π*r^2", "A = πr²", listOf(v("A", "Area"), v("r", "Radius"))),
        Formula("Circumference", "Maths", "C = 2*π*r", "C = 2πr", listOf(v("C", "Circumference"), v("r", "Radius"))),
        Formula("Pythagoras", "Maths", "c^2 = a^2 + b^2", "c² = a² + b²", listOf(v("c", "Hypotenuse"), v("a", "Side a"), v("b", "Side b"))),
        Formula("Area of a triangle", "Maths", "A = b*h/2", "A = ½bh", listOf(v("A", "Area"), v("b", "Base"), v("h", "Height"))),
        Formula("Volume of a sphere", "Maths", "V = 4/3*π*r^3", "V = ⁴⁄₃πr³", listOf(v("V", "Volume"), v("r", "Radius"))),
        Formula("Surface of a sphere", "Maths", "A = 4*π*r^2", "A = 4πr²", listOf(v("A", "Surface area"), v("r", "Radius"))),
        Formula("Volume of a cylinder", "Maths", "V = π*r^2*h", "V = πr²h", listOf(v("V", "Volume"), v("r", "Radius"), v("h", "Height"))),
        Formula("Volume of a cone", "Maths", "V = π*r^2*h/3", "V = ⅓πr²h", listOf(v("V", "Volume"), v("r", "Radius"), v("h", "Height"))),
        Formula("AP: nth term", "Maths", "aₙ = a + (n − 1)*d", "aₙ = a + (n − 1)d",
            listOf(v("aₙ", "nth term"), v("a", "First term"), v("n", "Term number"), v("d", "Common difference"))),
        Formula("AP: sum of n terms", "Maths", "S = n/2*(2*a + (n − 1)*d)", "Sₙ = n/2 [2a + (n − 1)d]",
            listOf(v("S", "Sum"), v("n", "Number of terms"), v("a", "First term"), v("d", "Common difference"))),
        Formula("Simple interest", "Maths", "I = P*R*T/100", "SI = PRT / 100",
            listOf(v("I", "Interest", "₹"), v("P", "Principal", "₹"), v("R", "Rate", "% per year"), v("T", "Time", "years"))),
        Formula("Compound interest", "Maths", "A = P*(1 + R/100)^n", "A = P(1 + R/100)ⁿ",
            listOf(v("A", "Amount", "₹"), v("P", "Principal", "₹"), v("R", "Rate", "% per year"), v("n", "Years"))),
    )

    val groups = listOf("Physics", "Chemistry", "Maths")
}
