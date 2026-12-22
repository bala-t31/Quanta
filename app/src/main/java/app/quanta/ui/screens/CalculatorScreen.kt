package app.quanta.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.quanta.AppContainer
import app.quanta.R
import app.quanta.calc.CalcState
import app.quanta.calc.Render
import app.quanta.calc.Tok
import app.quanta.data.AppSettings
import app.quanta.math.Format
import app.quanta.math.Num
import app.quanta.ui.components.CalcKey
import app.quanta.ui.components.KeyStyle
import app.quanta.ui.components.SegmentedControl
import app.quanta.ui.components.copy
import app.quanta.ui.components.pressable
import app.quanta.ui.theme.Q
import app.quanta.ui.theme.QType
import app.quanta.util.rememberHaptics
import kotlinx.coroutines.launch

/** What a key does. */
private sealed interface Act {
    data class Insert(val tok: Tok) : Act
    data class InsertMany(val toks: List<Tok>) : Act
    data object Clear : Act
    data object Back : Act
    data object Equals : Act
    data object Second : Act
    data object Angle : Act
    data object Fraction : Act
    data object MemPlus : Act
    data object MemMinus : Act
    data object MemRecall : Act
    data object MemClear : Act
    data object Left : Act
    data object Right : Act
    data object Constants : Act
}

private data class KeyDef(
    val label: String,
    val style: KeyStyle,
    val act: Act,
    val second: Pair<String, Act>? = null,
    val icon: Int? = null,
)

private fun ins(t: Tok) = Act.Insert(t)
private fun d(n: String) = KeyDef(n, KeyStyle.Digit, ins(Tok.digit(n)))
private fun op(label: String, t: Tok) = KeyDef(label, KeyStyle.Operator, ins(t))
private fun fn(label: String, t: Tok, second: Pair<String, Tok>? = null) =
    KeyDef(label, KeyStyle.Function, ins(t), second?.let { it.first to ins(it.second) })

private val AC = KeyDef("AC", KeyStyle.Clear, Act.Clear)
private val BACK = KeyDef("⌫", KeyStyle.Clear, Act.Back, icon = R.drawable.ic_backspace)
private val EQ = KeyDef("=", KeyStyle.Equals, Act.Equals)
private val PCT = op("%", Tok.PERCENT)
private val DIV = op("÷", Tok.DIVIDE)
private val MUL = op("×", Tok.TIMES)
private val SUB = op("−", Tok.MINUS)
private val ADD = op("+", Tok.PLUS)
private val DOT = d(".")
private val DOUBLE_ZERO = KeyDef("00", KeyStyle.Digit, Act.InsertMany(listOf(Tok.digit("0"), Tok.digit("0"))))

private val SECOND = KeyDef("2nd", KeyStyle.Function, Act.Second)
private val SIN = fn("sin", Tok.SIN, "sin⁻¹" to Tok.ASIN)
private val COS = fn("cos", Tok.COS, "cos⁻¹" to Tok.ACOS)
private val TAN = fn("tan", Tok.TAN, "tan⁻¹" to Tok.ATAN)
private val POW = fn("xʸ", Tok.POW, "x²" to Tok.SQUARE)
private val LOG = fn("lg", Tok.LOG, "10ˣ" to Tok.TEN_POW)
private val LN = fn("ln", Tok.LN, "eˣ" to Tok.E_POW)
private val LP = fn("(", Tok.LPAREN)
private val RP = fn(")", Tok.RPAREN)
private val SQRT = fn("√x", Tok.SQRT, "∛x" to Tok.CBRT)
private val FACT = fn("x!", Tok.FACT, "nCr" to Tok.NCR)
private val INV = fn("1/x", Tok.INV, "nPr" to Tok.NPR)
private val PI = fn("π", Tok.PI, "Ans" to Tok.ANS)
private val E = fn("e", Tok.E, "x³" to Tok.CUBE)
private val EXP = fn("ᴇ", Tok.EXP, "Ran#" to Tok.RAN)

