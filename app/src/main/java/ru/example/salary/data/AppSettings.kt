package ru.example.salary.data

import android.content.Context
import org.json.JSONObject

/** Настройки приложения, хранятся на телефоне. */
class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    init {
        // Migrate the previous built-in 09:00–19:00 first-shift default.
        // Do not touch user-customized settings or values already saved in the new settings screen.
        if (prefs.getLong(K_SHIFT_TIMES_UPDATED, 0L) == 0L &&
            prefs.getString(K_SHIFT1_START, null) == "09:00" &&
            prefs.getString(K_SHIFT1_END, null) == "19:00"
        ) {
            prefs.edit().putString(K_SHIFT1_START, "10:00").apply()
        }
        // После выхода Midnight Glass один раз включаем выбранный пользователем стиль,
        // сбрасывая прежний ручной акцент на системный голубой темы. Дальше настройка не трогается.
        if (!prefs.getBoolean(K_MIDNIGHT_V1_APPLIED, false)) {
            prefs.edit()
                .putInt(K_THEME, 3)
                .putInt(K_ACCENT, 0)
                .putBoolean(K_MIDNIGHT_V1_APPLIED, true)
                .apply()
        }
    }

    var sheetLink: String
        get() = prefs.getString(K_LINK, "") ?: ""
        set(value) = prefs.edit().putString(K_LINK, value).apply()

    /** Ссылка на таблицу графика (смены и часы по дням). Хранится только на телефоне. */
    var scheduleLink: String
        get() = prefs.getString(K_SCHEDULE, "") ?: ""
        set(value) = prefs.edit().putString(K_SCHEDULE, value).apply()

    /** Ключ «магазин + ФИО» выбранного сотрудника. Старые значения по ФИО мигрируют при загрузке. */
    var selectedEmployee: String?
        get() = prefs.getString(K_SELECTED, null)
        set(value) = prefs.edit().putString(K_SELECTED, value).apply()

    var autoUpdate: Boolean
        get() = prefs.getBoolean(K_AUTO, false)
        set(value) = prefs.edit().putBoolean(K_AUTO, value).apply()

    /** Интервал автообновления в часах. */
    var intervalHours: Int
        get() = prefs.getInt(K_INTERVAL, 3)
        set(value) = prefs.edit().putInt(K_INTERVAL, value).apply()

    /** Время начала и окончания смен. Формат HH:mm. */
    var shift1Start: String
        get() = prefs.getString(K_SHIFT1_START, "10:00") ?: "10:00"
        set(value) = prefs.edit().putString(K_SHIFT1_START, value).apply()
    var shift1End: String
        get() = prefs.getString(K_SHIFT1_END, "19:00") ?: "19:00"
        set(value) = prefs.edit().putString(K_SHIFT1_END, value).apply()

    var shift2Start: String
        get() = prefs.getString(K_SHIFT2_START, "12:00") ?: "12:00"
        set(value) = prefs.edit().putString(K_SHIFT2_START, value).apply()
    var shift2End: String
        get() = prefs.getString(K_SHIFT2_END, "21:00") ?: "21:00"
        set(value) = prefs.edit().putString(K_SHIFT2_END, value).apply()

    var shiftPsStart: String
        get() = prefs.getString(K_SHIFT_PS_START, "09:00") ?: "09:00"
        set(value) = prefs.edit().putString(K_SHIFT_PS_START, value).apply()
    var shiftPsEnd: String
        get() = prefs.getString(K_SHIFT_PS_END, "20:00") ?: "20:00"
        set(value) = prefs.edit().putString(K_SHIFT_PS_END, value).apply()

    /** Время последнего сохранения настроек смен. */
    var shiftTimesUpdatedAt: Long
        get() = prefs.getLong(K_SHIFT_TIMES_UPDATED, 0L)
        set(value) = prefs.edit().putLong(K_SHIFT_TIMES_UPDATED, value).apply()

    var notifyNewData: Boolean
        get() = prefs.getBoolean(K_NOTIFY, true)
        set(value) = prefs.edit().putBoolean(K_NOTIFY, value).apply()

    /** Показывать сохранённые данные, если нет интернета. */
    var offlineMode: Boolean
        get() = prefs.getBoolean(K_OFFLINE, true)
        set(value) = prefs.edit().putBoolean(K_OFFLINE, value).apply()

    /** Тема: 0 — Glass, 1 — светлая, 2 — тёмная, 3 — Midnight (тёмное стекло). */
    var themeMode: Int
        get() = prefs.getInt(K_THEME, 0)
        set(value) = prefs.edit().putInt(K_THEME, value).apply()

    /** Цвет акцента (ARGB). 0 — цвет по умолчанию. */
    var accentColor: Int
        get() = prefs.getInt(K_ACCENT, 0)
        set(value) = prefs.edit().putInt(K_ACCENT, value).apply()

    /** Цвет внутренней заливки блоков (ARGB). 0 — по умолчанию. */
    var cardColor: Int
        get() = prefs.getInt(K_CARD, 0)
        set(value) = prefs.edit().putInt(K_CARD, value).apply()

    /** Цвет текста (ARGB). 0 — по умолчанию. */
    var textColor: Int
        get() = prefs.getInt(K_TEXT, 0)
        set(value) = prefs.edit().putInt(K_TEXT, value).apply()

    /** Непрозрачность заливки блоков в процентах: 20–100, 100 — полностью непрозрачная. */
    var cardAlpha: Int
        get() = prefs.getInt(K_CARD_ALPHA, 100)
        set(value) = prefs.edit().putInt(K_CARD_ALPHA, value).apply()

    /** Последние значения по ключу «магазин + ФИО»; старые ключи по ФИО читаются один раз после обновления. */
    var lastValues: Map<String, Double>
        get() {
            val obj = try {
                JSONObject(prefs.getString(K_LAST, "{}") ?: "{}")
            } catch (e: Exception) {
                JSONObject()
            }
            return obj.keys().asSequence().associateWith { obj.getDouble(it) }
        }
        set(value) {
            val obj = JSONObject()
            value.forEach { (name, pay) -> obj.put(name, pay) }
            prefs.edit().putString(K_LAST, obj.toString()).apply()
        }

    private companion object {
        const val K_LINK = "sheet_link"
        const val K_SCHEDULE = "schedule_link"
        const val K_SELECTED = "selected_employee"
        const val K_AUTO = "auto_update"
        const val K_INTERVAL = "interval_hours"
        const val K_NOTIFY = "notify_new_data"
        const val K_SHIFT1_START = "shift_1_start"
        const val K_SHIFT1_END = "shift_1_end"
        const val K_SHIFT2_START = "shift_2_start"
        const val K_SHIFT2_END = "shift_2_end"
        const val K_SHIFT_PS_START = "shift_ps_start"
        const val K_SHIFT_PS_END = "shift_ps_end"
        const val K_SHIFT_TIMES_UPDATED = "shift_times_updated"
        const val K_LAST = "last_values"
        const val K_OFFLINE = "offline_mode"
        const val K_THEME = "theme_mode"
        const val K_MIDNIGHT_V1_APPLIED = "midnight_theme_v1_applied"
        const val K_ACCENT = "accent_color"
        const val K_CARD = "card_color"
        const val K_TEXT = "text_color"
        const val K_CARD_ALPHA = "card_alpha"
    }
}
