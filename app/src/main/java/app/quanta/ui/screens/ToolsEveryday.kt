package app.quanta.ui.screens

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import app.quanta.math.Words
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.quanta.AppContainer
import app.quanta.data.AppSettings
import app.quanta.math.CalcError
import app.quanta.math.Engine
import app.quanta.math.Format
import app.quanta.math.FormatOptions
import app.quanta.math.Num
import app.quanta.math.Solvers
import app.quanta.ui.components.*
import app.quanta.ui.theme.Q
import app.quanta.ui.theme.QType
import app.quanta.util.rememberHaptics

// ---------- shared helpers ----------

/** Text state for a tool's input; survives rotation. */
@Composable
internal fun field(key: String, initial: String = ""): MutableState<String> = rememberSaveable(key) { mutableStateOf(initial) }

/** Reads an input as a number. Accepts expressions such as 2/3 or 1.5E3. */
internal fun num(s: String): Num? =
    if (s.isBlank()) null else Engine.evaluateOrNull(s.replace(",", "").replace(Regex("(\\d)e(?=[-−+]?\\d)"), "$1E"))

internal fun dbl(s: String): Double? = num(s)?.toDouble()

/** Keyboard that offers −, / and brackets as well as digits. */
internal val SignedKeys = KeyboardType.Phone

internal fun rupee(v: Double, o: FormatOptions): String =
    if (v.isNaN() || v.isInfinite()) "—" else "₹" + Format.short(v, 2, FormatOptions(indian = o.indian))

/** Runs a calculation, turning problems into a message for the user. */
internal fun <T> attempt(block: () -> T): Pair<T?, String?> =
    try { block() to null }
    catch (e: CalcError) { null to (e.message ?: "Math error") }
    catch (e: IllegalArgumentException) { null to (e.message ?: "Check the input") }
    catch (e: ArithmeticException) { null to "Math error" }

internal fun LazyListScope.results(key: String, rows: List<Pair<String, String>>) {
    if (rows.isEmpty()) return
    item(key = key) {
        QCard(Modifier.fillMaxWidth(), padding = 0.dp) {
            rows.forEachIndexed { i, (l, v) ->
                if (i > 0) RowDivider()
                ResultRow(l, v)
            }
        }
    }
}

@Composable
internal fun Pair2(a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        a(Modifier.weight(1f)); b(Modifier.weight(1f))
    }
}

// ---------- percentage ----------

@Composable
fun PercentTool(s: AppSettings, onBack: () -> Unit) {
    var a by field("pa"); var b by field("pb")
    val x = dbl(a); val y = dbl(b)
    fun f(v: Double) = Format.short(v, 4, FormatOptions(indian = s.indianGrouping))
    SheetPage("Percentage", onBack) {
        item { Pair2({ NumberField("X", a, { a = it }, it) }, { NumberField("Y", b, { b = it }, it) }) }
        if (x != null && y != null) results("r", listOf(
            "X% of Y" to f(x * y / 100),
            "X is what % of Y" to if (y == 0.0) "—" else f(x / y * 100) + "%",
            "Change from X to Y" to if (x == 0.0) "—" else (if (y >= x) "+" else "") + f((y - x) / x * 100) + "%",
            "Y increased by X%" to f(y * (1 + x / 100)),
            "Y decreased by X%" to f(y * (1 - x / 100)),
        )) else item { Note("Fill in X and Y to see every percentage at once.") }
    }
}

// ---------- GST ----------

private val GST_RATES = listOf("5", "18", "40", "3")

@Composable
fun GstTool(s: AppSettings, onBack: () -> Unit) {
    var amount by field("ga"); var rate by field("gr", "18")
    var remove by rememberSaveable { mutableStateOf(false) }
    val a = dbl(amount); val r = dbl(rate)
    SheetPage("GST", onBack) {
        item { SegmentedControl(listOf("Add GST", "Remove GST"), if (remove) 1 else 0, { remove = it == 1 }) }
        item { NumberField(if (remove) "Price including GST" else "Price before GST", amount, { amount = it }, suffix = "₹") }
        item { ChipRow(GST_RATES.map { "$it%" }, GST_RATES.indexOf(rate)) { rate = GST_RATES[it] } }
        item { NumberField("GST rate", rate, { rate = it }, suffix = "%") }
        if (a != null && r != null && r > -100) {
            val net = if (remove) a / (1 + r / 100) else a
            val tax = net * r / 100
            item { HeroResult(if (remove) "Price before GST" else "Total with GST", rupee(if (remove) net else net + tax, s.format)) }
            results("r", listOf(
                "Before GST" to rupee(net, s.format), "GST ($rate%)" to rupee(tax, s.format),
                "CGST" to rupee(tax / 2, s.format), "SGST" to rupee(tax / 2, s.format), "Total" to rupee(net + tax, s.format),
            ))
        }
        item { Note("Main slabs since 22 Sept 2025 are 5%, 18% and 40%; gold is 3%. CGST + SGST apply within a state; between states the full amount is IGST.") }
    }
}

