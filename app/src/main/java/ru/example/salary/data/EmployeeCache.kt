package ru.example.salary.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CachedData(val employees: List<Employee>, val savedAt: Long)

/** Последние успешно загруженные данные: нужны для работы без сети и для виджета. */
object EmployeeCache {
    private const val PREFS = "employee_cache"
    private const val KEY = "data"

    fun save(context: Context, employees: List<Employee>) {
        val list = JSONArray()
        employees.forEach { e ->
            val premiums = JSONArray()
            e.premiums.forEach { p ->
                premiums.put(JSONObject().put("n", p.name).put("a", p.amount))
            }
            list.put(
                JSONObject()
                    .put("name", e.name)
                    .put("role", e.role)
                    .put("store", e.store)
                    .put("sched", e.scheduledHours)
                    .put("ts", e.timesheetHours)
                    .put("base", e.baseSalary)
                    .put("current", e.currentPay)
                    .put("forecast", e.forecastPay)
                    .put("premiums", premiums)
            )
        }
        val root = JSONObject()
            .put("savedAt", System.currentTimeMillis())
            .put("employees", list)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, root.toString()).apply()
    }

    fun load(context: Context): CachedData? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return null
        return try {
            val root = JSONObject(raw)
            val list = root.getJSONArray("employees")
            val employees = (0 until list.length()).map { i ->
                val o = list.getJSONObject(i)
                val premiumsJson = o.getJSONArray("premiums")
                Employee(
                    name = o.getString("name"),
                    role = o.getString("role"),
                    store = o.getString("store"),
                    scheduledHours = o.getDouble("sched"),
                    timesheetHours = o.getDouble("ts"),
                    baseSalary = o.getDouble("base"),
                    currentPay = o.getDouble("current"),
                    forecastPay = o.getDouble("forecast"),
                    premiums = (0 until premiumsJson.length()).map { j ->
                        val p = premiumsJson.getJSONObject(j)
                        PremiumItem(p.getString("n"), p.getDouble("a"))
                    },
                )
            }
            CachedData(employees, root.getLong("savedAt"))
        } catch (e: Exception) {
            null
        }
    }
}
