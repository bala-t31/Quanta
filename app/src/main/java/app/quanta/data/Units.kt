package app.quanta.data

import androidx.compose.ui.graphics.Color

/** A unit: converts to and from its category's base unit. */
class UnitDef(
    val id: String,
    val name: String,
    val symbol: String,
    val toBase: (Double) -> Double,
    val fromBase: (Double) -> Double,
    /** Shown under the name, e.g. "West Bengal & Bangladesh". */
    val note: String? = null,
)

private fun lin(id: String, name: String, symbol: String, factor: Double, note: String? = null) =
    UnitDef(id, name, symbol, { it * factor }, { it / factor }, note)

enum class CategoryKind { Units, Currency, NumberBase }

class Category(
    val id: String,
    val name: String,
    /** Short glyph drawn on the tile. */
    val glyph: String,
    val tint: Color,
    val units: List<UnitDef> = emptyList(),
    val defaultFrom: String = "",
    val defaultTo: String = "",
    val kind: CategoryKind = CategoryKind.Units,
) {
    fun unit(id: String): UnitDef = units.firstOrNull { it.id == id } ?: units.first()
}

object Units {
    private const val SQFT = 0.09290304

    val length = Category(
        "length", "Length", "m", Color(0xFF0A84FF), listOf(
            lin("km", "Kilometre", "km", 1000.0),
            lin("m", "Metre", "m", 1.0),
            lin("cm", "Centimetre", "cm", 0.01),
            lin("mm", "Millimetre", "mm", 0.001),
            lin("um", "Micrometre", "µm", 1e-6),
            lin("nm", "Nanometre", "nm", 1e-9),
            lin("ang", "Ångström", "Å", 1e-10),
            lin("fm", "Fermi", "fm", 1e-15),
            lin("mi", "Mile", "mi", 1609.344),
            lin("yd", "Yard (gaj)", "yd", 0.9144),
            lin("ft", "Foot", "ft", 0.3048),
            lin("in", "Inch", "in", 0.0254),
            lin("nmi", "Nautical mile", "nmi", 1852.0),
            lin("au", "Astronomical unit", "AU", 1.495978707e11),
            lin("ly", "Light-year", "ly", 9.4607304725808e15),
            lin("pc", "Parsec", "pc", 3.0856775814913673e16),
        ), "km", "mi",
    )

    val area = Category(
        "area", "Area", "m²", Color(0xFF30D158), listOf(
            lin("sqm", "Square metre", "m²", 1.0),
            lin("sqft", "Square foot", "ft²", SQFT),
            lin("sqyd", "Square yard (gaj)", "yd²", 0.83612736),
            lin("sqin", "Square inch", "in²", 0.00064516),
            lin("sqcm", "Square centimetre", "cm²", 1e-4),
            lin("bigha", "Bigha", "bigha", 14400 * SQFT, "West Bengal & Bangladesh · 20 katha"),
            lin("katha", "Katha", "katha", 720 * SQFT, "West Bengal & Bangladesh · 16 chhatak"),
            lin("chhatak", "Chhatak", "chhatak", 45 * SQFT, "West Bengal & Bangladesh"),
            lin("decimal", "Decimal (shatak, cent)", "dec", 435.6 * SQFT),
            lin("guntha", "Guntha", "guntha", 1089 * SQFT),
            lin("acre", "Acre", "ac", 4046.8564224),
            lin("ha", "Hectare", "ha", 1e4),
            lin("sqkm", "Square kilometre", "km²", 1e6),
            lin("sqmi", "Square mile", "mi²", 2589988.110336),
        ), "sqft", "sqm",
    )

    val volume = Category(
        "volume", "Volume", "L", Color(0xFF64D2FF), listOf(
            lin("l", "Litre", "L", 1.0),
            lin("ml", "Millilitre", "mL", 0.001),
            lin("kl", "Kilolitre", "kL", 1000.0),
            lin("m3", "Cubic metre", "m³", 1000.0),
            lin("cm3", "Cubic centimetre", "cm³", 0.001),
            lin("ft3", "Cubic foot", "ft³", 28.316846592),
            lin("in3", "Cubic inch", "in³", 0.016387064),
            lin("galus", "Gallon (US)", "gal", 3.785411784),
            lin("galuk", "Gallon (UK)", "gal UK", 4.54609),
            lin("qt", "Quart (US)", "qt", 0.946352946),
            lin("pt", "Pint (US)", "pt", 0.473176473),
            lin("cup", "Cup (US)", "cup", 0.2365882365),
            lin("floz", "Fluid ounce (US)", "fl oz", 0.0295735295625),
            lin("tbsp", "Tablespoon", "tbsp", 0.0147867648),
            lin("tsp", "Teaspoon", "tsp", 0.00492892159),
            lin("bbl", "Barrel (oil)", "bbl", 158.987294928),
        ), "l", "galus",
    )

