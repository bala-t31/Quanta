package app.quanta.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.font.FontWeight
import app.quanta.science.Chemistry
import app.quanta.science.Constants
import app.quanta.science.Element
import app.quanta.science.ElementKind
import app.quanta.science.Elements
import app.quanta.science.Formula
import app.quanta.science.Formulas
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

// ---------- constants ----------

@Composable
fun ConstantsTool(container: AppContainer, onBack: () -> Unit, onUsed: () -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    SheetPage("Constants", onBack, subtitle = "Tap one to use it in the calculator") {
        items(Constants.all, key = { it.symbol }) { k ->
            Row(
                Modifier.fillMaxWidth().pressable(pressedScale = 0.98f, onPress = { haptics.confirm() }) {
                    container.calculator.insertConstant(k.value, k.symbol); onUsed()
                }.clip(RoundedCornerShape(20.dp)).background(c.card).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(k.symbol, style = QType.title.copy(fontSize = if (k.symbol.length > 3) 13.sp else 20.sp), color = c.accent, modifier = Modifier.width(58.dp))
                Column(Modifier.weight(1f)) {
                    Text(k.name, style = QType.subhead, color = c.textPrimary)
                    Row {
                        Text(sci(k.value, 13.sp), style = QType.caption, color = c.textSecondary)
                        Text("  ${k.unit}", style = QType.caption, color = c.textTertiary)
                    }
                    if (k.school != null) Text("In textbooks: ${k.school}", style = QType.caption, color = c.textTertiary)
                }
            }
        }
        item { Note("The calculator uses the precise value, so answers can differ slightly from ones worked with the rounded textbook value.") }
    }
}

// ---------- molar mass ----------

@Composable
fun MolarTool(s: AppSettings, onBack: () -> Unit) {
    var t by field("molar"); var grams by field("mg")
    val (r, err) = if (t.isBlank()) null to null else attempt { Chemistry.molarMass(t.trim()) }
    val fmt = FormatOptions(indian = s.indianGrouping)
    SheetPage("Molar mass", onBack) {
        item { NumberField("Formula", t, { t = it }, Modifier.fillMaxWidth(), hint = "H2SO4", keyboard = KeyboardType.Password) }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("H2O", "NaCl", "H2SO4", "Ca(OH)2", "C6H12O6", "CuSO4·5H2O", "KMnO4").forEach { ex -> Chip(ex, t == ex) { t = ex } }
            }
        }
        if (r != null) {
            item { HeroResult("Molar mass", "${Format.short(r.mass, 3, fmt)} g/mol") }
            item { Label("MADE OF, BY MASS") }
            results("comp", r.composition.map { (e, p) -> "${e.name} (${e.symbol} × ${Format.short(r.counts[e.symbol] ?: 0.0, 2)})" to "${Format.short(p, 2)}%" })
            item { NumberField("How many moles is this mass?", grams, { grams = it }, Modifier.fillMaxWidth(), suffix = "g") }
            dbl(grams)?.let { g ->
                val n = g / r.mass
                results("mol", listOf("Moles" to "${Format.short(n, 5, fmt)} mol", "Molecules or formula units" to sciText(n * 6.02214076e23)))
            }
        } else if (err != null) item { ErrorText(err) }
        item { Note("Capitals matter: Co is cobalt, CO is carbon monoxide. Use a dot for water of crystallisation: CuSO4.5H2O.") }
    }
}

/** 6.02E23 → "6.02 × 10²³" as plain text. */
internal fun sciText(v: Double): String {
    if (v == 0.0) return "0"
    if (v.isNaN() || v.isInfinite()) return "—"
    val e = kotlin.math.floor(kotlin.math.log10(kotlin.math.abs(v))).toInt()
    if (e in -3..6) return Format.short(v, 6)
    val sup = e.toString().map { if (it == '-') '⁻' else "⁰¹²³⁴⁵⁶⁷⁸⁹"[it - '0'] }.joinToString("")
    return "${Format.short(v / Math.pow(10.0, e.toDouble()), 4)} × 10$sup"
}

// ---------- pH ----------

@Composable
fun PhTool(onBack: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(0) }
    var t by field("ph")
    val v = dbl(t)
    SheetPage("pH", onBack) {
        item { SegmentedControl(listOf("[H⁺]", "[OH⁻]", "pH", "pOH"), mode, { mode = it; t = "" }) }
        item { NumberField(listOf("[H⁺]", "[OH⁻]", "pH", "pOH")[mode], t, { t = it }, Modifier.fillMaxWidth(), suffix = if (mode < 2) "mol/L" else null, hint = if (mode < 2) "1E-3" else "7", keyboard = if (mode < 2) KeyboardType.Text else SignedKeys) }
        if (v != null && (mode >= 2 || v > 0)) {
            val ph = when (mode) { 0 -> -kotlin.math.log10(v); 1 -> 14 + kotlin.math.log10(v); 2 -> v; else -> 14 - v }
            val kind = when { ph < 6.995 -> "Acidic"; ph > 7.005 -> "Basic"; else -> "Neutral" }
            item { HeroResult("pH", Format.short(ph, 2), sub = kind) }
            results("r", listOf("pOH" to Format.short(14 - ph, 2), "[H⁺]" to "${sciText(Math.pow(10.0, -ph))} mol/L", "[OH⁻]" to "${sciText(Math.pow(10.0, ph - 14))} mol/L"))
        } else if (v != null) item { ErrorText("A concentration has to be more than 0.") }
        item { Note("At 25 °C, where pH + pOH = 14. Type 1E-3 for 10⁻³.") }
    }
}