// ---------- discount ----------

@Composable
fun DiscountTool(s: AppSettings, onBack: () -> Unit) {
    var price by field("dp"); var off by field("do"); var extra by field("dx")
    val p = dbl(price); val d = dbl(off) ?: 0.0; val x = dbl(extra) ?: 0.0
    SheetPage("Discount", onBack) {
        item { NumberField("Price", price, { price = it }, suffix = "₹") }
        item { Pair2({ NumberField("Discount", off, { off = it }, it, "%") }, { NumberField("Extra discount", extra, { extra = it }, it, "%") }) }
        if (p != null) {
            val pay = p * (1 - d / 100) * (1 - x / 100)
            item { HeroResult("You pay", rupee(pay, s.format), sub = "You save ${rupee(p - pay, s.format)} (${Format.short(if (p == 0.0) 0.0 else (p - pay) / p * 100, 2)}%)") }
        }
        item { Note("An extra discount applies to the already reduced price, so 20% + 10% is 28% off, not 30%.") }
    }
}

// ---------- EMI ----------

@Composable
fun EmiTool(s: AppSettings, onBack: () -> Unit) {
    var p by field("ep"); var r by field("er"); var t by field("et")
    var months by rememberSaveable { mutableStateOf(false) }
    val pv = dbl(p); val rv = dbl(r); val tv = dbl(t)
    SheetPage("Loan EMI", onBack) {
        item { NumberField("Loan amount", p, { p = it }, suffix = "₹") }
        item { Pair2({ NumberField("Interest per year", r, { r = it }, it, "%") }, { NumberField("Tenure", t, { t = it }, it, if (months) "months" else "years") }) }
        item { SegmentedControl(listOf("Years", "Months"), if (months) 1 else 0, { months = it == 1 }) }
        val n = tv?.let { Math.round(if (months) it else it * 12).toInt() } ?: 0
        if (pv != null && rv != null && rv >= 0 && n in 1..1200) {
            val i = rv / 1200
            val emi = if (i == 0.0) pv / n else pv * i * Math.pow(1 + i, n.toDouble()) / (Math.pow(1 + i, n.toDouble()) - 1)
            val total = emi * n
            item { HeroResult("Monthly EMI", rupee(emi, s.format), sub = "$n payments") }
            results("r", listOf("Principal" to rupee(pv, s.format), "Total interest" to rupee(total - pv, s.format), "Total payment" to rupee(total, s.format)))
            // Balance left at the end of each year.
            val rows = ArrayList<Pair<String, String>>()
            var bal: Double = pv
            for (m in 1..n) {
                bal -= emi - bal * i
                if (m % 12 == 0 || m == n) rows += "After ${if (m % 12 == 0) "year ${m / 12}" else "month $m"}" to rupee(maxOf(bal, 0.0), s.format)
            }
            item { Label("BALANCE LEFT") }
            results("sched", rows)
        }
    }
}

// ---------- investments ----------

@Composable
fun InvestTool(s: AppSettings, onBack: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(0) }
    var p by field("ip"); var r by field("ir"); var t by field("it")
    val pv = dbl(p); val rv = dbl(r); val y = dbl(t)
    SheetPage("SIP & FD", onBack) {
        item { SegmentedControl(listOf("SIP", "Lump sum", "FD"), mode, { mode = it }) }
        item { NumberField(if (mode == 0) "Monthly investment" else "Amount invested", p, { p = it }, suffix = "₹") }
        item { Pair2({ NumberField(if (mode == 2) "Interest per year" else "Expected return", r, { r = it }, it, "%") }, { NumberField("Time", t, { t = it }, it, "years") }) }
        if (pv != null && rv != null && rv >= 0 && y != null && y > 0 && y <= 100) {
            val invested: Double; val value: Double
            if (mode == 0) {
                val n = Math.round(y * 12).toDouble(); val i = rv / 1200
                invested = pv * n
                value = if (i == 0.0) invested else pv * (Math.pow(1 + i, n) - 1) / i * (1 + i)
            } else {
                invested = pv
                value = if (mode == 1) pv * Math.pow(1 + rv / 100, y) else pv * Math.pow(1 + rv / 400, 4 * y)
            }
            item { HeroResult(if (mode == 2) "Maturity amount" else "Estimated value", rupee(value, s.format)) }
            results("r", listOf("Invested" to rupee(invested, s.format), (if (mode == 2) "Interest earned" else "Estimated gain") to rupee(value - invested, s.format)))
        }
        item { Note(if (mode == 2) "Interest compounds every quarter, as most Indian banks do. Tax isn't included." else "Market returns aren't guaranteed. This assumes the same return every year.") }
    }
}

