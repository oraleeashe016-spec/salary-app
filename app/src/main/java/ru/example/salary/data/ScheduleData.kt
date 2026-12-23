package ru.example.salary.data

import java.time.LocalDate
import java.time.YearMonth

/** Один день графика: код смены, часы и короткое пояснение для экрана. */
data class ScheduleDay(
    val date: LocalDate,
    val code: String,
    val hours: Double,
    val note: String,
)

/**
 * Разбор таблицы графика. На каждый месяц отдельная вкладка («Декабрь 2026»),
 * строки — сотрудники, колонки 1..31 — дни, в ячейках коды:
 * I, II, ПС — смены, В — выходной, ОТ — отпуск, остальное — не смена.
 * Время смен взято для раздела УСМ: I 09:00–19:00, II 12:00–21:00, ПС 09:00–21:00.
 */
object ScheduleParser {
    private val monthNames = listOf(
        "январь", "февраль", "март", "апрель", "май", "июнь",
        "июль", "август", "сентябрь", "октябрь", "ноябрь", "декабрь",
    )

    fun sheetName(month: YearMonth): String = "${monthNames[month.monthValue - 1]} ${month.year}"

    /**
     * Универсальный разбор: вкладку ищем по месяцу и году, строку сотрудника — по всем ячейкам,
     * колонки дней — по строке с номерами дней. Так работает и при сдвиге колонок между филиалами.
     */
    fun parse(
        sheets: List<XlsxSheet>,
        employee: String,
        month: YearMonth,
        shiftTimes: Map<String, Pair<String, String>> = mapOf(
            "I" to ("09:00" to "19:00"),
            "II" to ("12:00" to "21:00"),
            "ПС" to ("09:00" to "21:00"),
        ),
    ): List<ScheduleDay> {
        val sheet = findSheet(sheets, month) ?: return emptyList()
        val dayColumns = findDayColumns(sheet, month.lengthOfMonth())
        if (dayColumns.isEmpty()) return emptyList()
        val rowIndex = findEmployeeRow(sheet, employee, dayColumns.values) ?: return emptyList()
        val cells = sheet.rows[rowIndex].orEmpty()

        return dayColumns.toSortedMap().mapNotNull { (day, col) ->
            val raw = cells[col]?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            describe(month.atDay(day), raw, shiftTimes)
        }
    }

    /** Нормализация для сравнения: регистр, «ё», лишние пробелы. */
    private fun norm(s: String): String =
        s.lowercase().replace('ё', 'е').replace(Regex("\\s+"), " ").trim()

    private fun findSheet(sheets: List<XlsxSheet>, month: YearMonth): XlsxSheet? {
        val monthName = monthNames[month.monthValue - 1]
        val year = month.year.toString()
        val exactKey = norm(sheetName(month)).replace(" ", "")
        // 1. Точное совпадение «Месяц Год».
        sheets.firstOrNull { norm(it.title).replace(" ", "") == exactKey }?.let { return it }
        // 2. Название начинается с месяца и содержит год (например, «Октябрь 2026 +2 УСМ»).
        // Служебные вкладки с выходными, ответами формы и т. п. пропускаем.
        val service = listOf("выходн", "ответ", "форм", "витрин", "тренинг")
        return sheets.firstOrNull { sheet ->
            val t = norm(sheet.title)
            t.startsWith(monthName) && t.contains(year) && service.none { t.contains(it) }
        }
    }

    /** Строка с номерами дней (1..N) — по ней определяем колонку каждого дня. */
    private fun findDayColumns(sheet: XlsxSheet, days: Int): Map<Int, Int> {
        var best: Map<Int, Int> = emptyMap()
        for (cells in sheet.rows.values) {
            val map = HashMap<Int, Int>()
            for ((col, value) in cells) {
                val n = value.trim().replace(',', '.').toDoubleOrNull() ?: continue
                if (n == Math.floor(n) && n >= 1 && n <= days) map[n.toInt()] = col
            }
            if (map.size > best.size) best = map
        }
        return if (best.size >= minOf(days, 5)) best else emptyMap()
    }

    /** Строка сотрудника: полное совпадение ФИО или фамилия с именем, где бы она ни стояла в строке. */
    private fun findEmployeeRow(sheet: XlsxSheet, employee: String, dayCols: Collection<Int>): Int? {
        val target = norm(employee)
        val parts = target.split(" ")
        val surname = parts.firstOrNull().orEmpty()
        val first = parts.getOrNull(1).orEmpty()
        val candidates = sheet.rows.entries.sortedBy { it.key }.filter { (_, cells) ->
            cells.values.any { v ->
                val nv = norm(v)
                nv == target || (surname.length > 2 && first.isNotEmpty() &&
                    nv.startsWith(surname) && nv.contains(first))
            }
        }.map { it.key }
        // Предпочитаем строку, где есть отметки по дням.
        return candidates.firstOrNull { row ->
            val cells = sheet.rows[row].orEmpty()
            dayCols.any { !cells[it].isNullOrBlank() }
        } ?: candidates.firstOrNull()
    }

    private fun describe(
        date: LocalDate,
        raw: String,
        shiftTimes: Map<String, Pair<String, String>>,
    ): ScheduleDay {
        // Латинские и кириллические буквы из таблицы приводим к одному виду.
        val code = raw.uppercase().replace('C', 'С').replace('І', 'I')
        // На разных филиалах смена I пишется как «1С», а II как «2С»: считаем их так же, как I и II.
        val kind = when (code) {
            "1С" -> "I"
            "2С" -> "II"
            else -> code
        }
        return when (kind) {
            "I", "II", "ПС" -> {
                val (start, end) = shiftTimes[kind] ?: ("09:00" to "19:00")
                val startTime = runCatching { java.time.LocalTime.parse(start) }.getOrNull()
                val endTime = runCatching { java.time.LocalTime.parse(end) }.getOrNull()
                val minutes = if (startTime != null && endTime != null) {
                    java.time.Duration.between(startTime, endTime).toMinutes().let {
                        if (it <= 0) it + 24 * 60 else it
                    }
                } else 0L
                val hours = minutes / 60.0
                ScheduleDay(
                    date,
                    code,
                    hours,
                    if (minutes > 0) "$start – $end · ${if (minutes % 60 == 0L) "%.0f".format(hours) else "%.1f".format(hours)} ч"
                    else "Время смены не настроено",
                )
            }
            "В" -> ScheduleDay(date, code, 0.0, "Выходной")
            "ОТ" -> ScheduleDay(date, code, 0.0, "Отпуск")
            else -> ScheduleDay(date, code, 0.0, "Не смена · код «$code»")
        }
    }
}