// ---------- significant figures ----------

@Composable
fun SigFigTool(onBack: () -> Unit) {
    var t by field("sf")
    var n by rememberSaveable { mutableStateOf(3) }
    SheetPage("Significant figures", onBack) {
        item { NumberField("Number", t, { t = it }, Modifier.fillMaxWidth(), hint = "0.00450", keyboard = KeyboardType.Text) }
        if (t.isNotBlank()) {
            val (count, err) = attempt { Solvers.sigFigs(t) }
            if (count != null) {
                item { HeroResult("Significant figures", "$count") }
                item { QCard(Modifier.fillMaxWidth(), padding = 4.dp) { SliderRow("Round to", n, 1..10, 1, true, suffix = " s.f.", onChange = { n = it }) } }
                dbl(t)?.let { results("r", listOf("Rounded" to Solvers.roundSig(it, n), "Standard form" to sciText(Solvers.roundSig(it, n).toDouble()))) }
            } else item { ErrorText(err ?: "") }
        }
        item { Note("Leading zeros never count. Trailing zeros count only after a decimal point, so 1200 has 2 but 1200.0 has 5.") }
    }
}

// ---------- log & antilog ----------

@Composable
fun LogTool(onBack: () -> Unit) {
    var anti by rememberSaveable { mutableStateOf(false) }
    var t by field("log")
    val v = dbl(t)
    SheetPage("Log & antilog", onBack) {
        item { SegmentedControl(listOf("Log", "Antilog"), if (anti) 1 else 0, { anti = it == 1; t = "" }) }
        item { NumberField(if (anti) "Antilog of" else "Log of", t, { t = it }, Modifier.fillMaxWidth(), keyboard = SignedKeys) }
        if (v != null) {
            if (!anti && v <= 0) item { ErrorText("Logs only exist for numbers above 0.") }
            else {
                val l = if (anti) v else kotlin.math.log10(v)
                val ch = kotlin.math.floor(l + 1e-12).toInt()
                val man = (l - ch).coerceAtLeast(0.0)
                val bar = if (ch < 0) "${-ch}̅" else "$ch"
                val four = String.format(java.util.Locale.US, "%.4f", man).let { if (it.startsWith("1")) "0.9999" else it }
                if (anti) item { HeroResult("Antilog", sciText(Math.pow(10.0, v))) } else item { HeroResult("log₁₀", Format.short(l, 6), sub = "ln = ${Format.short(kotlin.math.ln(v), 6)}") }
                item { Label("WITH LOG TABLES") }
                results("steps", if (anti) listOf(
                    "1. Mantissa (look this up)" to four, "2. Antilog table gives" to Format.short(Math.pow(10.0, man), 3),
                    "3. Characteristic" to "$ch", "4. Move the point" to "× 10^$ch",
                ) else listOf(
                    "1. Standard form" to "${Format.short(v / Math.pow(10.0, ch.toDouble()), 4)} × 10^$ch", "2. Characteristic" to "$ch",
                    "3. Mantissa from table" to four, "4. Written as" to bar + four.drop(1),
                ))
            }
        }
    }
}

// ---------- formulas ----------

@Composable
fun FormulasTool(onBack: () -> Unit, onOpen: (Formula) -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    var group by rememberSaveable { mutableStateOf(0) }
    val list = Formulas.all.filter { it.group == Formulas.groups[group] }
    SheetPage("Formulas", onBack, subtitle = "Tap one to fill it in and solve") {
        item { SegmentedControl(Formulas.groups, group, { group = it }) }
        items(list, key = { it.title }) { f ->
            Column(
                Modifier.fillMaxWidth().pressable(pressedScale = 0.98f, onPress = { haptics.click() }) { onOpen(f) }
                    .clip(RoundedCornerShape(20.dp)).background(c.card).padding(16.dp),
            ) {
                Text(f.title, style = QType.caption, color = c.textSecondary)
                Text(f.pretty, style = QType.title, color = c.textPrimary)
            }
        }
    }
}