private val BASIC = listOf(
    listOf(AC, BACK, PCT, DIV),
    listOf(d("7"), d("8"), d("9"), MUL),
    listOf(d("4"), d("5"), d("6"), SUB),
    listOf(d("1"), d("2"), d("3"), ADD),
    listOf(DOUBLE_ZERO, d("0"), DOT, EQ),
)

private fun angleKey(degrees: Boolean) = KeyDef(if (degrees) "DEG" else "RAD", KeyStyle.Function, Act.Angle)

private fun scientific(angle: KeyDef) = listOf(
    listOf(SECOND, angle, SIN, COS, TAN),
    listOf(POW, LOG, LN, LP, RP),
    listOf(SQRT, AC, BACK, PCT, DIV),
    listOf(FACT, d("7"), d("8"), d("9"), MUL),
    listOf(INV, d("4"), d("5"), d("6"), SUB),
    listOf(PI, d("1"), d("2"), d("3"), ADD),
    listOf(EXP, E, d("0"), DOT, EQ),
)

private fun landscape(angle: KeyDef) = listOf(
    listOf(SECOND, angle, SIN, COS, TAN, d("7"), d("8"), d("9"), BACK, AC),
    listOf(POW, LOG, LN, LP, RP, d("4"), d("5"), d("6"), MUL, DIV),
    listOf(SQRT, FACT, INV, PI, E, d("1"), d("2"), d("3"), ADD, SUB),
    listOf(
        KeyDef("S⇔D", KeyStyle.Function, Act.Fraction), KeyDef("M+", KeyStyle.Function, Act.MemPlus),
        KeyDef("M−", KeyStyle.Function, Act.MemMinus), KeyDef("MR", KeyStyle.Function, Act.MemRecall),
        EXP, d("0"), DOT, PCT, fn("Ans", Tok.ANS), EQ,
    ),
)

private data class StripChip(val label: String, val act: Act)

private val STRIP = listOf(
    StripChip("S⇔D", Act.Fraction),
    StripChip("◀", Act.Left), StripChip("▶", Act.Right),
    StripChip("M+", Act.MemPlus), StripChip("M−", Act.MemMinus), StripChip("MR", Act.MemRecall), StripChip("MC", Act.MemClear),
    StripChip("Constants", Act.Constants),
    StripChip("ˣ√y", ins(Tok.XROOT)), StripChip("x²", ins(Tok.SQUARE)), StripChip("x³", ins(Tok.CUBE)), StripChip("∛", ins(Tok.CBRT)),
    StripChip("nCr", ins(Tok.NCR)), StripChip("nPr", ins(Tok.NPR)), StripChip("abs", ins(Tok.ABS)), StripChip("mod", ins(Tok.MOD)),
    StripChip("log₂", ins(Tok.LOG2)), StripChip("sinh", ins(Tok.SINH)), StripChip("cosh", ins(Tok.COSH)), StripChip("tanh", ins(Tok.TANH)),
    StripChip("Ans", ins(Tok.ANS)), StripChip("Ran#", ins(Tok.RAN)),
)

