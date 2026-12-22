package app.quanta.ui.screens

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.quanta.AppContainer
import app.quanta.R
import app.quanta.data.AppSettings
import app.quanta.data.Category
import app.quanta.data.CategoryKind
import app.quanta.data.CurrencyRepo
import app.quanta.data.Units
import app.quanta.math.Format
import app.quanta.math.FormatOptions
import app.quanta.ui.components.CalcKey
import app.quanta.ui.components.GlassIconButton
import app.quanta.ui.components.GlyphTile
import app.quanta.ui.components.KeyStyle
import app.quanta.ui.components.QCard
import app.quanta.ui.components.RowDivider
import app.quanta.ui.components.SegmentedControl
import app.quanta.ui.components.TabPage
import app.quanta.ui.components.copy
import app.quanta.ui.components.pressable
import app.quanta.ui.theme.Q
import app.quanta.ui.theme.QType
import app.quanta.util.rememberHaptics
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext

@Composable
fun ConvertScreen(container: AppContainer, settings: AppSettings, onOpen: (String) -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    val rates by container.currency.rates.collectAsStateWithLifecycle()
    TabPage(title = "Convert") {
        item(key = "currency") {
            QCard(
                Modifier.fillMaxWidth().pressable(pressedScale = 0.98f, onPress = { haptics.click() }) { onOpen("currency") },
                padding = 18.dp,
            ) {
                Text("CURRENCY", style = QType.label, color = c.textSecondary)
                Spacer(Modifier.height(6.dp))
                val r = rates
                if (r == null) {
                    Text("Today's exchange rates", style = QType.title, color = c.textPrimary)
                    Text("Go online once to download them. They work offline after that.", style = QType.caption, color = c.textSecondary)
                } else {
                    val base = settings.baseCurrency
                    settings.favCurrencies.filter { it != base }.take(3).forEach { code ->
                        val v = r.convert(1.0, code, base)
                        if (v != null) Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${CurrencyRepo.flag(code)}  1 $code", style = QType.body, color = c.textSecondary, modifier = Modifier.weight(1f))
                            Text("${money(v, settings.indianGrouping)} $base", style = QType.bodyStrong, color = c.textPrimary)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Rates from ${DateUtils.getRelativeTimeSpanString(r.updatedAt)}", style = QType.caption, color = c.textTertiary)
                }
            }
        }
        Units.all.filter { it.kind != CategoryKind.Currency }.chunked(3).forEach { row ->
            item(key = row.first().id) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { cat -> GlyphTile(cat.glyph, cat.name, cat.tint, Modifier.weight(1f)) { onOpen(cat.id) } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private fun money(v: Double, indian: Boolean): String {
    if (v.isNaN() || v.isInfinite()) return "—"
    val o = FormatOptions(indian = indian, sig = 5)
    return if (kotlin.math.abs(v) >= 1) Format.short(v, 2, FormatOptions(indian = indian)) else Format.decimal(BigDecimal(v), o)
}

private fun measure(v: Double, indian: Boolean): String =
    if (v.isNaN() || v.isInfinite()) "—" else Format.decimal(BigDecimal(v).round(MathContext(14)), FormatOptions(indian = indian, sig = 9))

/** One selectable unit or currency. */
private data class Option(val id: String, val name: String, val symbol: String, val note: String? = null, val flag: String? = null)

@Composable
fun ConverterSheet(container: AppContainer, settings: AppSettings, category: Category, onBack: () -> Unit) {
    when (category.kind) {
        CategoryKind.NumberBase -> NumberBaseSheet(onBack)
        else -> UnitConverter(container, settings, category, onBack)
    }
}

@Composable
private fun SheetHeader(title: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassIconButton(R.drawable.ic_chevron_left, "Back", onBack, size = 44.dp)
        Spacer(Modifier.width(14.dp))
        Text(title, style = QType.title.copy(fontSize = 26.sp, lineHeight = 30.sp), color = Q.colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1)
        trailing()
    }
}

@Composable
private fun UnitConverter(container: AppContainer, settings: AppSettings, category: Category, onBack: () -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isCurrency = category.kind == CategoryKind.Currency
    val rates by container.currency.rates.collectAsStateWithLifecycle()
    val loading by container.currency.loading.collectAsStateWithLifecycle()

    val options: List<Option> = remember(category.id, rates, settings.favCurrencies, settings.baseCurrency) {
        if (!isCurrency) category.units.map { Option(it.id, it.name, it.symbol, it.note) }
        else {
            val first = listOf(settings.baseCurrency) + settings.favCurrencies
            val codes = rates?.perUsd?.keys.orEmpty()
            (first.filter { it in codes } + codes.sorted()).distinct()
                .map { Option(it, CurrencyRepo.name(it), it, flag = CurrencyRepo.flag(it)) }
        }
    }

    var input by rememberSaveable(category.id) { mutableStateOf("1") }
    var fresh by rememberSaveable(category.id) { mutableStateOf(true) }
    var from by rememberSaveable(category.id) {
        mutableStateOf(if (isCurrency) settings.favCurrencies.firstOrNull { it != settings.baseCurrency } ?: "USD" else category.defaultFrom)
    }
    var to by rememberSaveable(category.id) { mutableStateOf(if (isCurrency) settings.baseCurrency else category.defaultTo) }
    // 0 = closed, 1 = picking "from", 2 = picking "to".
    var picking by remember { mutableStateOf(0) }

    LaunchedEffect(isCurrency) { if (isCurrency) runCatching { container.currency.refreshIfStale() } }
    BackHandler(enabled = picking != 0) { picking = 0 }

    val amount = input.replace('−', '-').toDoubleOrNull() ?: 0.0
    fun convert(target: String): Double =
        if (isCurrency) rates?.convert(amount, from, target) ?: Double.NaN
        else category.unit(target).fromBase(category.unit(from).toBase(amount))
    fun show(v: Double) = if (isCurrency) money(v, settings.indianGrouping) else measure(v, settings.indianGrouping)

    fun type(k: String) {
        val cur = if (fresh) "" else input
        fresh = false
        input = when (k) {
            "." -> if (cur.contains('.')) cur else cur.ifEmpty { "0" } + "."
            "±" -> if (cur.startsWith("−")) cur.drop(1) else "−" + cur.ifEmpty { input }
            else -> if (cur == "−0") "−" + k.trimStart('0').ifEmpty { "0" } else if (cur == "0") k.trimStart('0').ifEmpty { "0" } else if (cur.length >= 15) cur else (cur + k).let { if (it == "00") "0" else it }
        }
    }

    Box(Modifier.fillMaxSize().background(c.background).clickable(remember { MutableInteractionSource() }, indication = null) { }) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 14.dp)) {
            SheetHeader(category.name, onBack) {
                if (isCurrency) GlassIconButton(R.drawable.ic_refresh, "Update rates", {
                    scope.launch { if (container.currency.refreshIfStale(force = true)) haptics.confirm() else haptics.reject() }
                }, size = 44.dp, active = loading)
            }

            if (isCurrency && rates == null) {
                QCard(Modifier.fillMaxWidth(), padding = 24.dp) {
                    Text(if (loading) "Getting today's rates…" else "No rates yet", style = QType.title, color = c.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text("Connect to the internet and tap refresh. Quanta updates rates daily and keeps them for offline use.", style = QType.caption, color = c.textSecondary)
                }
                return@Column
            }

            Box(contentAlignment = Alignment.Center) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val f = options.firstOrNull { it.id == from } ?: options.first()
                    val t = options.firstOrNull { it.id == to } ?: options.first()
                    ValueCard(f, Format.group(input.replace('−', '-'), FormatOptions(indian = settings.indianGrouping)).replace('-', '−'), active = true) { picking = 1 }
                    ValueCard(t, show(convert(t.id)), active = false, onLongValue = { copy(context, show(convert(t.id))) }) { picking = 2 }
                }
                GlassIconButton(R.drawable.ic_swap, "Swap", { val x = from; from = to; to = x }, size = 42.dp, tint = c.accent)
            }
            if (isCurrency) rates?.let {
                Text(
                    "Updated ${DateUtils.getRelativeTimeSpanString(it.updatedAt)} · ${it.source} · mid-market rate",
                    style = QType.caption, color = c.textTertiary, modifier = Modifier.padding(start = 8.dp, top = 8.dp),
                )
            }

            // Every unit at once.
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(24.dp)).background(c.card)) {
                items(options, key = { it.id }) { o ->
                    Column {
                        Row(
                            Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, indication = null) { haptics.tick(); to = o.id }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                                Text((o.flag?.let { "$it  " } ?: "") + o.name, style = QType.subhead, color = if (o.id == to) c.accent else c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (o.note != null) Text(o.note, style = QType.caption, color = c.textTertiary)
                            }
                            Text(sci(show(convert(o.id)), 15.sp), style = QType.subhead, color = c.textPrimary, maxLines = 1)
                            Text(" ${o.symbol}", style = QType.caption, color = c.textSecondary)
                        }
                        RowDivider(16.dp)
                    }
                }
            }

            NumberPad(
                rows = listOf(listOf("7", "8", "9", "⌫"), listOf("4", "5", "6", "AC"), listOf("1", "2", "3", if (category.id == "temp") "±" else "00"), listOf(".", "0")),
                onKey = { k ->
                    when (k) {
                        "⌫" -> { input = if (fresh) "0" else input.dropLast(1).ifEmpty { "0" }.let { if (it == "−") "0" else it }; fresh = false }
                        "AC" -> { input = "0"; fresh = false }
                        else -> type(k)
                    }
                },
                onUse = {
                    val v = convert(to)
                    if (!v.isNaN() && !v.isInfinite()) {
                        container.calculator.insertValue(app.quanta.math.Num.Rat.of(BigDecimal(v).round(MathContext(12))))
                        haptics.confirm()
                        onBack()
                    }
                },
            )
        }

        AnimatedVisibility(picking != 0, enter = fadeIn(), exit = fadeOut()) {
            OptionPicker(options, if (picking == 1) from else to, searchable = options.size > 12, onDismiss = { picking = 0 }) { id ->
                if (picking == 1) from = id else if (picking == 2) to = id
                if (isCurrency && id != settings.baseCurrency) container.settings.update { s ->
                    s.copy(favCurrencies = (listOf(id) + s.favCurrencies).distinct().take(6))
                }
                picking = 0
            }
        }
    }
}