@Composable
fun FormulaSolver(f: Formula, s: AppSettings, onBack: () -> Unit) {
    val c = Q.colors
    var target by rememberSaveable(f.title) { mutableStateOf(0) }
    val values = f.vars.map { field("f-${f.title}-${it.symbol}") }
    SheetPage(f.title, onBack) {
        item { QCard(Modifier.fillMaxWidth()) { Text(f.pretty, style = QType.bigValue.copy(fontSize = 30.sp, lineHeight = 38.sp), color = c.textPrimary) } }
        item { Label("FIND") }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                f.vars.forEachIndexed { i, v -> Chip(v.symbol, i == target) { target = i } }
            }
        }
        f.vars.forEachIndexed { i, v ->
            if (i != target) item(key = v.symbol) {
                NumberField("${v.name} (${v.symbol})", values[i].value, { values[i].value = it }, Modifier.fillMaxWidth(), suffix = v.unit.ifEmpty { null }, keyboard = SignedKeys)
            }
        }
        val known = f.vars.indices.filter { it != target }.associate { f.vars[it].symbol to dbl(values[it].value) }
        if (known.values.all { it != null }) {
            val (r, err) = attempt { Solvers.solveFormula(f.equation, f.vars[target].symbol, known.mapValues { it.value ?: 0.0 }) }
            val v = f.vars[target]
            if (r != null) item(key = "answer") { HeroResult(v.name, "${sciText(r)} ${v.unit}".trim()) } else item(key = "err") { ErrorText(err ?: "") }
        }
        if (f.note != null) item(key = "note") { Note(f.note) }
    }
}

// ---------- periodic table ----------

private fun kindColor(k: ElementKind): Color = when (k) {
    ElementKind.Alkali -> Color(0xFFFF453A); ElementKind.AlkalineEarth -> Color(0xFFFF9F0A)
    ElementKind.Transition -> Color(0xFFE0B400); ElementKind.PostTransition -> Color(0xFF30B0C7)
    ElementKind.Metalloid -> Color(0xFF34C759); ElementKind.Nonmetal -> Color(0xFF0A84FF)
    ElementKind.Halogen -> Color(0xFF5E5CE6); ElementKind.Noble -> Color(0xFFBF5AF2)
    ElementKind.Lanthanide -> Color(0xFFFF6482); ElementKind.Actinide -> Color(0xFFAC8E68)
}

@Composable
fun PeriodicTool(onBack: () -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    var q by field("pt")
    var z by rememberSaveable { mutableStateOf(1) }
    val e = Elements.all[z - 1]
    val grid = remember { Elements.all.associateBy { it.row to it.col } }
    val matches = if (q.isBlank()) emptyList() else Elements.all.filter { it.name.startsWith(q.trim(), true) || it.symbol.equals(q.trim(), true) || it.z.toString() == q.trim() }.take(5)
    SheetPage("Periodic table", onBack) {
        item { ElementCard(e) }
        item { NumberField("Find an element", q, { q = it }, Modifier.fillMaxWidth(), hint = "Name, symbol or number", keyboard = KeyboardType.Text) }
        if (matches.isNotEmpty()) item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                matches.forEach { m -> Chip(m.name, m.z == z) { z = m.z } }
            }
        }
        item {
            Column(Modifier.horizontalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (row in listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)) {
                    if (row == 8) { Spacer(Modifier.height(8.dp)); continue }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (col in 1..18) {
                            val el = grid[row to col]
                            if (el == null) Spacer(Modifier.size(46.dp, 52.dp))
                            else {
                                val k = kindColor(el.kind)
                                Column(
                                    Modifier.size(46.dp, 52.dp).pressable(pressedScale = 0.9f, onPress = { haptics.tick() }) { z = el.z }
                                        .clip(RoundedCornerShape(11.dp)).background(if (el.z == z) k else k.copy(alpha = if (c.isDark) 0.24f else 0.16f)),
                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                                ) {
                                    Text("${el.z}", style = QType.tabLabel.copy(fontSize = 9.sp), color = if (el.z == z) Color.White else c.textSecondary)
                                    Text(el.symbol, style = QType.bodyStrong.copy(fontWeight = FontWeight.Bold), color = if (el.z == z) Color.White else c.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ElementCard(e: Element) {
    val c = Q.colors
    val k = kindColor(e.kind)
    QCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(76.dp).clip(RoundedCornerShape(22.dp)).background(k), contentAlignment = Alignment.Center) {
                Text(e.symbol, style = QType.largeTitle, color = Color.White)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(e.name, style = QType.title, color = c.textPrimary)
                Text("${e.kind.label} · Period ${e.period}" + if (e.group > 0) " · Group ${e.group}" else "", style = QType.caption, color = c.textSecondary)
                Spacer(Modifier.height(4.dp))
                Text("Atomic number ${e.z}", style = QType.subhead, color = c.textPrimary)
                Text(if (e.radioactiveMass) "Mass number [${e.mass.toInt()}], radioactive" else "Atomic mass ${e.mass} u", style = QType.subhead, color = c.textPrimary)
            }
        }
    }
}