@Composable
fun CalculatorScreen(container: AppContainer, settings: AppSettings, onConstants: () -> Unit) {
    val state by container.calculator.state.collectAsStateWithLifecycle()
    val calc = container.calculator
    val haptics = rememberHaptics()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val shake = remember { Animatable(0f) }

    LaunchedEffect(state.error) {
        if (state.error != null) {
            haptics.reject()
            for (x in listOf(14f, -12f, 9f, -6f, 3f, 0f)) shake.animateTo(x, tween(45))
        }
    }

    fun run(act: Act) {
        when (act) {
            is Act.Insert -> calc.insert(act.tok)
            is Act.InsertMany -> act.toks.forEach { calc.insert(it) }
            Act.Clear -> calc.clear()
            Act.Back -> calc.backspace()
            Act.Equals -> if (calc.equals()) haptics.result()
            Act.Second -> calc.toggleSecond()
            Act.Angle -> { container.settings.update { it.copy(degrees = !it.degrees) }; calc.refresh() }
            Act.Fraction -> calc.toggleFraction()
            Act.MemPlus -> calc.memoryAdd(1)
            Act.MemMinus -> calc.memoryAdd(-1)
            Act.MemRecall -> calc.memoryRecall()
            Act.MemClear -> calc.memoryClear()
            Act.Left -> calc.moveCursor(-1)
            Act.Right -> calc.moveCursor(1)
            Act.Constants -> onConstants()
        }
    }

    val insets = WindowInsets.systemBars.asPaddingValues()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val screenHeight = maxHeight
        val angle = angleKey(settings.degrees)
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = insets.calculateTopPadding() + 6.dp, bottom = insets.calculateBottomPadding() + 88.dp)
                .padding(horizontal = 14.dp),
        ) {
            if (!isLandscape) {
                TopBar(settings, state) { sci -> container.settings.update { it.copy(scientific = sci) } }
            }
            Display(
                state = state,
                settings = settings,
                shake = shake.value,
                compact = isLandscape,
                onCursor = { calc.setCursor(it) },
                onFraction = { calc.toggleFraction() },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            val sci = settings.scientific || isLandscape
            AnimatedVisibility(sci && !isLandscape, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Strip(state) { run(it) }
            }
            val rows = when {
                isLandscape -> landscape(angle)
                settings.scientific -> scientific(angle)
                else -> BASIC
            }
            val keyHeight = when {
                isLandscape -> ((screenHeight - insets.calculateTopPadding() - 88.dp - 90.dp) / 4).coerceIn(36.dp, 56.dp)
                settings.scientific -> ((screenHeight * 0.5f) / 7).coerceIn(42.dp, 60.dp)
                else -> ((screenHeight * 0.48f) / 5).coerceIn(54.dp, 82.dp)
            }
            Keypad(rows, state.second, keyHeight, small = sci) { run(it) }
        }
    }
}