@Composable
private fun ValueCard(o: Option, value: String, active: Boolean, onLongValue: (() -> Unit)? = null, onPick: () -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.card)
            .border(1.5.dp, if (active) c.accent.copy(alpha = 0.55f) else Color.Transparent, RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(0.42f).pressable(onPress = { haptics.click() }, onClick = onPick)) {
            Text((o.flag?.let { "$it " } ?: "") + o.symbol + " ▾", style = QType.bodyStrong, color = c.accent, maxLines = 1)
            Text(o.name, style = QType.caption, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val size = if (value.length > 14) 20.sp else if (value.length > 10) 25.sp else 32.sp
        Text(
            sci(value, size), style = QType.statValue.copy(fontSize = size, lineHeight = 38.sp), color = c.textPrimary, maxLines = 1,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(0.58f).clickable(remember { MutableInteractionSource() }, indication = null, enabled = onLongValue != null) { haptics.click(); onLongValue?.invoke() },
        )
    }
}

@Composable
private fun NumberPad(rows: List<List<String>>, onKey: (String) -> Unit, onUse: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEachIndexed { i, row ->
            Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    CalcKey(
                        k, if (k == "AC" || k == "⌫") KeyStyle.Clear else KeyStyle.Digit,
                        Modifier.weight(1f).fillMaxHeight(), small = k == "AC",
                        icon = if (k == "⌫") R.drawable.ic_backspace else null,
                    ) { onKey(k) }
                }
                if (i == rows.lastIndex) {
                    CalcKey("Use in calculator", KeyStyle.Equals, Modifier.weight(2.1f).fillMaxHeight(), small = true) { onUse() }
                }
            }
        }
    }
}

