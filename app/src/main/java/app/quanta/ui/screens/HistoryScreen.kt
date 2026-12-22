package app.quanta.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.quanta.AppContainer
import app.quanta.R
import app.quanta.data.HistoryItem
import app.quanta.math.Engine
import app.quanta.ui.components.Label
import app.quanta.ui.components.QCard
import app.quanta.ui.components.RowDivider
import app.quanta.ui.components.TabPage
import app.quanta.ui.components.copy
import app.quanta.ui.components.glassSurface
import app.quanta.ui.components.pressable
import app.quanta.ui.theme.Q
import app.quanta.ui.theme.QType
import app.quanta.util.rememberHaptics
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(container: AppContainer, onUsed: () -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val flow = remember { container.history.all() }
    val items by flow.collectAsStateWithLifecycle(initialValue = emptyList())
    var query by rememberSaveable { mutableStateOf("") }
    var selected by remember { mutableStateOf<HistoryItem?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val filtered = remember(items, query) {
        if (query.isBlank()) items
        else items.filter { it.display.contains(query, true) || it.resultText.contains(query, true) || it.note.contains(query, true) }
    }
    val pinned = filtered.filter { it.pinned }
    val byDay = filtered.filter { !it.pinned }.groupBy { Instant.ofEpochMilli(it.time).atZone(ZoneId.systemDefault()).toLocalDate() }

    Box(Modifier.fillMaxSize()) {
        TabPage(
            title = "History",
            subtitle = if (items.isEmpty()) null else "${items.size} calculations",
            trailing = {
                if (items.any { !it.pinned }) {
                    Text(
                        "Clear", style = QType.subhead, color = c.danger,
                        modifier = Modifier.pressable(onPress = { haptics.click() }) { confirmClear = true }.padding(8.dp),
                    )
                }
            },
        ) {
            item(key = "search") { SearchField(query) { query = it } }
            if (items.isEmpty()) {
                item(key = "empty") {
                    QCard(Modifier.fillMaxWidth(), padding = 24.dp) {
                        Text("Nothing here yet", style = QType.title, color = c.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text("Every answer you get with “=” lands here, so you can reuse it, pin it or add a note.", style = QType.caption, color = c.textSecondary)
                    }
                }
            }
            if (pinned.isNotEmpty()) {
                item(key = "pinnedLabel") { Label("PINNED") }
                item(key = "pinned") { Group(pinned) { selected = it } }
            }
            byDay.forEach { (day, list) ->
                item(key = "label$day") { Label(dayLabel(day).uppercase()) }
                item(key = "day$day") { Group(list) { selected = it } }
            }
        }

        val sel = selected
        AnimatedVisibility(sel != null, enter = fadeIn(tween(160)), exit = fadeOut(tween(140))) {
            val last = remember { mutableStateOf(sel) }
            if (sel != null) last.value = sel
            last.value?.let { item ->
                ItemSheet(
                    item = item,
                    onDismiss = { selected = null },
                    onUseResult = {
                        runCatching { Engine.evaluate(item.resultLiteral) }.getOrNull()?.let { container.calculator.insertValue(it, item.resultText) }
                        selected = null; onUsed()
                    },
                    onEdit = { container.calculator.load(item); selected = null; onUsed() },
                    onPin = { scope.launch { container.history.upsert(item.copy(pinned = !item.pinned)) }; selected = null },
                    onDelete = { scope.launch { container.history.delete(item.id) }; selected = null },
                    onNote = { note -> scope.launch { container.history.upsert(item.copy(note = note)) } },
                )
            }
        }
        AnimatedVisibility(confirmClear, enter = fadeIn(tween(160)), exit = fadeOut(tween(140))) {
            ConfirmSheet(
                title = "Clear history?",
                text = "Removes everything except pinned calculations.",
                action = "Clear",
                onConfirm = { scope.launch { container.history.clearUnpinned() }; confirmClear = false },
                onDismiss = { confirmClear = false },
            )
        }
    }
}

private fun dayLabel(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> if (d.year == today.year) d.format(DateTimeFormatter.ofPattern("EEEE, d MMM")) else d.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val c = Q.colors
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(c.card).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_search), null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Search answers and notes", style = QType.body, color = c.textTertiary)
            BasicTextField(query, onChange, singleLine = true, textStyle = QType.body.copy(color = c.textPrimary), cursorBrush = SolidColor(c.accent), modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Group(list: List<HistoryItem>, onClick: (HistoryItem) -> Unit) {
    QCard(Modifier.fillMaxWidth(), padding = 0.dp) {
        list.forEachIndexed { i, item ->
            if (i > 0) RowDivider()
            HistoryRow(item) { onClick(item) }
        }
    }
}

@Composable
private fun HistoryRow(item: HistoryItem, onClick: () -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    val time = remember(item.time) { Instant.ofEpochMilli(item.time).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("h:mm a")) }
    Column(
        Modifier.fillMaxWidth().pressable(pressedScale = 0.98f, onPress = { haptics.click() }, onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(time, style = QType.caption, color = c.textTertiary)
            if (item.pinned) {
                Spacer(Modifier.width(6.dp))
                Icon(painterResource(R.drawable.ic_pin), null, tint = c.accent, modifier = Modifier.size(12.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(item.display, style = QType.subhead, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
        Text(sci("= ${item.resultText}", 24.sp), style = QType.statValue, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (item.note.isNotEmpty()) Text(item.note, style = QType.caption, color = c.accent)
    }
}

@Composable
private fun ItemSheet(
    item: HistoryItem,
    onDismiss: () -> Unit,
    onUseResult: () -> Unit,
    onEdit: () -> Unit,
    onPin: () -> Unit,
    onDelete: () -> Unit,
    onNote: (String) -> Unit,
) {
    val c = Q.colors
    val context = LocalContext.current
    var note by remember(item.id) { mutableStateOf(item.note) }
    BottomSheetFrame(onDismiss) {
        Text(item.display, style = QType.subhead, color = c.textSecondary, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
        Text(sci("= ${item.resultText}", 34.sp), style = QType.bigValue.copy(fontSize = 34.sp), color = c.textPrimary, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.fillMuted.copy(alpha = 0.5f)).padding(14.dp)) {
            if (note.isEmpty()) Text("Add a note (e.g. “Electricity bill”)", style = QType.body, color = c.textTertiary)
            BasicTextField(note, { note = it; onNote(it) }, textStyle = QType.body.copy(color = c.textPrimary), cursorBrush = SolidColor(c.accent), modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(12.dp))
        SheetAction("Use the answer", c.accent, onUseResult)
        SheetAction("Edit the calculation", c.textPrimary, onEdit)
        SheetAction("Copy answer", c.textPrimary) { copy(context, item.resultText); onDismiss() }
        SheetAction(if (item.pinned) "Unpin" else "Pin to top", c.textPrimary, onPin)
        SheetAction("Delete", c.danger, onDelete)
    }
}

@Composable
fun SheetAction(text: String, color: Color, onClick: () -> Unit) {
    val haptics = rememberHaptics()
    Text(
        text, style = QType.bodyStrong, color = color, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().pressable(pressedScale = 0.97f, onPress = { haptics.click() }, onClick = onClick).padding(vertical = 13.dp),
    )
}

/** Dimmed backdrop with a glass card rising from the bottom. */
@Composable
fun BottomSheetFrame(onDismiss: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val c = Q.colors
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(12.dp)
                .fillMaxWidth()
                .glassSurface(RoundedCornerShape(32.dp))
                .background(c.card.copy(alpha = 0.7f))
                .clickable(remember { MutableInteractionSource() }, indication = null) { }
                .padding(20.dp),
            content = content,
        )
    }
}

@Composable
fun ConfirmSheet(title: String, text: String, action: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val c = Q.colors
    BottomSheetFrame(onDismiss) {
        Text(title, style = QType.title, color = c.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(text, style = QType.caption, color = c.textSecondary)
        Spacer(Modifier.height(10.dp))
        SheetAction(action, c.danger, onConfirm)
        SheetAction("Cancel", c.textSecondary, onDismiss)
    }
}
