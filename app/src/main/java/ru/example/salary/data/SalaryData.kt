package ru.example.salary.data

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.TreeMap

data class Employee(
    val name: String,
    val role: String,
    val store: String,
    val scheduledHours: Double,
    val timesheetHours: Double,
    val baseSalary: Double,
    /** «Текущая ЗП» — заработок с начала месяца на момент загрузки таблицы. */
    val currentPay: Double,
    /** «Прогноз ЗП» — прогноз на конец месяца. */
    val forecastPay: Double,
    /** Премии по колонкам таблицы (F..W), ненулевые. */
    val premiums: List<PremiumItem> = emptyList(),
)

data class PremiumItem(val name: String, val amount: Double)

data class DayEarning(val date: LocalDate, val amount: Double?, val note: String?)

object SalaryParser {
    // Номера колонок (с нуля): A=0, B=1, C=2, D=3, E=4, H=7, I=8
    private const val COL_NAME = 0
    private const val COL_ROLE = 1
    private const val COL_SCHEDULED = 2
    private const val COL_TIMESHEET = 3
    private const val COL_BASE = 4
    private const val COL_CURRENT = 7
    private const val COL_FORECAST = 8

    /** На каждом листе магазина сотрудники стоят со строки 4 до строки с маркером «▼▼▼». */
    fun parse(sheets: List<XlsxSheet>): List<Employee> {
        val result = mutableListOf<Employee>()
        for (sheet in sheets) {
            val store = sheet.title.removePrefix("Ростов").trim()
            // Заголовки премий в строке 3, колонки F..W.
            val premiumHeaders = (sheet.rows[3] ?: emptyMap()).filter { (col, name) ->
                col in 5..22 && (name.startsWith("Премия") || name.startsWith("Фикс"))
            }.toSortedMap()
            for (row in 4..200) {
                val cells = sheet.rows[row] ?: continue
                val name = cells[COL_NAME]?.trim().orEmpty()
                if (name.startsWith("▼")) break
                if (name.isEmpty()) continue
                val current = cells[COL_CURRENT]?.toDoubleOrNull() ?: continue
                result += Employee(
                    name = name,
                    role = cells[COL_ROLE].orEmpty(),
                    store = store,
                    scheduledHours = cells[COL_SCHEDULED]?.toDoubleOrNull() ?: 0.0,
                    timesheetHours = cells[COL_TIMESHEET]?.toDoubleOrNull() ?: 0.0,
                    baseSalary = cells[COL_BASE]?.toDoubleOrNull() ?: 0.0,
                    currentPay = current,
                    forecastPay = cells[COL_FORECAST]?.toDoubleOrNull() ?: 0.0,
                    premiums = premiumHeaders.map { (col, title) ->
                        PremiumItem(title, cells[col]?.toDoubleOrNull() ?: 0.0)
                    }.filter { it.amount != 0.0 },
                )
            }
        }
        return result
    }
}

object SheetRepository {
    private val idRegex = Regex("/spreadsheets/d/([A-Za-z0-9_-]+)")

    /** Ссылка вида .../spreadsheets/d/ID/edit?... -> ссылка на экспорт всей книги в xlsx. */
    fun exportUrl(link: String): String? {
        val id = idRegex.find(link.trim())?.groupValues?.get(1) ?: return null
        return "https://docs.google.com/spreadsheets/d/$id/export?format=xlsx"
    }

    fun download(url: String): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 30_000
            // Вся книга экспортируется целиком и может грузиться долго.
            conn.readTimeout = 180_000
            conn.instanceFollowRedirects = true
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Сервер ответил кодом $code. Проверьте ссылку.")
            }
            val bytes = conn.inputStream.use { it.readBytes() }
            // xlsx — это zip, он начинается с букв «PK». Если пришла HTML-страница, доступа нет.
            if (bytes.size < 2 || bytes[0] != 'P'.code.toByte() || bytes[1] != 'K'.code.toByte()) {
                throw IllegalStateException(
                    "Таблица не открылась. Откройте доступ: «Все, у кого есть ссылка, — читатель»."
                )
            }
            return bytes
        } finally {
            conn.disconnect()
        }
    }
}