@Composable
private fun OptionPicker(options: List<Option>, selected: String, searchable: Boolean, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    var q by remember { mutableStateOf("") }
    val list = if (q.isBlank()) options else options.filter { it.name.contains(q, true) || it.symbol.contains(q, true) }
    BottomSheetFrame(onDismiss) {
        if (searchable) {
            Box(Modifier.fillMaxWidth().clip(CircleShape).background(c.fillMuted.copy(alpha = 0.5f)).padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (q.isEmpty()) Text("Search", style = QType.body, color = c.textTertiary)
                BasicTextField(q, { q = it }, singleLine = true, textStyle = QType.body.copy(color = c.textPrimary), cursorBrush = SolidColor(c.accent), modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(8.dp))
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            items(list, key = { it.id }) { o ->
                Row(
                    Modifier.fillMaxWidth().pressable(pressedScale = 0.98f, onPress = { haptics.tick() }) { onPick(o.id) }.padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text((o.flag?.let { "$it  " } ?: "") + o.name, style = QType.body, color = if (o.id == selected) c.accent else c.textPrimary)
                        if (o.note != null) Text(o.note, style = QType.caption, color = c.textTertiary)
                    }
                    Text(o.symbol, style = QType.subhead, color = c.textSecondary)
                }
            }
        }
    }
}