    val mass = Category(
        "mass", "Weight", "kg", Color(0xFFFF9F0A), listOf(
            lin("kg", "Kilogram", "kg", 1.0),
            lin("g", "Gram", "g", 0.001),
            lin("mg", "Milligram", "mg", 1e-6),
            lin("ug", "Microgram", "µg", 1e-9),
            lin("t", "Tonne", "t", 1000.0),
            lin("q", "Quintal", "q", 100.0),
            lin("lb", "Pound", "lb", 0.45359237),
            lin("oz", "Ounce", "oz", 0.028349523125),
            lin("st", "Stone", "st", 6.35029318),
            lin("ct", "Carat", "ct", 0.0002),
            lin("tola", "Tola", "tola", 0.0116638038, "Gold & silver · 11.66 g"),
            lin("ratti", "Ratti", "ratti", 0.0116638038 / 96, "1/96 tola"),
            lin("seer", "Seer", "seer", 0.0116638038 * 80, "80 tola"),
            lin("maund", "Maund", "maund", 0.0116638038 * 80 * 40, "40 seer"),
            lin("gr", "Grain", "gr", 6.479891e-5),
            lin("tshort", "Short ton (US)", "ton", 907.18474),
            lin("tlong", "Long ton (UK)", "ton UK", 1016.0469088),
            lin("u", "Atomic mass unit", "u", 1.66053906660e-27),
        ), "kg", "lb",
    )

    val temperature = Category(
        "temp", "Temperature", "°C", Color(0xFFFF453A), listOf(
            UnitDef("c", "Celsius", "°C", { it }, { it }),
            UnitDef("f", "Fahrenheit", "°F", { (it - 32) * 5 / 9 }, { it * 9 / 5 + 32 }),
            UnitDef("k", "Kelvin", "K", { it - 273.15 }, { it + 273.15 }),
            UnitDef("r", "Rankine", "°R", { (it - 491.67) * 5 / 9 }, { (it + 273.15) * 9 / 5 }),
        ), "c", "f",
    )

    val speed = Category(
        "speed", "Speed", "km/h", Color(0xFFBF5AF2), listOf(
            lin("kmh", "Kilometre per hour", "km/h", 1 / 3.6),
            lin("ms", "Metre per second", "m/s", 1.0),
            lin("mph", "Mile per hour", "mph", 0.44704),
            lin("kn", "Knot", "kn", 1852.0 / 3600),
            lin("fts", "Foot per second", "ft/s", 0.3048),
            lin("mach", "Mach (sea level)", "Ma", 340.3),
            lin("c", "Speed of light", "c", 299792458.0),
        ), "kmh", "mph",
    )

    val time = Category(
        "time", "Time", "h", Color(0xFF5E5CE6), listOf(
            lin("ns", "Nanosecond", "ns", 1e-9),
            lin("us", "Microsecond", "µs", 1e-6),
            lin("ms", "Millisecond", "ms", 1e-3),
            lin("s", "Second", "s", 1.0),
            lin("min", "Minute", "min", 60.0),
            lin("h", "Hour", "h", 3600.0),
            lin("d", "Day", "d", 86400.0),
            lin("wk", "Week", "wk", 604800.0),
            lin("mo", "Month (average)", "mo", 2629800.0),
            lin("yr", "Year (365.25 d)", "yr", 31557600.0),
            lin("dec", "Decade", "dec", 315576000.0),
            lin("cen", "Century", "cen", 3155760000.0),
        ), "h", "min",
    )

    val pressure = Category(
        "pressure", "Pressure", "Pa", Color(0xFF8E8E93), listOf(
            lin("pa", "Pascal", "Pa", 1.0),
            lin("kpa", "Kilopascal", "kPa", 1e3),
            lin("mpa", "Megapascal", "MPa", 1e6),
            lin("bar", "Bar", "bar", 1e5),
            lin("mbar", "Millibar (hPa)", "mbar", 100.0),
            lin("atm", "Atmosphere", "atm", 101325.0),
            lin("mmhg", "Millimetre of mercury", "mmHg", 133.322387415),
            lin("torr", "Torr", "Torr", 101325.0 / 760),
            lin("psi", "Pound per square inch", "psi", 6894.757293168),
            lin("inhg", "Inch of mercury", "inHg", 3386.389),
            lin("kgcm2", "Kilogram-force per cm²", "kgf/cm²", 98066.5),
        ), "atm", "kpa",
    )

    val energy = Category(
        "energy", "Energy", "J", Color(0xFFFFD60A), listOf(
            lin("j", "Joule", "J", 1.0),
            lin("kj", "Kilojoule", "kJ", 1e3),
            lin("cal", "Calorie", "cal", 4.184),
            lin("kcal", "Kilocalorie (food Calorie)", "kcal", 4184.0),
            lin("wh", "Watt-hour", "Wh", 3600.0),
            lin("kwh", "Kilowatt-hour", "kWh", 3.6e6, "1 electricity “unit” on your bill"),
            lin("ev", "Electronvolt", "eV", 1.602176634e-19),
            lin("btu", "British thermal unit", "BTU", 1055.05585262),
            lin("erg", "Erg", "erg", 1e-7),
            lin("ftlb", "Foot-pound", "ft·lb", 1.3558179483),
        ), "kwh", "j",
    )

