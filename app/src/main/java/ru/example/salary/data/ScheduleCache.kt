package ru.example.salary.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Последний успешно загруженный график сотрудника: показывается, пока таблица недоступна. */
data class CachedSchedule(val days: List<ScheduleDay>, val savedAt: Long)

object ScheduleCache {
    private const val PREFS = "schedule_cache"
    private const val KEY = "data"

    /** Сохраняет дни текущего и следующего месяца; ключ включает магазин и ФИО сотрудника. */
    fun save(context: Context, employee: String, days: List<ScheduleDay>) {
        val arr = JSONArray()
        days.forEach {
            arr.put(
                JSONObject()
                    .put("d", it.date.toString())
                    .put("c", it.code)
                    .put("h", it.hours)
                    .put("n", it.note),
            )
        }
        val root = JSONObject()
            .put("employee", employee)
            .put("savedAt", System.currentTimeMillis())
            .put("days", arr)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, root.toString()).apply()
    }

    /** Сохранённый график или null, если его нет или он другого сотрудника. Поддерживается старый ключ по ФИО. */
    fun load(context: Context, employee: String): CachedSchedule? = try {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        if (raw == null) {
            null
        } else {
            val root = JSONObject(raw)
            if (root.optString("employee") != employee) {
                null
            } else {
                val arr = root.getJSONArray("days")
                val days = (0 until arr.length()).map {
                    val o = arr.getJSONObject(it)
                    ScheduleDay(
                        date = LocalDate.parse(o.getString("d")),
                        code = o.getString("c"),
                        hours = o.getDouble("h"),
                        note = o.optString("n"),
                    )
                }
                CachedSchedule(days, root.optLong("savedAt"))
            }
        }
    } catch (e: Exception) {
        null
    }
}
