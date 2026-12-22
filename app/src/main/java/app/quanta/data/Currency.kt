package app.quanta.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Rates(
    /** Units of each currency per 1 US dollar. */
    val perUsd: Map<String, Double>,
    /** When the provider last updated them (ms). */
    val updatedAt: Long,
    /** When Quanta fetched them (ms). */
    val fetchedAt: Long,
    val source: String,
) {
    fun convert(amount: Double, from: String, to: String): Double? {
        val f = perUsd[from] ?: return null
        val t = perUsd[to] ?: return null
        return amount / f * t
    }
}

/**
 * Daily exchange rates. Fetched from ExchangeRate-API's open endpoint (updated once a
 * day), with the ECB-based Frankfurter API as a fallback, and cached for offline use.
 */
class CurrencyRepo(context: Context) {
    private val prefs = context.getSharedPreferences("rates", Context.MODE_PRIVATE)
    private val _rates = MutableStateFlow(loadCached())
    val rates: StateFlow<Rates?> = _rates.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    val isStale: Boolean
        get() = (_rates.value?.fetchedAt ?: 0L) < System.currentTimeMillis() - 12 * 3_600_000L

    /** Fetches new rates when the cached ones are older than 12 hours (or [force]). */
    suspend fun refreshIfStale(force: Boolean = false): Boolean {
        if (!force && !isStale) return true
        if (_loading.value) return false
        _loading.value = true
        try {
            val fresh = withContext(Dispatchers.IO) {
                runCatching { fetchOpenEr() }.getOrNull() ?: runCatching { fetchFrankfurter() }.getOrNull()
            } ?: return false
            _rates.value = fresh
            save(fresh)
            return true
        } finally {
            _loading.value = false
        }
    }