@Composable
private fun TopBar(settings: AppSettings, state: CalcState, onMode: (Boolean) -> Unit) {
    val c = Q.colors
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (settings.scientific) Badge(if (settings.degrees) "DEG" else "RAD")
            if (state.memory != null) Badge("M")
            if (state.second) Badge("2nd", accent = true)
        }
        SegmentedControl(
            options = listOf("Basic", "Scientific"),
            selected = if (settings.scientific) 1 else 0,
            onSelect = { onMode(it == 1) },
            modifier = Modifier.width(220.dp),
        )
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun Badge(text: String, accent: Boolean = false) {
    val c = Q.colors
    Text(
        text,
        style = QType.tabLabel.copy(fontSize = 11.sp),
        color = if (accent) c.onAccent else c.textSecondary,
        modifier = Modifier.clip(CircleShape).background(if (accent) c.accent else c.fillMuted.copy(alpha = 0.6f)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun Display(
    state: CalcState,
    settings: AppSettings,
    shake: Float,
    compact: Boolean,
    onCursor: (Int) -> Unit,
    onFraction: () -> Unit,
    modifier: Modifier,
) {
    val c = Q.colors
    val context = LocalContext.current
    val fmt = settings.format
    val chars = state.tokens.sumOf { it.display.length }
    val exprTarget = when {
        state.evaluated -> 24f
        compact -> 34f
        chars <= 9 -> 58f
        chars <= 13 -> 48f
        chars <= 18 -> 40f
        chars <= 26 -> 32f
        else -> 28f
    }
    val exprSize by animateFloatAsState(exprTarget, spring(dampingRatio = 0.85f, stiffness = 420f), label = "exprSize")

    // Blinking caret.
    val blink = rememberInfiniteTransition(label = "caret")
    val caretAlpha by blink.animateFloat(1f, 0f, infiniteRepeatable(tween(530, delayMillis = 300), RepeatMode.Reverse), label = "caretA")

    val showCursor = !state.evaluated && state.tokens.isNotEmpty()
    val rendered = remember(state.tokens, state.cursor, showCursor) { Render.layout(state.tokens, if (showCursor) state.cursor else null) }
    val text = remember(rendered, exprSize, caretAlpha, c) { annotate(rendered, exprSize.sp, c.accent.copy(alpha = caretAlpha)) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    Column(
        modifier.offset { IntOffset(shake.dp.roundToPx(), 0) }.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (state.tokens.isEmpty() && !state.evaluated) {
            Text("0", style = exprStyle(exprSize.sp), color = c.textPrimary)
        } else {
            Text(
                text,
                style = exprStyle(exprSize.sp),
                color = if (state.evaluated) c.textSecondary else c.textPrimary,
                textAlign = TextAlign.End,
                maxLines = if (compact) 2 else 4,
                onTextLayout = { layout = it },
                modifier = Modifier.pointerInput(rendered) {
                    detectTapGestures(
                        onLongPress = { copy(context, Tok.engineText(state.tokens)) },
                        onTap = { pos ->
                            val l = layout ?: return@detectTapGestures
                            var off = l.getOffsetForPosition(pos)
                            val caretAt = caretIndex(rendered)
                            if (caretAt != null && off > caretAt) off -= 1
                            onCursor(Render.boundaryAt(rendered, off))
                        },
                    )
                },
            )
        }
        Spacer(Modifier.height(4.dp))
        // Result / live preview / error.
        Box(Modifier.fillMaxWidth().height(if (compact) 52.dp else if (settings.scientific) 62.dp else 76.dp), contentAlignment = Alignment.CenterEnd) {
            when {
                state.error != null -> Text(state.error, style = QType.title, color = c.danger)
                state.evaluated && state.result != null -> {
                    AnimatedContent(
                        targetState = state.result to state.asFraction,
                        transitionSpec = {
                            (slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it / 2 } + fadeIn(tween(180)) + scaleIn(initialScale = 0.92f)) togetherWith
                                fadeOut(tween(90))
                        },
                        label = "result",
                    ) { (r, frac) ->
                        ResultText(r, frac, fmt, if (compact) 40f else if (settings.scientific) 46f else 56f, onFraction, onCopy = { copy(context, Format.plain(r)) })
                    }
                }
                state.preview != null -> Text(
                    sci(Format.number(state.preview, fmt), 30.sp),
                    style = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Light, letterSpacing = (-0.8).sp, fontFeatureSettings = "tnum"),
                    color = c.textSecondary, maxLines = 1,
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ResultText(r: Num, asFraction: Boolean, fmt: app.quanta.math.FormatOptions, size: Float, onFraction: () -> Unit, onCopy: () -> Unit) {
    val c = Q.colors
    val frac = remember(r) { Format.fraction(r) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.combinedClickable(remember { MutableInteractionSource() }, indication = null, onLongClick = onCopy, onClick = { if (frac != null) onFraction() }),
    ) {
        if (frac != null && !asFraction) {
            Text("a/b", style = QType.tabLabel.copy(fontSize = 11.sp), color = c.accent, modifier = Modifier.clip(CircleShape).background(c.accent.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 4.dp))
            Spacer(Modifier.width(10.dp))
        }
        if (asFraction && frac != null) {
            Text("=", style = resultStyle(size.sp * 0.7f), color = c.textSecondary)
            Spacer(Modifier.width(10.dp))
            StackedFraction(frac.first, frac.second, (size * 0.55f).sp)
        } else {
            val text = Format.number(r, fmt)
            val s = when {
                text.length > 16 -> size * 0.6f
                text.length > 12 -> size * 0.75f
                else -> size
            }
            Text(sci("= $text", s.sp), style = resultStyle(s.sp), color = c.textPrimary, maxLines = 1)
        }
    }
}

@Composable
fun StackedFraction(num: String, den: String, size: TextUnit) {
    val c = Q.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(num, style = resultStyle(size), color = c.textPrimary)
        Box(Modifier.padding(vertical = 2.dp).width((maxOf(num.length, den.length) * size.value * 0.62f).dp).height(2.dp).background(c.textPrimary))
        Text(den, style = resultStyle(size), color = c.textPrimary)
    }
}

private fun exprStyle(size: TextUnit) = TextStyle(fontSize = size, lineHeight = size * 1.12f, fontWeight = FontWeight.Light, letterSpacing = (-0.03).track(size), fontFeatureSettings = "tnum")
private fun resultStyle(size: TextUnit) = TextStyle(fontSize = size, lineHeight = size * 1.1f, fontWeight = FontWeight.Normal, letterSpacing = (-0.04).track(size), fontFeatureSettings = "tnum")
private fun Double.track(size: TextUnit): TextUnit = (size.value * this).sp

private fun caretIndex(r: app.quanta.calc.Rendered): Int? {
    var off = 0
    for (s in r.segments) {
        if (s.isCursor) return off
        off += s.text.length
    }
    return null
}

/** Display segments → styled text: raised exponents, a thin accent caret. */
private fun annotate(r: app.quanta.calc.Rendered, size: TextUnit, caret: Color): AnnotatedString = buildAnnotatedString {
    for (s in r.segments) {
        if (s.isCursor) {
            withStyle(SpanStyle(color = caret, fontWeight = FontWeight.ExtraLight, fontSize = if (s.level > 0) size * 0.62f else size, baselineShift = if (s.level > 0) BaselineShift(0.45f * s.level) else null)) { append("|") }
            continue
        }
        if (s.level == 0) append(s.text)
        else withStyle(SpanStyle(fontSize = size * (if (s.level == 1) 0.6f else 0.45f), baselineShift = BaselineShift(0.5f + 0.25f * (s.level - 1)))) { append(s.text) }
    }
}

/** "1.5E−7" → "1.5×10⁻⁷" with a real superscript. */
fun sci(text: String, size: TextUnit): AnnotatedString = buildAnnotatedString {
    val i = text.indexOf('E')
    if (i < 0) { append(text); return@buildAnnotatedString }
    append(text.substring(0, i))
    append("×10")
    withStyle(SpanStyle(fontSize = size * 0.58f, baselineShift = BaselineShift.Superscript)) { append(text.substring(i + 1)) }
}

@Composable
private fun Strip(state: CalcState, onAct: (Act) -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        STRIP.forEach { chip ->
            val active = (chip.act == Act.Fraction && state.asFraction)
            Text(
                chip.label,
                style = QType.subhead,
                color = if (active) c.onAccent else c.textPrimary,
                modifier = Modifier
                    .pressable(pressedScale = 0.92f, onPress = { haptics.key() }) { onAct(chip.act) }
                    .clip(CircleShape)
                    .background(if (active) c.accent else c.card)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun Keypad(rows: List<List<KeyDef>>, second: Boolean, keyHeight: androidx.compose.ui.unit.Dp, small: Boolean, onAct: (Act) -> Unit) {
    val gap = if (small) 8.dp else 12.dp
    Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth().height(keyHeight), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { k ->
                    val useSecond = second && k.second != null
                    CalcKey(
                        label = if (useSecond) k.second!!.first else k.label,
                        style = k.style,
                        small = small || k.label.length > 2,
                        icon = k.icon,
                        active = k.act == Act.Second && second,
                        secondary = if (!second && small) k.second?.first else null,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) { onAct(if (useSecond) k.second!!.second else k.act) }
                }
            }
        }
    }
}
