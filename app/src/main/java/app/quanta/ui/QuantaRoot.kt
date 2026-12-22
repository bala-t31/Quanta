package app.quanta.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.quanta.AppContainer
import app.quanta.R
import app.quanta.data.Units
import app.quanta.science.Formula
import app.quanta.science.Formulas
import app.quanta.ui.components.AmbientBackground
import app.quanta.ui.components.Banner
import app.quanta.ui.components.GlassTabBar
import app.quanta.ui.components.TabItem
import app.quanta.ui.screens.CalculatorScreen
import app.quanta.ui.screens.ConvertScreen
import app.quanta.ui.screens.ConverterSheet
import app.quanta.ui.screens.FormulaSolver
import app.quanta.ui.screens.HistoryScreen
import app.quanta.ui.screens.SettingsScreen
import app.quanta.ui.screens.ToolHost
import app.quanta.ui.screens.ToolsScreen
import app.quanta.ui.screens.UpdateDialog
import app.quanta.ui.theme.Q
import app.quanta.ui.theme.QMotion
import app.quanta.update.UpdateState

private val Tabs = listOf(
    TabItem("Calculate", R.drawable.ic_tab_calc),
    TabItem("Convert", R.drawable.ic_tab_convert),
    TabItem("Tools", R.drawable.ic_tab_tools),
    TabItem("History", R.drawable.ic_history),
)

@Composable
fun QuantaRoot(container: AppContainer) {
    val c = Q.colors
    val focus = LocalFocusManager.current
    val settings by container.settings.settings.collectAsStateWithLifecycle()
    val updateState by container.updater.state.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var tool by rememberSaveable { mutableStateOf<String?>(null) }
    var formula by rememberSaveable { mutableStateOf<String?>(null) }

    val toCalculator = { focus.clearFocus(); tool = null; category = null; tab = 0 }

    BackHandler(enabled = tab != 0 && !showSettings && category == null && tool == null) { tab = 0 }
    BackHandler(enabled = showSettings) { showSettings = false }
    BackHandler(enabled = tool != null) { focus.clearFocus(); tool = null }
    BackHandler(enabled = formula != null) { focus.clearFocus(); formula = null }

    AmbientBackground(glow = c.accent, modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                (fadeIn(tween(220, delayMillis = 40)) + scaleIn(QMotion.smooth(), initialScale = 0.985f)) togetherWith fadeOut(tween(110))
            },
            label = "tabs",
        ) { page ->
            when (page) {
                0 -> CalculatorScreen(container, settings, onConstants = { tool = "constants" })
                1 -> ConvertScreen(container, settings) { category = it }
                2 -> ToolsScreen { tool = it }
                else -> HistoryScreen(container, onUsed = toCalculator)
            }
        }

        GlassTabBar(
            tabs = Tabs,
            selected = tab,
            onSelect = { tab = it },
            sideIcon = R.drawable.ic_settings,
            onSide = { showSettings = true },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        )

        Overlay(category) { id ->
            Units.byId(id)?.let { cat ->
                BackHandler { category = null }
                ConverterSheet(container, settings, cat, onBack = { if (category == id) category = null })
            }
        }
        Overlay(tool) { id ->
            ToolHost(id, container, settings, onBack = { focus.clearFocus(); tool = null }, onUsed = toCalculator, onFormula = { formula = it.title })
        }
        Overlay(formula) { title ->
            Formulas.all.firstOrNull { it.title == title }?.let { f: Formula -> FormulaSolver(f, settings) { focus.clearFocus(); formula = null } }
        }
        Overlay(if (showSettings) "settings" else null) {
            SettingsScreen(container, settings, onChange = { container.settings.update(it) }, onBack = { showSettings = false })
        }

        val busy = updateState
        if (busy is UpdateState.Ready) {
            Column(Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp).navigationBarsPadding().padding(top = 44.dp)) {
                Banner(R.drawable.ic_download, "Quanta ${busy.update.version} is ready", "Downloaded. Tap to install.", "Install") { container.updater.install() }
            }
        }

        // In-app update pop-up, once per version.
        val available = (updateState as? UpdateState.Available)?.update
        var popupHidden by remember(available?.version) {
            mutableStateOf(available == null || container.updater.popupDismissed(available.version))
        }
        AnimatedVisibility(
            visible = available != null && !popupHidden,
            enter = fadeIn(tween(220)) + scaleIn(QMotion.lively(), initialScale = 0.9f),
            exit = fadeOut(tween(160)),
        ) {
            val shown = remember { mutableStateOf(available) }
            if (available != null) shown.value = available
            shown.value?.let { u ->
                UpdateDialog(
                    update = u,
                    onUpdate = { popupHidden = true; container.updater.download() },
                    onLater = { popupHidden = true; container.updater.dismissPopup(u.version) },
                )
            }
        }
    }
}

/** Slides a full-screen page in while [value] is set; keeps showing it while it slides out. */
@Composable
private fun Overlay(value: String?, content: @Composable (String) -> Unit) {
    val last = remember { mutableStateOf(value) }
    if (value != null) last.value = value
    AnimatedVisibility(
        visible = value != null,
        enter = slideInHorizontally(QMotion.snappy<IntOffset>()) { it } + fadeIn(tween(200)),
        exit = slideOutHorizontally(QMotion.snappy<IntOffset>()) { it } + fadeOut(tween(180)),
    ) {
        Box(Modifier.fillMaxSize().imePadding()) {
            last.value?.let { v -> key(v) { content(v) } }
        }
    }
}