// ---------- bill split ----------

@Composable
fun SplitTool(s: AppSettings, onBack: () -> Unit) {
    var bill by field("sb"); var tip by field("st", "0")
    var people by rememberSaveable { mutableStateOf(2) }
    val b = dbl(bill); val tp = dbl(tip) ?: 0.0
    SheetPage("Split the bill", onBack) {
        item { NumberField("Bill", bill, { bill = it }, suffix = "₹") }
        item { NumberField("Tip", tip, { tip = it }, suffix = "%") }
        item { QCard(Modifier.fillMaxWidth(), padding = 4.dp) { SliderRow("People", people, 1..20, 1, true, suffix = "", onChange = { people = it }) } }
        if (b != null) {
            val total = b * (1 + tp / 100)
            item { HeroResult("Each person pays", rupee(total / people, s.format), sub = "Total ${rupee(total, s.format)} · tip ${rupee(total - b, s.format)}") }
        }
    }
}

// ---------- BMI ----------

@Composable
fun BmiTool(onBack: () -> Unit) {
    var feet by rememberSaveable { mutableStateOf(false) }
    var h by field("bh"); var inch by field("bi"); var w by field("bw")
    val metres = if (feet) dbl(h)?.let { it * 0.3048 + (dbl(inch) ?: 0.0) * 0.0254 } else dbl(h)?.let { it / 100 }
    val kg = dbl(w)
    SheetPage("BMI", onBack) {
        item { SegmentedControl(listOf("Centimetres", "Feet & inches"), if (feet) 1 else 0, { feet = it == 1; h = "" }) }
        if (feet) item { Pair2({ NumberField("Height", h, { h = it }, it, "ft") }, { NumberField("", inch, { inch = it }, it, "in") }) }
        else item { NumberField("Height", h, { h = it }, suffix = "cm") }
        item { NumberField("Weight", w, { w = it }, suffix = "kg") }
        if (metres != null && metres > 0.3 && kg != null && kg > 0) {
            val bmi = kg / (metres * metres)
            val who = when { bmi < 18.5 -> "Underweight"; bmi < 25 -> "Normal"; bmi < 30 -> "Overweight"; else -> "Obese" }
            val asian = when { bmi < 18.5 -> "Underweight"; bmi < 23 -> "Normal"; bmi < 25 -> "Overweight"; else -> "Obese" }
            item { HeroResult("Body mass index", Format.short(bmi, 1)) }
            results("r", listOf("Indian / Asian range" to asian, "WHO international range" to who))
        }
        item { Note("For adults only. BMI can't tell muscle from fat, so treat it as a rough guide, not a diagnosis.") }
    }
}

// ---------- dates ----------

private val DATE = DateTimeFormatter.ofPattern("d MMM yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(label: String, epochDay: Long, modifier: Modifier = Modifier, onPick: (Long) -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    var open by remember { mutableStateOf(false) }
    Column(
        modifier.pressable(pressedScale = 0.97f, onPress = { haptics.click() }) { open = true }
            .clip(RoundedCornerShape(18.dp)).background(c.card).padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(label, style = QType.caption, color = c.textSecondary)
        Text(LocalDate.ofEpochDay(epochDay).format(DATE), style = QType.title, color = c.textPrimary)
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = epochDay * 86_400_000L, yearRange = 1900..2150)
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()) }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}

private fun span(a: LocalDate, b: LocalDate): String {
    val p = Period.between(a, b)
    return listOf(p.years to "year", p.months to "month", p.days to "day").filter { it.first != 0 }
        .joinToString(" ") { (n, u) -> "$n $u${if (n == 1) "" else "s"}" }.ifEmpty { "0 days" }
}

