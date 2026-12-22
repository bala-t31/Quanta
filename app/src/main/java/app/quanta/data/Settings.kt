package app.quanta.data

import android.content.Context
import app.quanta.math.FormatOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) { System("System"), Light("Light"), Dark("Dark") }

/** Fixed decimal places for results, or Auto. */
enum class Decimals(val label: String, val places: Int) {
    Auto("Auto", -1), D2("2", 2), D4("4", 4), D6("6", 6), D8("8", 8), D10("10", 10)
}

data class AppSettings(
    val theme: ThemeMode = ThemeMode.System,
    val accent: Int = 2,
    val haptics: Boolean = true,
    val keySound: Boolean = false,
    // Calculator
    val scientific: Boolean = false,
    val degrees: Boolean = true,
    val indianGrouping: Boolean = true,
    val decimals: Decimals = Decimals.Auto,
    val keepHistory: Boolean = true,
    // Converter
    val baseCurrency: String = "INR",
    val favCurrencies: List<String> = listOf("USD", "EUR", "GBP", "AED", "BDT"),
    // Bookkeeping
    val lastSeenVersion: String = "",
) {
    val format: FormatOptions get() = FormatOptions(indian = indianGrouping, decimals = decimals.places)
}

/** Global switches read by Haptics so every tap respects the settings. */
object HapticsConfig {
    @Volatile var enabled: Boolean = true
    @Volatile var sound: Boolean = false
}

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        apply(_settings.value)
    }

    private fun apply(s: AppSettings) {
        HapticsConfig.enabled = s.haptics
        HapticsConfig.sound = s.keySound
    }

    @Synchronized
    fun update(transform: (AppSettings) -> AppSettings) {
        val s = transform(_settings.value)
        _settings.value = s
        apply(s)
        prefs.edit()
            .putString("theme", s.theme.name)
            .putInt("accent", s.accent)
            .putBoolean("haptics", s.haptics)
            .putBoolean("keySound", s.keySound)
            .putBoolean("scientific", s.scientific)
            .putBoolean("degrees", s.degrees)
            .putBoolean("indianGrouping", s.indianGrouping)
            .putString("decimals", s.decimals.name)
            .putBoolean("keepHistory", s.keepHistory)
            .putString("baseCurrency", s.baseCurrency)
            .putString("favCurrencies", s.favCurrencies.joinToString(","))
            .putString("lastSeenVersion", s.lastSeenVersion)
            .apply()
    }

    private inline fun <reified E : Enum<E>> enumPref(key: String, default: E): E =
        runCatching { enumValueOf<E>(prefs.getString(key, default.name)!!) }.getOrDefault(default)

    private fun load(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            theme = enumPref("theme", d.theme),
            accent = prefs.getInt("accent", d.accent),
            haptics = prefs.getBoolean("haptics", d.haptics),
            keySound = prefs.getBoolean("keySound", d.keySound),
            scientific = prefs.getBoolean("scientific", d.scientific),
            degrees = prefs.getBoolean("degrees", d.degrees),
            indianGrouping = prefs.getBoolean("indianGrouping", d.indianGrouping),
            decimals = enumPref("decimals", d.decimals),
            keepHistory = prefs.getBoolean("keepHistory", d.keepHistory),
            baseCurrency = prefs.getString("baseCurrency", d.baseCurrency) ?: d.baseCurrency,
            favCurrencies = prefs.getString("favCurrencies", null)?.split(',')?.filter { it.length == 3 } ?: d.favCurrencies,
            lastSeenVersion = prefs.getString("lastSeenVersion", d.lastSeenVersion) ?: "",
        )
    }
}