    val power = Category(
        "power", "Power", "W", Color(0xFFFF9500), listOf(
            lin("w", "Watt", "W", 1.0),
            lin("kw", "Kilowatt", "kW", 1e3),
            lin("mw", "Megawatt", "MW", 1e6),
            lin("hp", "Horsepower (metric, PS)", "PS", 735.49875),
            lin("hpi", "Horsepower (mechanical)", "hp", 745.69987158),
            lin("tr", "Ton of refrigeration", "TR", 3516.8528, "AC capacity · a 1.5 ton AC"),
            lin("btuh", "BTU per hour", "BTU/h", 0.29307107),
            lin("kcalh", "Kilocalorie per hour", "kcal/h", 1.163),
        ), "kw", "hp",
    )

    val data = Category(
        "data", "Data", "GB", Color(0xFF32ADE6), listOf(
            lin("bit", "Bit", "bit", 0.125),
            lin("b", "Byte", "B", 1.0),
            lin("kb", "Kilobyte", "KB", 1e3),
            lin("mb", "Megabyte", "MB", 1e6),
            lin("gb", "Gigabyte", "GB", 1e9),
            lin("tb", "Terabyte", "TB", 1e12),
            lin("pb", "Petabyte", "PB", 1e15),
            lin("kib", "Kibibyte", "KiB", 1024.0),
            lin("mib", "Mebibyte", "MiB", 1048576.0),
            lin("gib", "Gibibyte", "GiB", 1073741824.0),
            lin("tib", "Tebibyte", "TiB", 1099511627776.0),
        ), "gb", "mb",
    )

    val angle = Category(
        "angle", "Angle", "°", Color(0xFFFF375F), listOf(
            lin("deg", "Degree", "°", 1.0),
            lin("rad", "Radian", "rad", 180.0 / Math.PI),
            lin("grad", "Gradian", "grad", 0.9),
            lin("arcmin", "Arcminute", "′", 1.0 / 60),
            lin("arcsec", "Arcsecond", "″", 1.0 / 3600),
            lin("turn", "Turn", "turn", 360.0),
        ), "deg", "rad",
    )

    val fuel = Category(
        "fuel", "Mileage", "km/L", Color(0xFF34C759), listOf(
            lin("kml", "Kilometre per litre", "km/L", 1.0),
            UnitDef("l100", "Litre per 100 km", "L/100 km", { if (it == 0.0) Double.NaN else 100 / it }, { if (it == 0.0) Double.NaN else 100 / it }),
            lin("mpgus", "Mile per gallon (US)", "mpg", 0.425143707),
            lin("mpguk", "Mile per gallon (UK)", "mpg UK", 0.354006189),
            lin("mikwh", "Kilometre per kWh (EV)", "km/kWh", 1.0, "Same scale as km/L"),
        ), "kml", "l100",
    )

    val force = Category(
        "force", "Force", "N", Color(0xFFAC8E68), listOf(
            lin("n", "Newton", "N", 1.0),
            lin("kn", "Kilonewton", "kN", 1e3),
            lin("dyn", "Dyne", "dyn", 1e-5),
            lin("kgf", "Kilogram-force", "kgf", 9.80665),
            lin("lbf", "Pound-force", "lbf", 4.4482216152605),
            lin("pdl", "Poundal", "pdl", 0.138254954376),
        ), "kgf", "n",
    )

    val frequency = Category(
        "freq", "Frequency", "Hz", Color(0xFF66D4CF), listOf(
            lin("hz", "Hertz", "Hz", 1.0),
            lin("khz", "Kilohertz", "kHz", 1e3),
            lin("mhz", "Megahertz", "MHz", 1e6),
            lin("ghz", "Gigahertz", "GHz", 1e9),
            lin("rpm", "Revolutions per minute", "rpm", 1.0 / 60),
        ), "mhz", "hz",
    )

    val density = Category(
        "density", "Density", "ρ", Color(0xFFA2845E), listOf(
            lin("kgm3", "Kilogram per m³", "kg/m³", 1.0),
            lin("gcm3", "Gram per cm³", "g/cm³", 1000.0),
            lin("gl", "Gram per litre", "g/L", 1.0),
            lin("kgl", "Kilogram per litre", "kg/L", 1000.0),
            lin("lbft3", "Pound per cubic foot", "lb/ft³", 16.01846337),
        ), "gcm3", "kgm3",
    )

    val currency = Category("currency", "Currency", "₹", Color(0xFF30D158), kind = CategoryKind.Currency)
    val numberBase = Category("base", "Number base", "0x", Color(0xFF8E8E93), kind = CategoryKind.NumberBase)

    val all: List<Category> = listOf(
        currency, length, area, mass, volume, temperature, speed, time, data,
        energy, power, pressure, angle, fuel, force, frequency, density, numberBase,
    )

    fun byId(id: String): Category? = all.firstOrNull { it.id == id }
}