@Composable
fun AgeTool(s: AppSettings, onBack: () -> Unit) {
    var dob by rememberSaveable { mutableStateOf(LocalDate.of(2005, 1, 1).toEpochDay()) }
    var on by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    val a = LocalDate.ofEpochDay(dob); val b = LocalDate.ofEpochDay(on)
    fun f(n: Long) = Format.short(n.toDouble(), 0, FormatOptions(indian = s.indianGrouping))
    SheetPage("Age", onBack) {
        item { DateField("Date of birth", dob, Modifier.fillMaxWidth()) { dob = it } }
        item { DateField("Age on", on, Modifier.fillMaxWidth()) { on = it } }
        if (!b.isBefore(a)) {
            var next = a.plusYears(ChronoUnit.YEARS.between(a, b))
            if (next.isBefore(b)) next = a.plusYears(ChronoUnit.YEARS.between(a, b) + 1)
            val left = ChronoUnit.DAYS.between(b, next)
            item { HeroResult("Age", "${Period.between(a, b).years} years", sub = span(a, b)) }
            results("r", listOf(
                "Next birthday" to if (left == 0L) "Today 🎉" else "in $left day${if (left == 1L) "" else "s"}",
                "Total months" to f(ChronoUnit.MONTHS.between(a, b)), "Total weeks" to f(ChronoUnit.WEEKS.between(a, b)), "Total days" to f(ChronoUnit.DAYS.between(a, b)),
            ))
        } else item { ErrorText("The date of birth is after the other date.") }
    }
}

@Composable
fun DatesTool(s: AppSettings, onBack: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(0) }
    var from by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var to by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(30).toEpochDay()) }
    var days by field("dd", "30")
    val a = LocalDate.ofEpochDay(from)
    SheetPage("Dates", onBack) {
        item { SegmentedControl(listOf("Difference", "Add or subtract"), mode, { mode = it }) }
        item { DateField("From", from, Modifier.fillMaxWidth()) { from = it } }
        if (mode == 0) {
            val b = LocalDate.ofEpochDay(to)
            val lo = minOf(a, b); val hi = maxOf(a, b)
            val n = ChronoUnit.DAYS.between(lo, hi)
            val work = (0 until minOf(n, 80_000L)).count { lo.plusDays(it).dayOfWeek.value <= 5 }
            item { DateField("To", to, Modifier.fillMaxWidth()) { to = it } }
            item { HeroResult("Difference", "${Format.short(n.toDouble(), 0, FormatOptions(indian = s.indianGrouping))} days", sub = span(lo, hi)) }
            results("r", listOf("Weeks" to "${n / 7} weeks ${n % 7} days", "Weekdays (Mon–Fri)" to "$work"))
        } else {
            item { NumberField("Days (use − to go back)", days, { days = it }, keyboard = SignedKeys) }
            val n = dbl(days)?.toLong()
            if (n != null && n in -400_000L..400_000L) {
                val r = a.plusDays(n)
                item { HeroResult("Date", r.format(DATE), sub = r.format(DateTimeFormatter.ofPattern("EEEE"))) }
            }
        }
    }
}

// ---------- number to words ----------

@Composable
fun WordsTool(s: AppSettings, onBack: () -> Unit) {
    var n by field("wn")
    var indian by rememberSaveable { mutableStateOf(true) }
    val bd = n.replace(",", "").toBigDecimalOrNull()?.takeIf { it.precision() - it.scale() <= 18 && it.scale() <= 12 }
    SheetPage("Number to words", onBack) {
        item { NumberField("Number", n, { n = it }) }
        item { SegmentedControl(listOf("Lakh, crore", "Million, billion"), if (indian) 0 else 1, { indian = it == 0 }) }
        if (bd != null) {
            item { WordsCard("In rupees (for cheques)", Words.rupees(bd, indian)) }
            item { WordsCard("As a number", Words.number(bd, indian)) }
            results("r", listOf("Written" to Format.group(bd.toPlainString(), FormatOptions(indian = indian))))
        } else if (n.isNotBlank()) item { ErrorText("Type a plain number of up to 18 digits.") }
    }
}

@Composable
private fun WordsCard(label: String, text: String) {
    val c = Q.colors
    val context = LocalContext.current
    val haptics = rememberHaptics()
    QCard(Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, indication = null) { haptics.click(); copyText(context, text) }) {
        Text(label.uppercase(), style = QType.label, color = c.textSecondary)
        Spacer(Modifier.height(6.dp))
        Text(text, style = QType.title, color = c.textPrimary)
    }
}
