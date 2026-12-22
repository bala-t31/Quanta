package app.quanta.calc

import android.content.Context
import app.quanta.data.AppSettings
import app.quanta.data.HistoryDao
import app.quanta.data.HistoryItem
import app.quanta.math.CalcError
import app.quanta.math.Engine
import app.quanta.math.Format
import app.quanta.math.Num
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CalcState(
    val tokens: List<Tok> = emptyList(),
    /** Insert position (token index). */
    val cursor: Int = 0,
    /** True right after "=": the result is the hero, the expression sits small above it. */
    val evaluated: Boolean = false,
    val result: Num? = null,
    val error: String? = null,
    /** Live answer while typing. */
    val preview: Num? = null,
    /** Show the result as a fraction (S⇔D). */
    val asFraction: Boolean = false,
    val second: Boolean = false,
    val memory: Num? = null,
    val ans: Num? = null,
    /** Bumps on each "=" so the UI can animate. */
    val equalsCount: Int = 0,
)

/**
 * The calculator's brain: keeps the expression, cursor, answer and memory.
 * Lives in the app container so it survives rotation; the expression is also
 * saved, so it's still there after the app is closed.
 */
class Calculator(
    context: Context,
    private val history: HistoryDao,
    private val settings: () -> AppSettings,
    private val scope: CoroutineScope,
) {
    private val prefs = context.getSharedPreferences("calculator", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(restore())
    val state: StateFlow<CalcState> = _state.asStateFlow()

    private val ctx: Engine.Context
        get() {
            val s = _state.value
            val vars = HashMap<String, Num>()
            s.ans?.let { vars["Ans"] = it }
            vars["M"] = s.memory ?: Num.ZERO
            return Engine.Context(degrees = settings().degrees, vars = vars)
        }

    // ---------- keys ----------

    fun insert(tok: Tok) {
        var s = _state.value
        if (s.evaluated) {
            s = if (tok.value in Tok.OPERATORS && s.result != null) {
                // Keep going from the answer.
                val r = s.result!!
                val start = Tok(Engine.literal(r), Format.number(r, settings().format))
                s.copy(tokens = listOf(start), cursor = 1, evaluated = false, error = null)
            } else {
                s.copy(tokens = emptyList(), cursor = 0, evaluated = false, error = null, result = null)
            }
        }
        val list = s.tokens.toMutableList()
        val at = s.cursor.coerceIn(0, list.size)
        // A second "." in the same number does nothing.
        if (tok == Tok.DOT && numberAround(list, at).contains('.')) return
        // Starting with an operator other than minus continues from Ans.
        if (list.isEmpty() && tok.value in setOf("+", "×", "÷", "^(", "²", "³", "⁻¹", "!", "%") && s.ans != null) {
            list += Tok.ANS
            list += tok
            commit(s.copy(tokens = list, cursor = list.size, error = null, second = false))
            return
        }
        // Replace a trailing binary operator instead of stacking "+×".
        val binary = setOf("+", "×", "÷")
        if (tok.value in binary && at > 0 && list[at - 1].value in binary + "−" && at == list.size && list.size > 1) {
            list[at - 1] = tok
            commit(s.copy(tokens = list, cursor = at, error = null, second = false))
            return
        }
        list.add(at, tok)
        commit(s.copy(tokens = list, cursor = at + 1, error = null, second = false))
    }

    private fun numberAround(list: List<Tok>, at: Int): String {
        var a = at
        while (a > 0 && list[a - 1].isDigitLike) a--
        var b = at
        while (b < list.size && list[b].isDigitLike) b++
        return list.subList(a, b).joinToString("") { it.value }
    }

    fun backspace() {
        val s = _state.value
        if (s.evaluated) {
            commit(s.copy(evaluated = false, result = null, error = null, cursor = s.tokens.size))
            return
        }
        if (s.cursor == 0 || s.tokens.isEmpty()) return
        val list = s.tokens.toMutableList()
        list.removeAt(s.cursor - 1)
        commit(s.copy(tokens = list, cursor = s.cursor - 1, error = null))
    }

    fun clear() {
        commit(_state.value.copy(tokens = emptyList(), cursor = 0, evaluated = false, result = null, error = null, preview = null, second = false, asFraction = false))
    }

    fun setCursor(i: Int) {
        val s = _state.value
        if (s.evaluated) {
            commit(s.copy(evaluated = false, result = null, error = null, cursor = i.coerceIn(0, s.tokens.size)))
        } else {
            _state.value = s.copy(cursor = i.coerceIn(0, s.tokens.size))
        }
    }

    fun moveCursor(delta: Int) = setCursor(_state.value.cursor + delta)

    /** Recomputes the preview after a setting (such as DEG/RAD) changes. */
    fun refresh() = commit(_state.value)

    fun toggleSecond() {
        _state.value = _state.value.copy(second = !_state.value.second)
    }

    fun toggleFraction() {
        _state.value = _state.value.copy(asFraction = !_state.value.asFraction)
    }

    fun equals(): Boolean {
        val s = _state.value
        if (s.tokens.isEmpty() || s.evaluated) return false
        return try {
            val r = Engine.evaluate(Tok.engineText(s.tokens), ctx)
            val next = s.copy(evaluated = true, result = r, error = null, ans = r, preview = null, equalsCount = s.equalsCount + 1, asFraction = false, cursor = s.tokens.size)
            commit(next)
            if (settings().keepHistory) save(s.tokens, r)
            true
        } catch (e: CalcError) {
            _state.value = s.copy(error = e.message ?: "Error")
            false
        } catch (e: Exception) {
            _state.value = s.copy(error = "Math error")
            false
        }
    }

    // ---------- memory ----------

    private fun currentValue(): Num? {
        val s = _state.value
        return if (s.evaluated) s.result else s.preview ?: runCatching { Engine.evaluate(Tok.engineText(s.tokens), ctx) }.getOrNull()
    }

    fun memoryAdd(sign: Int) {
        val v = currentValue() ?: return
        val m = _state.value.memory ?: Num.ZERO
        commit(_state.value.copy(memory = if (sign > 0) m + v else m - v))
    }

    fun memoryClear() = commit(_state.value.copy(memory = null))

    fun memoryRecall() {
        if (_state.value.memory != null) insert(Tok.MEM)
    }

    /** Inserts any exact value (history result, constant, converter value). */
    fun insertValue(n: Num, label: String? = null) {
        insert(Tok(Engine.literal(n), label ?: Format.number(n, settings().format)))
    }

    fun insertConstant(value: String, symbol: String) = insert(Tok("($value)", symbol))

    fun load(item: HistoryItem) {
        val toks = Tok.decode(item.tokens)
        commit(_state.value.copy(tokens = toks, cursor = toks.size, evaluated = false, result = null, error = null))
    }

    // ---------- internals ----------

    private fun commit(s: CalcState) {
        val preview = if (!s.evaluated && s.tokens.isNotEmpty() && !isPlainNumber(s.tokens)) {
            runCatching {
                Engine.evaluate(Tok.engineText(s.tokens), Engine.Context(settings().degrees, buildMap<String, Num> {
                    s.ans?.let { put("Ans", it) }
                    put("M", s.memory ?: Num.ZERO)
                }))
            }.getOrNull()
        } else null
        val next = s.copy(preview = preview)
        _state.value = next
        persist(next)
    }

    private fun isPlainNumber(t: List<Tok>) = t.all { it.isDigitLike || it.isLiteral }

    private fun save(tokens: List<Tok>, r: Num) {
        val display = Render.layout(tokens, null).segments.joinToString("") { seg ->
            if (seg.level > 0) superscript(seg.text) else seg.text
        }
        val item = HistoryItem(
            display = display,
            tokens = Tok.encode(tokens),
            resultLiteral = Engine.literal(r),
            resultText = Format.number(r, settings().format),
            time = System.currentTimeMillis(),
        )
        scope.launch { runCatching { history.upsert(item) } }
    }

    private fun persist(s: CalcState) {
        prefs.edit()
            .putString("tokens", Tok.encode(s.tokens))
            .putString("ans", s.ans?.let { Engine.literal(it) })
            .putString("memory", s.memory?.let { Engine.literal(it) })
            .putBoolean("evaluated", s.evaluated)
            .putString("result", s.result?.let { Engine.literal(it) })
            .apply()
    }

    private fun restore(): CalcState {
        fun lit(key: String): Num? = prefs.getString(key, null)?.let { runCatching { Engine.evaluate(it) }.getOrNull() }
        val tokens = Tok.decode(prefs.getString("tokens", "") ?: "")
        val result = lit("result")
        val evaluated = prefs.getBoolean("evaluated", false) && result != null
        return CalcState(
            tokens = tokens, cursor = tokens.size, ans = lit("ans"), memory = lit("memory"),
            evaluated = evaluated, result = if (evaluated) result else null,
        )
    }

    companion object {
        private const val SUP_FROM = "0123456789+−-()=.abcdefghijklmnoprstuvwxyzπ"
        private const val SUP_TO = "⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻⁻⁽⁾⁼·ᵃᵇᶜᵈᵉᶠᵍʰⁱʲᵏˡᵐⁿᵒᵖʳˢᵗᵘᵛʷˣʸᶻᵖ"

        /** Best-effort Unicode superscript for history text. */
        fun superscript(s: String): String = s.map { c ->
            val i = SUP_FROM.indexOf(c)
            if (i >= 0 && i < SUP_TO.length) SUP_TO[i] else c
        }.joinToString("")
    }
}
