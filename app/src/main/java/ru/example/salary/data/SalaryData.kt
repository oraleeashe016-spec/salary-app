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
) {
    /** Стабильный ключ внутри таблицы: одних ФИО недостаточно из-за возможных тёзок. */
    val id: String get() = "$store\u001F$name"
}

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
    private val pathIdRegex = Regex("/spreadsheets/(?:u/\\d+/)?d/([A-Za-z0-9_-]+)")
    private val queryIdRegex = Regex("[?&]id=([A-Za-z0-9_-]+)")
    private val rawIdRegex = Regex("^[A-Za-z0-9_-]{20,}$")

    /**
     * Поддерживает полную ссылку Google Sheets, ссылку Drive с параметром id
     * и отдельно скопированный ID таблицы.
     */
    fun exportUrl(link: String): String? {
        val clean = link.trim().trim('"', '\'')
        val id = pathIdRegex.find(clean)?.groupValues?.get(1)
            ?: queryIdRegex.find(clean)?.groupValues?.get(1)
            ?: clean.takeIf { rawIdRegex.matches(it) }
            ?: return null
        return "https://docs.google.com/spreadsheets/d/$id/export?format=xlsx"
    }

    fun download(url: String): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 30_000
            conn.readTimeout = 180_000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) SalaryApp/1.0")
            conn.setRequestProperty("Accept", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,*/*")
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Google ответил кодом $code. Проверьте доступ к таблице.")
            }
            val maxBytes = 40L * 1024 * 1024
            val declared = conn.contentLengthLong
            if (declared > maxBytes) {
                throw IllegalStateException("Файл таблицы больше 40 МБ. Уменьшите размер таблицы.")
            }
            val out = java.io.ByteArrayOutputStream()
            conn.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > maxBytes) {
                        throw IllegalStateException("Файл таблицы больше 40 МБ. Уменьшите размер таблицы.")
                    }
                    out.write(buffer, 0, count)
                }
            }
            val bytes = out.toByteArray()
            if (bytes.size < 2 || bytes[0] != 'P'.code.toByte() || bytes[1] != 'K'.code.toByte()) {
                throw IllegalStateException(
                    "Google не отдал файл таблицы. Проверьте доступ «Все, у кого есть ссылка, — читатель» и правильность ссылки."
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
            val days = root.optJSONObject(e.id) ?: JSONObject().also { migrated ->
                root.optJSONObject(e.name)?.let { legacy ->
                    legacy.keys().forEach { day -> migrated.put(day, legacy.get(day)) }
                    root.remove(e.name)
                }
                root.put(e.id, migrated)
            }
            // Таблица публикует заработок за прошедший день: снимок, загруженный 24-го,
            // относится к 23-му. Удаляем ранее сохранённую запись с датой загрузки,
            // чтобы после исправления не оставались две записи за один период.
            days.remove(date.plusDays(1).toString())
            days.put(date.toString(), e.currentPay)

            val premiumDays = premiumRoot.optJSONObject(e.id) ?: JSONObject().also { migrated ->
                premiumRoot.optJSONObject(e.name)?.let { legacy ->
                    legacy.keys().forEach { day -> migrated.put(day, legacy.get(day)) }
                    premiumRoot.remove(e.name)
                }
                premiumRoot.put(e.id, migrated)
            }
            premiumDays.remove(date.plusDays(1).toString())
            val categories = JSONObject()
            e.premiums.forEach { categories.put(it.name, it.amount) }
            premiumDays.put(date.toString(), categories)
        }
        prefs.edit().putString(KEY, root.toString()).apply()
        premiumPrefs.edit().putString(KEY, premiumRoot.toString()).apply()
    }

    /** Премии сотрудника; старый кэш по ФИО остаётся доступен после обновления приложения. */
    fun premiumHistory(employee: Employee): Map<LocalDate, Map<String, Double>> {
        val current = premiumHistory(employee.id)
        return if (current.isNotEmpty()) current else premiumHistory(employee.name)
    }

    private fun premiumHistory(key: String): Map<LocalDate, Map<String, Double>> {
        val days = loadPremiums().optJSONObject(key) ?: return emptyMap()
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

    /** Снимки сотрудника; поддерживается миграция старого кэша, где ключом было только ФИО. */
    fun history(employee: Employee): Map<LocalDate, Double> {
        val current = history(employee.id)
        return if (current.isNotEmpty()) current else history(employee.name)
    }

    private fun history(key: String): Map<LocalDate, Double> {
        val days = load().optJSONObject(key) ?: return emptyMap()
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