    private fun get(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "Quanta-Android")
        }
        try {
            if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchOpenEr(): Rates {
        val j = JSONObject(get("https://open.er-api.com/v6/latest/USD"))
        if (j.optString("result") != "success") error("bad result")
        val r = j.getJSONObject("rates")
        val map = HashMap<String, Double>()
        r.keys().forEach { k -> map[k] = r.getDouble(k) }
        return Rates(map, j.optLong("time_last_update_unix") * 1000, System.currentTimeMillis(), "ExchangeRate-API")
    }

    private fun fetchFrankfurter(): Rates {
        val j = JSONObject(get("https://api.frankfurter.dev/v1/latest?base=USD"))
        val r = j.getJSONObject("rates")
        val map = HashMap<String, Double>()
        map["USD"] = 1.0
        r.keys().forEach { k -> map[k] = r.getDouble(k) }
        val date = runCatching { java.time.LocalDate.parse(j.optString("date")).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli() }
            .getOrDefault(System.currentTimeMillis())
        return Rates(map, date, System.currentTimeMillis(), "Frankfurter (ECB)")
    }

    private fun save(r: Rates) {
        val obj = JSONObject()
        r.perUsd.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit()
            .putString("rates", obj.toString())
            .putLong("updatedAt", r.updatedAt)
            .putLong("fetchedAt", r.fetchedAt)
            .putString("source", r.source)
            .apply()
    }

    private fun loadCached(): Rates? {
        val s = prefs.getString("rates", null) ?: return null
        return runCatching {
            val o = JSONObject(s)
            val map = HashMap<String, Double>()
            o.keys().forEach { k -> map[k] = o.getDouble(k) }
            Rates(map, prefs.getLong("updatedAt", 0), prefs.getLong("fetchedAt", 0), prefs.getString("source", "") ?: "")
        }.getOrNull()
    }

    companion object {
        /** Flag emoji from an ISO currency code (first two letters are usually the country). */
        fun flag(code: String): String {
            val cc = when (code) {
                "EUR" -> "EU"; "XAF", "XOF" -> "CM"; "XCD" -> "AG"; "XPF" -> "PF"; "ANG" -> "CW"
                else -> code.take(2)
            }
            if (cc.length != 2 || !cc.all { it in 'A'..'Z' }) return "🏳"
            val a = Character.toChars(0x1F1E6 + (cc[0] - 'A'))
            val b = Character.toChars(0x1F1E6 + (cc[1] - 'A'))
            return String(a) + String(b)
        }

        fun name(code: String): String = NAMES[code] ?: code

        val SYMBOLS = mapOf(
            "INR" to "₹", "USD" to "$", "EUR" to "€", "GBP" to "£", "JPY" to "¥", "CNY" to "¥", "BDT" to "৳",
            "PKR" to "₨", "NPR" to "₨", "LKR" to "₨", "AED" to "د.إ", "SAR" to "﷼", "KRW" to "₩", "RUB" to "₽",
            "THB" to "฿", "TRY" to "₺", "PHP" to "₱", "VND" to "₫", "NGN" to "₦", "ILS" to "₪", "UAH" to "₴",
        )

        val NAMES = mapOf(
            "INR" to "Indian Rupee", "USD" to "US Dollar", "EUR" to "Euro", "GBP" to "British Pound",
            "BDT" to "Bangladeshi Taka", "AED" to "UAE Dirham", "SAR" to "Saudi Riyal", "QAR" to "Qatari Riyal",
            "KWD" to "Kuwaiti Dinar", "OMR" to "Omani Rial", "BHD" to "Bahraini Dinar", "JPY" to "Japanese Yen",
            "CNY" to "Chinese Yuan", "HKD" to "Hong Kong Dollar", "SGD" to "Singapore Dollar", "MYR" to "Malaysian Ringgit",
            "THB" to "Thai Baht", "IDR" to "Indonesian Rupiah", "PHP" to "Philippine Peso", "VND" to "Vietnamese Dong",
            "KRW" to "South Korean Won", "TWD" to "Taiwan Dollar", "AUD" to "Australian Dollar", "NZD" to "New Zealand Dollar",
            "CAD" to "Canadian Dollar", "MXN" to "Mexican Peso", "BRL" to "Brazilian Real", "ARS" to "Argentine Peso",
            "CLP" to "Chilean Peso", "COP" to "Colombian Peso", "PEN" to "Peruvian Sol", "CHF" to "Swiss Franc",
            "SEK" to "Swedish Krona", "NOK" to "Norwegian Krone", "DKK" to "Danish Krone", "PLN" to "Polish Złoty",
            "CZK" to "Czech Koruna", "HUF" to "Hungarian Forint", "RON" to "Romanian Leu", "BGN" to "Bulgarian Lev",
            "RUB" to "Russian Ruble", "UAH" to "Ukrainian Hryvnia", "TRY" to "Turkish Lira", "ILS" to "Israeli Shekel",
            "EGP" to "Egyptian Pound", "ZAR" to "South African Rand", "NGN" to "Nigerian Naira", "KES" to "Kenyan Shilling",
            "PKR" to "Pakistani Rupee", "NPR" to "Nepalese Rupee", "LKR" to "Sri Lankan Rupee", "BTN" to "Bhutanese Ngultrum",
            "MVR" to "Maldivian Rufiyaa", "AFN" to "Afghan Afghani", "MMK" to "Myanmar Kyat", "IRR" to "Iranian Rial",
            "IQD" to "Iraqi Dinar", "JOD" to "Jordanian Dinar", "LBP" to "Lebanese Pound", "MAD" to "Moroccan Dirham",
            "ISK" to "Icelandic Króna", "KZT" to "Kazakhstani Tenge", "UZS" to "Uzbekistani Som", "GHS" to "Ghanaian Cedi",
            "ETB" to "Ethiopian Birr", "TZS" to "Tanzanian Shilling", "UGX" to "Ugandan Shilling", "XAF" to "Central African Franc",
            "XOF" to "West African Franc", "FJD" to "Fijian Dollar", "MUR" to "Mauritian Rupee", "SCR" to "Seychellois Rupee",
        )
    }
}
