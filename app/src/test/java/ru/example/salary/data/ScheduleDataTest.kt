package ru.example.salary.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ScheduleDataTest {
    private val month = YearMonth.of(2026, 12)
    private val shifts = mapOf(
        "I" to ("10:00" to "19:00"),
        "II" to ("12:00" to "21:00"),
        "ПС" to ("09:00" to "20:00"),
    )

    @Test
    fun `finds employee and calculates configured shift duration`() {
        val rows = mutableMapOf<Int, Map<Int, String>>(
            1 to (1..31).associateWith { it.toString() },
            2 to mapOf(0 to "Иванов Иван", 1 to "1С", 2 to "II", 3 to "В"),
        )
        val result = ScheduleParser.parse(
            listOf(XlsxSheet("Декабрь 2026 УСМ", rows)),
            "Иванов Иван",
            month,
            shifts,
        )

        assertEquals(3, result.size)
        assertEquals(9.0, result[0].hours, 0.0)
        assertEquals("1С", result[0].code)
        assertEquals(9.0, result[1].hours, 0.0)
        assertEquals(LocalDate.of(2026, 12, 3), result[2].date)
    }

    @Test
    fun `service sheet with same month is ignored`() {
        val result = ScheduleParser.parse(
            listOf(XlsxSheet("Декабрь 2026 выходные", emptyMap())),
            "Иванов Иван",
            month,
            shifts,
        )
        assertTrue(result.isEmpty())
    }
}