/**
 * Снимки «Текущей ЗП» по дням, хранятся на телефоне.
 * Структура: { "Имя Фамилия": { "2026-12-18": 39322.5, ... }, ... }
 */
class SnapshotStore(context: Context) {
    private val prefs = context.getSharedPreferences("salary_snapshots", Context.MODE_PRIVATE)
    private val premiumPrefs = context.getSharedPreferences("premium_snapshots", Context.MODE_PRIVATE)

    fun save(date: LocalDate, employees: List<Employee>) {
        val root = load()
        val premiumRoot = loadPremiums()
        for (e in employees) {
            val days = root.optJSONObject(e.name) ?: JSONObject().also { root.put(e.name, it) }
            days.put(date.toString(), e.currentPay)

            val premiumDays = premiumRoot.optJSONObject(e.name) ?: JSONObject().also { premiumRoot.put(e.name, it) }
            val categories = JSONObject()
            e.premiums.forEach { categories.put(it.name, it.amount) }
            premiumDays.put(date.toString(), categories)
        }
        prefs.edit().putString(KEY, root.toString()).apply()
        premiumPrefs.edit().putString(KEY, premiumRoot.toString()).apply()
    }

    /** Премии по категориям за каждый сохранённый день. */
    fun premiumHistory(name: String): Map<LocalDate, Map<String, Double>> {
        val days = loadPremiums().optJSONObject(name) ?: return emptyMap()
        val out = TreeMap<LocalDate, Map<String, Double>>()
        days.keys().forEach { key ->
            val categories = days.getJSONObject(key)
            out[LocalDate.parse(key)] = categories.keys().asSequence()
                .associateWith { categories.getDouble(it) }
        }
        return out
    }

    private fun loadPremiums(): JSONObject = try {
        JSONObject(premiumPrefs.getString(KEY, "{}") ?: "{}")
    } catch (e: Exception) {
        JSONObject()
    }

    /** Снимки сотрудника, отсортированные по дате. */
    fun history(name: String): Map<LocalDate, Double> {
        val days = load().optJSONObject(name) ?: return emptyMap()
        val out = TreeMap<LocalDate, Double>()
        days.keys().forEach { key -> out[LocalDate.parse(key)] = days.getDouble(key) }
        return out
    }

    private fun load(): JSONObject = try {
        JSONObject(prefs.getString(KEY, "{}") ?: "{}")
    } catch (e: Exception) {
        JSONObject()
    }

    private companion object {
        const val KEY = "data"
    }
}

/**
 * Заработок за день = снимок за этот день минус снимок за предыдущий день.
 * В первый день месяца «Текущая ЗП» начинается с нуля, поэтому заработок равен самому снимку.
 */
fun dailyEarnings(history: Map<LocalDate, Double>): List<DayEarning> {
    val dates = history.keys.sortedWith(Comparator { a, b -> a.compareTo(b) })
    val fmt = DateTimeFormatter.ofPattern("dd.MM")
    val out = ArrayList<DayEarning>()
    for (d in dates) {
        val value = history.getValue(d)
        val prev = dates.lastOrNull { it.isBefore(d) && it.month == d.month && it.year == d.year }
        when {
            prev != null -> {
                val note = if (prev.plusDays(1) == d) null else "за период с ${prev.format(fmt)}"
                out += DayEarning(d, value - history.getValue(prev), note)
            }
            d.dayOfMonth == 1 -> out += DayEarning(d, value, null)
            else -> out += DayEarning(d, null, "нет снимка за предыдущий день")
        }
    }
    return out.asReversed()
}

/**
 * Премии по категориям за день: снимок дня минус снимок предыдущего дня того же месяца.
 * В первый день месяца значения берутся как есть. Если снимка нет, возвращает null.
 */
fun dailyPremiums(history: Map<LocalDate, Map<String, Double>>, day: LocalDate): Map<String, Double>? {
    val value = history[day] ?: return null
    val prev = history.keys.lastOrNull { it.isBefore(day) && it.month == day.month && it.year == day.year }
    if (prev == null) return if (day.dayOfMonth == 1) value else null
    val before = history.getValue(prev)
    return value.mapValues { (name, amount) -> amount - (before[name] ?: 0.0) }
}
