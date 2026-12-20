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

    fun parse(sheets: List<XlsxSheet>, employee: String, month: YearMonth): List<ScheduleDay> {
        val key = sheetName(month).lowercase().replace(" ", "")
        val sheet = sheets.firstOrNull { it.title.lowercase().replace(" ", "") == key }
            ?: return emptyList()
        val fullName = employee.trim().lowercase()
        val surname = fullName.substringBefore(" ")
        val row = sheet.rows.values.firstOrNull { cells ->
            val name = cells[0]?.trim()?.lowercase().orEmpty()
            name.isNotEmpty() && (name == fullName || (surname.length > 2 && name.startsWith(surname)))
        } ?: return emptyList()

        return (1..month.lengthOfMonth()).mapNotNull { day ->
            val raw = row[day]?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            describe(month.atDay(day), raw)
        }
    }

    private fun describe(date: LocalDate, raw: String): ScheduleDay {
        // Латинские и кириллические буквы из таблицы приводим к одному виду.
        val code = raw.uppercase().replace('C', 'С').replace('І', 'I')
        return when (code) {
            "I" -> ScheduleDay(date, code, 10.0, "09:00 – 19:00 · 10 ч")
            "II" -> ScheduleDay(date, code, 9.0, "12:00 – 21:00 · 9 ч")
            "ПС" -> ScheduleDay(date, code, 12.0, "09:00 – 21:00 · 12 ч")
            "В" -> ScheduleDay(date, code, 0.0, "Выходной")
            "ОТ" -> ScheduleDay(date, code, 0.0, "Отпуск")
            else -> ScheduleDay(date, code, 0.0, "Не смена · код «$code»")
        }
    }
}
