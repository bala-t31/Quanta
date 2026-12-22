package app.quanta.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.quanta.AppContainer
import app.quanta.data.AppSettings
import app.quanta.science.Formula
import app.quanta.ui.components.GlyphTile
import app.quanta.ui.components.Label
import app.quanta.ui.components.TabPage

private class ToolDef(val id: String, val glyph: String, val title: String, val tint: Color)

private val STUDY = listOf(
    ToolDef("equations", "x²", "Equations", Color(0xFF0A84FF)),
    ToolDef("graph", "ƒ(x)", "Graph", Color(0xFFFF375F)),
    ToolDef("formulas", "F=ma", "Formulas", Color(0xFF30D158)),
    ToolDef("periodic", "Fe", "Elements", Color(0xFFBF5AF2)),
    ToolDef("molar", "H₂O", "Molar mass", Color(0xFF32ADE6)),
    ToolDef("constants", "Nₐ", "Constants", Color(0xFFFF9F0A)),
    ToolDef("matrix", "[ ]", "Matrices", Color(0xFF5E5CE6)),
    ToolDef("calculus", "∫", "Calculus", Color(0xFFFF453A)),
    ToolDef("stats", "Σ", "Statistics", Color(0xFF34C759)),
    ToolDef("complex", "a+bi", "Complex", Color(0xFF30B0C7)),
    ToolDef("vectors", "î ĵ", "Vectors", Color(0xFFAC8E68)),
    ToolDef("ph", "pH", "pH", Color(0xFFFF6482)),
    ToolDef("log", "log", "Log tables", Color(0xFF0A84FF)),
    ToolDef("sigfig", "0.0", "Sig. figures", Color(0xFF8E8E93)),
    ToolDef("factors", "2·3", "HCF & LCM", Color(0xFFE0B400)),
)

private val EVERYDAY = listOf(
    ToolDef("gst", "GST", "GST", Color(0xFFFF9F0A)),
    ToolDef("percent", "%", "Percentage", Color(0xFF0A84FF)),
    ToolDef("discount", "−%", "Discount", Color(0xFFFF375F)),
    ToolDef("emi", "EMI", "Loan EMI", Color(0xFF5E5CE6)),
    ToolDef("invest", "SIP", "SIP & FD", Color(0xFF30D158)),
    ToolDef("split", "÷", "Split bill", Color(0xFF30B0C7)),
    ToolDef("age", "🎂", "Age", Color(0xFFBF5AF2)),
    ToolDef("dates", "31", "Dates", Color(0xFFFF453A)),
    ToolDef("bmi", "BMI", "BMI", Color(0xFF34C759)),
    ToolDef("words", "Aa", "In words", Color(0xFF8E8E93)),
)

@Composable
fun ToolsScreen(onOpen: (String) -> Unit) {
    TabPage(title = "Tools") {
        listOf("STUDY" to STUDY, "EVERYDAY" to EVERYDAY).forEach { (label, tools) ->
            item(key = label) { Label(label) }
            tools.chunked(3).forEach { row ->
                item(key = row.first().id) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { t -> GlyphTile(t.glyph, t.title, t.tint, Modifier.weight(1f)) { onOpen(t.id) } }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** Opens a tool by id. [onUsed] jumps to the calculator after a value is inserted. */
@Composable
fun ToolHost(id: String, container: AppContainer, s: AppSettings, onBack: () -> Unit, onUsed: () -> Unit, onFormula: (Formula) -> Unit) {
    when (id) {
        "equations" -> EquationTool(s, onBack)
        "graph" -> GraphTool(s, onBack)
        "formulas" -> FormulasTool(onBack, onFormula)
        "periodic" -> PeriodicTool(onBack)
        "molar" -> MolarTool(s, onBack)
        "constants" -> ConstantsTool(container, onBack, onUsed)
        "matrix" -> MatrixTool(s, onBack)
        "calculus" -> CalculusTool(s, onBack)
        "stats" -> StatsTool(s, onBack)
        "complex" -> ComplexTool(s, onBack)
        "vectors" -> VectorTool(s, onBack)
        "ph" -> PhTool(onBack)
        "log" -> LogTool(onBack)
        "sigfig" -> SigFigTool(onBack)
        "factors" -> FactorsTool(onBack)
        "gst" -> GstTool(s, onBack)
        "percent" -> PercentTool(s, onBack)
        "discount" -> DiscountTool(s, onBack)
        "emi" -> EmiTool(s, onBack)
        "invest" -> InvestTool(s, onBack)
        "split" -> SplitTool(s, onBack)
        "age" -> AgeTool(s, onBack)
        "dates" -> DatesTool(s, onBack)
        "bmi" -> BmiTool(onBack)
        "words" -> WordsTool(s, onBack)
    }
}