private val BASES = listOf("BIN" to 2, "OCT" to 8, "DEC" to 10, "HEX" to 16)

@Composable
private fun NumberBaseSheet(onBack: () -> Unit) {
    val c = Q.colors
    val context = LocalContext.current
    val haptics = rememberHaptics()
    var base by rememberSaveable { mutableStateOf(2) }
    var input by rememberSaveable { mutableStateOf("0") }
    val radix = BASES[base].second
    val value = runCatching { BigInteger(input, radix) }.getOrDefault(BigInteger.ZERO)

    Column(
        Modifier.fillMaxSize().background(c.background).clickable(remember { MutableInteractionSource() }, indication = null) { }
            .systemBarsPadding().padding(horizontal = 14.dp),
    ) {
        SheetHeader("Number base", onBack)
        SegmentedControl(BASES.map { it.first }, base, { i ->
            input = value.toString(BASES[i].second).uppercase()
            base = i
        })
        Spacer(Modifier.height(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BASES.forEachIndexed { i, (name, r) ->
                val text = value.toString(r).uppercase()
                val chunk = when (r) { 2 -> 4; 8 -> 3; 16 -> 4; else -> 0 }
                val pretty = if (chunk == 0) Format.group(text) else text.reversed().chunked(chunk).joinToString(" ").reversed()
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.card)
                        .border(1.5.dp, if (i == base) c.accent.copy(alpha = 0.55f) else Color.Transparent, RoundedCornerShape(20.dp))
                        .clickable(remember { MutableInteractionSource() }, indication = null) { haptics.click(); copy(context, text) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, style = QType.label, color = if (i == base) c.accent else c.textSecondary, modifier = Modifier.width(48.dp))
                    Text(pretty, style = QType.title, color = c.textPrimary, maxLines = 2, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
            }
        }
        val rows = listOf(listOf("A", "B", "7", "8", "9"), listOf("C", "D", "4", "5", "6"), listOf("E", "F", "1", "2", "3"), listOf("AC", "⌫", "0"))
        Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        val digit = if (k.length == 1 && k != "⌫") Character.digit(k[0], 16) else -1
                        val allowed = digit < radix
                        CalcKey(
                            k, if (k == "AC" || k == "⌫") KeyStyle.Clear else if (!allowed || k[0].isLetter()) KeyStyle.Function else KeyStyle.Digit,
                            Modifier.weight(1f).fillMaxHeight().then(if (allowed) Modifier else Modifier.alpha(0.3f)),
                            small = k == "AC", icon = if (k == "⌫") R.drawable.ic_backspace else null,
                        ) {
                            when {
                                k == "AC" -> input = "0"
                                k == "⌫" -> input = input.dropLast(1).ifEmpty { "0" }
                                allowed && input.length < 64 -> input = if (input == "0") k else input + k
                            }
                        }
                    }
                }
            }
        }
    }
}
