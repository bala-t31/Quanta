package app.quanta.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.quanta.AppContainer
import app.quanta.BuildConfig
import app.quanta.R
import app.quanta.data.AppSettings
import app.quanta.data.Decimals
import app.quanta.data.ThemeMode
import app.quanta.ui.components.ActionRow
import app.quanta.ui.components.Label
import app.quanta.ui.components.QCard
import app.quanta.ui.components.RowDivider
import app.quanta.ui.components.SegmentedControl
import app.quanta.ui.components.SheetPage
import app.quanta.ui.components.SwitchRow
import app.quanta.ui.components.pressable
import app.quanta.ui.theme.AccentOptions
import app.quanta.ui.theme.Q
import app.quanta.ui.theme.QMotion
import app.quanta.ui.theme.QType
import app.quanta.update.UpdateState
import app.quanta.util.rememberHaptics
import kotlinx.coroutines.launch

const val DEVELOPER_INSTAGRAM = "https://www.instagram.com/bala_t31/"
const val WEBSITE = "https://getquantaapp.netlify.app"
private const val GITHUB = "https://github.com/bala-t31/Quanta"

@Composable
fun SettingsScreen(
    container: AppContainer,
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit,
) {
    val c = Q.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    var message by remember { mutableStateOf<String?>(null) }

    SheetPage(title = "Settings", onBack = onBack) {
        item(key = "calcLabel") { Label("CALCULATOR") }
        item(key = "calc") {
            QCard(Modifier.fillMaxWidth(), padding = 18.dp) {
                Text("Digit grouping", style = QType.bodyStrong, color = c.textPrimary)
                Spacer(Modifier.height(10.dp))
                SegmentedControl(listOf("12,34,567", "1,234,567"), if (settings.indianGrouping) 0 else 1, { i -> onChange { it.copy(indianGrouping = i == 0) } })
                Spacer(Modifier.height(18.dp))
                Text("Angles", style = QType.bodyStrong, color = c.textPrimary)
                Spacer(Modifier.height(10.dp))
                SegmentedControl(listOf("Degrees", "Radians"), if (settings.degrees) 0 else 1, { i -> onChange { it.copy(degrees = i == 0) } })
                Spacer(Modifier.height(18.dp))
                Text("Decimal places", style = QType.bodyStrong, color = c.textPrimary)
                Spacer(Modifier.height(10.dp))
                SegmentedControl(Decimals.entries.map { it.label }, settings.decimals.ordinal, { i -> onChange { it.copy(decimals = Decimals.entries[i]) } })
            }
        }
        item(key = "feel") {
            QCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                SwitchRow("Haptics", "A crisp tap on every key", settings.haptics) { v -> onChange { it.copy(haptics = v) } }
                RowDivider()
                SwitchRow("Key sound", "A soft click, if touch sounds are on in Android", settings.keySound) { v -> onChange { it.copy(keySound = v) } }
                RowDivider()
                SwitchRow("Keep history", "Save each answer on this phone", settings.keepHistory) { v -> onChange { it.copy(keepHistory = v) } }
            }
        }

        item(key = "appLabel") { Label("APPEARANCE") }
        item(key = "appearance") {
            QCard(Modifier.fillMaxWidth(), padding = 18.dp) {
                Text("Theme", style = QType.bodyStrong, color = c.textPrimary)
                Spacer(Modifier.height(10.dp))
                SegmentedControl(ThemeMode.entries.map { it.label }, settings.theme.ordinal, { i -> onChange { it.copy(theme = ThemeMode.entries[i]) } })
                Spacer(Modifier.height(20.dp))
                Text("Accent color", style = QType.bodyStrong, color = c.textPrimary)
                Text(AccentOptions.getOrElse(settings.accent) { AccentOptions[0] }.name, style = QType.caption, color = c.textSecondary)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AccentOptions.forEachIndexed { i, option ->
                        val tone = if (c.isDark) option.dark else option.light
                        val ring by animateFloatAsState(if (i == settings.accent) 1f else 0f, QMotion.lively(), label = "accent")
                        Box(
                            Modifier.size(38.dp).pressable(pressedScale = 0.85f, onPress = { haptics.tick() }) { onChange { it.copy(accent = i) } }
                                .border(2.dp, tone.copy(alpha = ring), CircleShape).padding(5.dp).clip(CircleShape).background(tone),
                        )
                    }
                }
            }
        }

        item(key = "aboutLabel") { Label("ABOUT") }
        item(key = "about") { AboutCard() }
        item(key = "links") {
            QCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                ActionRow("Website", "getquantaapp.netlify.app") { open(context, WEBSITE) }
                RowDivider()
                ActionRow("Source on GitHub", "bala-t31/Quanta") { open(context, GITHUB) }
                RowDivider()
                ActionRow("Rates by Exchange Rate API", "Fallback: Frankfurter (European Central Bank)") { open(context, "https://www.exchangerate-api.com") }
                RowDivider()
                ActionRow("Check for updates", "You have ${BuildConfig.VERSION_NAME}") {
                    scope.launch {
                        container.updater.checkIfDue(force = true)
                        message = if (container.updater.state.value is UpdateState.None) "No newer version found." else "An update is available."
                    }
                }
            }
        }
        message?.let { m -> item(key = "message") { Text(m, style = QType.caption, color = c.accent, modifier = Modifier.padding(horizontal = 8.dp)) } }
        item(key = "footer") {
            Text(
                "Quanta ${BuildConfig.VERSION_NAME} · Free. No ads, no account.",
                style = QType.caption, color = c.textTertiary, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center,
            )
        }
    }
}

/** Developer shout-out with photo and an Instagram feedback button. */
@Composable
private fun AboutCard() {
    val c = Q.colors
    val context = LocalContext.current
    val haptics = rememberHaptics()
    QCard(Modifier.fillMaxWidth(), padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.developer),
                contentDescription = "Tanmoy, developer of Quanta",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(68.dp)
                    .border(2.dp, c.accent, CircleShape)
                    .padding(3.dp)
                    .clip(CircleShape),
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Made with ♥ by", style = QType.caption, color = c.textSecondary)
                Text("Tanmoy", style = QType.title, color = c.textPrimary)
                Text("@bala_t31", style = QType.caption, color = c.textSecondary)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Found a bug or have an idea? I read every message.", style = QType.caption, color = c.textSecondary)
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .pressable(onPress = { haptics.click() }) { open(context, DEVELOPER_INSTAGRAM) }
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(Color(0xFF833AB4), Color(0xFFE1306C), Color(0xFFF77737))))
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Send feedback on Instagram", style = QType.bodyStrong, color = Color.White)
        }
    }
}

fun open(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
