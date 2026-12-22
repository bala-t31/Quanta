package app.quanta.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.quanta.R
import app.quanta.ui.theme.Q
import app.quanta.ui.theme.QMotion
import app.quanta.ui.theme.QType
import app.quanta.util.rememberHaptics

/** The app icon as a rounded badge (About card, update pop-up). */
@Composable
fun AppIconBadge(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(Brush.linearGradient(listOf(Color(0xFFFFB547), Color(0xFFFF7A2F), Color(0xFFE2401C)))),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = "Quanta", modifier = Modifier.size(size * 1.5f))
    }
}

enum class KeyStyle { Digit, Operator, Function, Equals, Clear }

/**
 * A calculator key. Presses down instantly with a crisp tap, springs back, and lights up
 * a touch while held — the feel matters more than anything else in a calculator.
 */
@Composable
fun CalcKey(
    label: String,
    style: KeyStyle,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    icon: Int? = null,
    active: Boolean = false,
    secondary: String? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val c = Q.colors
    val haptics = rememberHaptics()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, if (pressed) QMotion.press() else QMotion.lively(), label = "keyScale")
    val base = when (style) {
        KeyStyle.Digit -> c.card
        KeyStyle.Operator -> c.accent.copy(alpha = if (c.isDark) 0.22f else 0.14f)
        KeyStyle.Function -> if (active) c.accent.copy(alpha = 0.22f) else c.fillMuted.copy(alpha = if (c.isDark) 0.45f else 0.55f)
        KeyStyle.Equals -> c.accent
        KeyStyle.Clear -> c.fillMuted.copy(alpha = if (c.isDark) 0.7f else 0.9f)
    }
    val bg by animateColorAsState(
        if (pressed) lighten(base, c.isDark) else base,
        animationSpec = if (pressed) androidx.compose.animation.core.tween(40) else androidx.compose.animation.core.tween(260),
        label = "keyBg",
    )
    val fg = when (style) {
        KeyStyle.Digit -> c.textPrimary
        KeyStyle.Operator -> c.accent
        KeyStyle.Function -> if (active) c.accent else c.textPrimary
        KeyStyle.Equals -> c.onAccent
        KeyStyle.Clear -> c.accent
    }
    val textStyle = when {
        small -> TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.2).sp)
        style == KeyStyle.Digit -> TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.5).sp)
        else -> TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Medium)
    }
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(percent = 50))
            .background(bg)
            .then(
                if (onLongClick != null) Modifier.combinedClickableCompat(source, onLongClick = { haptics.confirm(); onLongClick() }) { haptics.key(); onClick() }
                else Modifier.clickable(interactionSource = source, indication = null) { haptics.key(); onClick() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(painterResource(icon), label, tint = fg, modifier = Modifier.size(if (small) 20.dp else 26.dp))
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (secondary != null) Text(secondary, style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.SemiBold), color = c.textSecondary, maxLines = 1)
                Text(label, style = textStyle, color = fg, maxLines = 1)
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(source: MutableInteractionSource, onLongClick: () -> Unit, onClick: () -> Unit): Modifier =
    this.then(
        Modifier.combinedClickable(interactionSource = source, indication = null, onLongClick = onLongClick, onClick = onClick),
    )

private fun lighten(c: Color, dark: Boolean): Color {
    val t = if (dark) 0.18f else 0.10f
    val target = if (dark) Color.White else Color.Black
    return Color(
        red = c.red + (target.red - c.red) * t,
        green = c.green + (target.green - c.green) * t,
        blue = c.blue + (target.blue - c.blue) * t,
        alpha = maxOf(c.alpha, 0.35f),
    )
}

/** Square tile with a typographic glyph — used for converter categories and tools. */
@Composable
fun GlyphTile(glyph: String, title: String, tint: Color, modifier: Modifier = Modifier, subtitle: String? = null, onClick: () -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    Column(
        modifier
            .pressable(pressedScale = 0.95f, onPress = { haptics.click() }, onClick = onClick)
            .clip(RoundedCornerShape(24.dp))
            .background(c.card)
            .padding(14.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = if (c.isDark) 0.22f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                glyph,
                style = TextStyle(fontSize = if (glyph.length > 3) 12.sp else if (glyph.length > 2) 14.sp else 18.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
                color = tint, maxLines = 1,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = QType.bodyStrong.copy(fontSize = 15.sp), color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitle != null) Text(subtitle, style = QType.caption, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Labelled number input for the tools. Accepts expressions too ("2/3", "1.5E3", "√2"). */
@Composable
fun NumberField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    hint: String = "0",
    keyboard: KeyboardType = KeyboardType.Decimal,
    error: Boolean = false,
) {
    val c = Q.colors
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(c.card)
            .border(1.dp, if (error) c.danger.copy(alpha = 0.6f) else Color.Transparent, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(label, style = QType.caption, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(hint, style = QType.statValue, color = c.textTertiary)
                BasicTextField(
                    value = value,
                    onValueChange = onValue,
                    singleLine = true,
                    textStyle = QType.statValue.copy(color = c.textPrimary),
                    cursorBrush = SolidColor(c.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (suffix != null) {
                Spacer(Modifier.width(8.dp))
                Text(suffix, style = QType.subhead, color = c.textSecondary)
            }
        }
    }
}

/** A row in a results card: label on the left, value on the right; tap to copy. */
@Composable
fun ResultRow(label: String, value: String, modifier: Modifier = Modifier, strong: Boolean = false, valueColor: Color? = null) {
    val c = Q.colors
    val context = LocalContext.current
    val haptics = rememberHaptics()
    Row(
        modifier
            .fillMaxWidth()
            .clickable(remember { MutableInteractionSource() }, indication = null) {
                haptics.click()
                copy(context, value)
            }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = QType.body, color = c.textSecondary, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Text(
            value,
            style = if (strong) QType.statValue else QType.bodyStrong,
            color = valueColor ?: if (strong) c.accent else c.textPrimary,
            textAlign = TextAlign.End,
        )
    }
}

/** The big answer at the top of a tool, with a caption. */
@Composable
fun HeroResult(caption: String, value: String, modifier: Modifier = Modifier, sub: String? = null) {
    val c = Q.colors
    val context = LocalContext.current
    QCard(modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, indication = null) { copy(context, value) }, padding = 20.dp) {
        Text(caption.uppercase(), style = QType.label, color = c.textSecondary)
        Spacer(Modifier.height(6.dp))
        val size = if (value.length > 18) 24.sp else if (value.length > 12) 32.sp else 42.sp
        Text(value, style = QType.bigValue.copy(fontSize = size, lineHeight = size * 1.15f), color = c.accent, maxLines = 3)
        if (sub != null) {
            Spacer(Modifier.height(4.dp))
            Text(sub, style = QType.caption, color = c.textSecondary)
        }
    }
}

/** A row of choice chips. */
@Composable
fun ChipRow(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, o -> Chip(o, i == selected) { onSelect(i) } }
    }
}

@Composable
fun Note(text: String, modifier: Modifier = Modifier) {
    Text(text, style = QType.caption, color = Q.colors.textTertiary, modifier = modifier.padding(horizontal = 8.dp))
}

@Composable
fun ErrorText(text: String) {
    Text(text, style = QType.caption, color = Q.colors.danger, modifier = Modifier.padding(horizontal = 8.dp))
}

/** Copies a number without separators so it pastes cleanly elsewhere. */
fun copy(context: Context, text: String) = copyText(context, text.replace(",", "").replace('−', '-'))

/** Copies text exactly as shown. */
fun copyText(context: Context, text: String) {
    val cm = context.getSystemService(ClipboardManager::class.java) ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Quanta", text))
    if (android.os.Build.VERSION.SDK_INT < 33) Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
}

@Composable
fun SmallGlassButton(text: String, modifier: Modifier = Modifier, icon: Int? = null, onClick: () -> Unit) {
    val c = Q.colors
    val haptics = rememberHaptics()
    Row(
        modifier
            .pressable(pressedScale = 0.94f, onPress = { haptics.click() }, onClick = onClick)
            .clip(CircleShape)
            .background(c.card)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(painterResource(icon), null, tint = c.accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = QType.subhead, color = c.accent)
    }
}
