package ru.example.salary.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SalaryDataTest {
    @Test
    fun `employees with same name in different stores have different ids`() {
        val sheets = listOf(
            sheet("Ростов УСМ", "Иванов Иван", 100.0),
            sheet("Ростов Юг", "Иванов Иван", 250.0),
        )

        val employees = SalaryParser.parse(sheets)

        assertEquals(2, employees.size)
        assertNotEquals(employees[0].id, employees[1].id)
        assertEquals(listOf(100.0, 250.0), employees.map { it.currentPay })
    }

    @Test
    fun `daily earnings use previous snapshot from same month`() {
        val history = mapOf(
            LocalDate.of(2026, 11, 30) to 900.0,
            LocalDate.of(2026, 12, 1) to 100.0,
            LocalDate.of(2026, 12, 2) to 175.0,
        )

        val result = dailyEarnings(history).associate { it.date to it.amount }

        assertEquals(100.0, result[LocalDate.of(2026, 12, 1)])
        assertEquals(75.0, result[LocalDate.of(2026, 12, 2)])
    }

    @Test
    fun `first snapshot outside first day has no invented daily earning`() {
        val day = LocalDate.of(2026, 12, 10)
        val result = dailyEarnings(mapOf(day to 500.0)).single()
        assertNull(result.amount)
    }

    @Test
    fun `daily premiums subtract previous category values`() {
        val first = LocalDate.of(2026, 12, 1)
        val second = first.plusDays(1)
        val history = mapOf(
            first to mapOf("Премия А" to 100.0, "Фикс" to 50.0),
            second to mapOf("Премия А" to 140.0),
        )

        assertEquals(
            mapOf("Премия А" to 40.0),
            dailyPremiums(history, second),
        )
    }

    private fun sheet(store: String, name: String, pay: Double) = XlsxSheet(
        title = store,
        rows = mapOf(
            3 to mapOf(5 to "Премия А"),
            4 to mapOf(0 to name, 1 to "Продавец", 7 to pay.toString(), 8 to pay.toString()),
        ),
    )
}
