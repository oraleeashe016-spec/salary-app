package ru.example.salary

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.example.salary.data.AppSettings
import ru.example.salary.data.AutoUpdate
import ru.example.salary.data.DataUpdater
import ru.example.salary.data.DayEarning
import ru.example.salary.data.Employee
import ru.example.salary.data.EmployeeCache
import ru.example.salary.data.ScheduleCache
import ru.example.salary.data.ScheduleDay
import ru.example.salary.data.ScheduleParser
import ru.example.salary.data.SheetRepository
import ru.example.salary.data.SnapshotStore
import ru.example.salary.data.XlsxReader
import ru.example.salary.data.dailyEarnings
import ru.example.salary.data.dailyPremiums
import java.time.LocalDate
import java.time.YearMonth
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class UiState(
    val link: String = "",
    val scheduleLink: String = "",
    val schedule: List<ScheduleDay> = emptyList(),
    val nextSchedule: List<ScheduleDay> = emptyList(),
    val scheduleLoading: Boolean = false,
    /** Когда график загружен из таблицы (мс с 1970). */
    val scheduleTime: Long? = null,
    /** Причина, по которой график не загрузился; null — ошибок нет. */
    val scheduleError: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    /** Когда данные получены из таблицы (мс с 1970). */
    val dataTime: Long? = null,
    /** Показаны сохранённые данные, потому что обновить не удалось. */
    val offline: Boolean = false,
    val employees: List<Employee> = emptyList(),
    val selected: Employee? = null,
    val earnings: List<DayEarning> = emptyList(),
    val autoUpdate: Boolean = false,
    val intervalHours: Int = 3,
    val notifyNewData: Boolean = true,
    val shift1Start: String = "10:00",
    val shift1End: String = "19:00",
    val shift2Start: String = "12:00",
    val shift2End: String = "21:00",
    val shiftPsStart: String = "09:00",
    val shiftPsEnd: String = "20:00",
    val shiftTimesUpdatedAt: Long = 0L,
    val offlineMode: Boolean = true,
    /** 0 — системная, 1 — светлая, 2 — тёмная. */
    val themeMode: Int = 0,
    /** Цвета ARGB; 0 — по умолчанию. */
    val accentColor: Int = 0,
    val cardColor: Int = 0,
    val textColor: Int = 0,
    /** Непрозрачность заливки блоков, 20–100 %. */
    val cardAlpha: Int = 100,
)

fun Double.rub(): String = String.format(Locale.forLanguageTag("ru-RU"), "%,.0f ₽", this)

fun Long.formatTime(): String = Instant.ofEpochMilli(this)
    .atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("dd.MM HH:mm"))

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = AppSettings(app)
    private val snapshots = SnapshotStore(app)

    private val _state = MutableStateFlow(
        UiState(
            link = settings.sheetLink,
            scheduleLink = settings.scheduleLink,
            autoUpdate = settings.autoUpdate,
            intervalHours = settings.intervalHours,
            notifyNewData = settings.notifyNewData,
            shift1Start = settings.shift1Start,
            shift1End = settings.shift1End,
            shift2Start = settings.shift2Start,
            shift2End = settings.shift2End,
            shiftPsStart = settings.shiftPsStart,
            shiftPsEnd = settings.shiftPsEnd,
            shiftTimesUpdatedAt = settings.shiftTimesUpdatedAt,
            offlineMode = settings.offlineMode,
            themeMode = settings.themeMode,
            accentColor = settings.accentColor,
            cardColor = settings.cardColor,
            textColor = settings.textColor,
            cardAlpha = settings.cardAlpha,
        )
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        // Сразу показываем сохранённые данные, затем обновляем по сети.
        EmployeeCache.load(app)?.let { cached ->
            _state.update { it.copy(employees = cached.employees, dataTime = cached.savedAt) }
            restoreSelection(cached.employees)
        }
        if (settings.sheetLink.isNotBlank()) refresh()
    }

    private fun restoreSelection(employees: List<Employee>) {
        val key = settings.selectedEmployee ?: return
        val employee = employees.find { it.id == key }
            ?: employees.find { it.name == key }?.also { settings.selectedEmployee = it.id }
            ?: return
        _state.update {
            it.copy(selected = employee, earnings = dailyEarnings(snapshots.history(employee)))
        }
        restoreScheduleFromCache(employee)
    }

    /** Показывает последний сохранённый график, пока не получен свежий (или если сети нет). */
    private fun restoreScheduleFromCache(employee: Employee) {
        val cached = ScheduleCache.load(getApplication(), employee.id)
            ?: ScheduleCache.load(getApplication(), employee.name)
            ?: return
        val now = YearMonth.now(ZoneId.systemDefault())
        val current = cached.days.filter { YearMonth.from(it.date) == now }
        val next = cached.days.filter { YearMonth.from(it.date) == now.plusMonths(1) }
        if (current.isEmpty() && next.isEmpty()) return
        _state.update {
            if (it.schedule.isNotEmpty()) it
            else it.copy(schedule = current, nextSchedule = next, scheduleTime = cached.savedAt)
        }
    }

    /** Сохраняет ссылку на таблицу графика. Загрузка данных графика будет добавлена отдельно. */
    fun saveScheduleLink(link: String) {
        val clean = link.trim()
        settings.scheduleLink = clean
        _state.update { it.copy(scheduleLink = clean) }
        loadSchedule()
    }

    /** Загружает график выбранного сотрудника за текущий месяц. Без ссылки или сотрудника — пусто. */
    fun loadSchedule() {
        val current = _state.value
        val selectedEmployee = current.selected
        val name = selectedEmployee?.name
        val url = SheetRepository.exportUrl(current.scheduleLink)
        if (name == null || url == null) {
            _state.update {
                it.copy(
                    schedule = emptyList(),
                    nextSchedule = emptyList(),
                    scheduleError = if (current.scheduleLink.isBlank()) null
                    else "Это не похоже на ссылку Google-таблицы графика",
                )
            }
            return
        }
        _state.update { it.copy(scheduleLoading = true, scheduleError = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val sheets = XlsxReader.readVisibleSheets(SheetRepository.download(url), includeHidden = true)
                    val now = YearMonth.now(ZoneId.systemDefault())
                    val shiftTimes = mapOf(
                        "I" to (settings.shift1Start to settings.shift1End),
                        "II" to (settings.shift2Start to settings.shift2End),
                        "ПС" to (settings.shiftPsStart to settings.shiftPsEnd),
                    )
                    // Текущий месяц и следующий: следующий показывается свайпом в блоке «График».
                    ScheduleParser.parse(sheets, name, now, shiftTimes) to
                        ScheduleParser.parse(sheets, name, now.plusMonths(1), shiftTimes)
                }
            }
            result.onSuccess { (days, next) ->
                if (days.isNotEmpty()) selectedEmployee?.let {
                    ScheduleCache.save(getApplication(), it.id, days + next)
                }
                _state.update {
                    it.copy(
                        schedule = days,
                        nextSchedule = next,
                        scheduleLoading = false,
                        scheduleError = if (days.isEmpty()) "В графике не нашли ${name}" else null,
                        scheduleTime = if (days.isNotEmpty()) System.currentTimeMillis() else it.scheduleTime,
                    )
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(
                        scheduleLoading = false,
                        scheduleError = e.message ?: "Не удалось загрузить график",
                    )
                }
                selectedEmployee?.let(::restoreScheduleFromCache)
            }
        }
    }

    fun saveLinkAndRefresh(link: String) {
        val clean = link.trim()
        settings.sheetLink = clean
        _state.update { it.copy(link = clean) }
        refresh()
    }

    fun setAutoUpdate(enabled: Boolean) {
        settings.autoUpdate = enabled
        AutoUpdate.apply(getApplication(), settings)
        _state.update { it.copy(autoUpdate = enabled) }
    }

    fun setInterval(hours: Int) {
        settings.intervalHours = hours
        AutoUpdate.apply(getApplication(), settings)
        _state.update { it.copy(intervalHours = hours) }
    }

    fun setNotifyNewData(enabled: Boolean) {
        settings.notifyNewData = enabled
        _state.update { it.copy(notifyNewData = enabled) }
    }

    /** Сохраняет все интервалы смен и пересчитывает загруженный график. */
    fun setShiftTimes(
        shift1Start: String, shift1End: String,
        shift2Start: String, shift2End: String,
        shiftPsStart: String, shiftPsEnd: String,
    ) {
        val values = listOf(shift1Start, shift1End, shift2Start, shift2End, shiftPsStart, shiftPsEnd)
        if (values.any { runCatching { java.time.LocalTime.parse(it.trim()) }.isFailure }) return
        settings.shift1Start = shift1Start.trim()
        settings.shift1End = shift1End.trim()
        settings.shift2Start = shift2Start.trim()
        settings.shift2End = shift2End.trim()
        settings.shiftPsStart = shiftPsStart.trim()
        settings.shiftPsEnd = shiftPsEnd.trim()
        val savedAt = System.currentTimeMillis()
        settings.shiftTimesUpdatedAt = savedAt
        _state.update {
            it.copy(
                shift1Start = settings.shift1Start, shift1End = settings.shift1End,
                shift2Start = settings.shift2Start, shift2End = settings.shift2End,
                shiftPsStart = settings.shiftPsStart, shiftPsEnd = settings.shiftPsEnd,
                shiftTimesUpdatedAt = savedAt,
            )
        }
        loadSchedule()
    }

    fun resetShiftTimes() {
        setShiftTimes("10:00", "19:00", "12:00", "21:00", "09:00", "20:00")
    }

    fun setOfflineMode(enabled: Boolean) {
        settings.offlineMode = enabled
        _state.update { it.copy(offlineMode = enabled) }
    }

    fun setThemeMode(mode: Int) {
        settings.themeMode = mode
        _state.update { it.copy(themeMode = mode) }
    }

    fun setAccentColor(color: Int) {
        settings.accentColor = color
        _state.update { it.copy(accentColor = color) }
    }

    fun setCardColor(color: Int) {
        settings.cardColor = color
        _state.update { it.copy(cardColor = color) }
    }

    fun setTextColor(color: Int) {
        settings.textColor = color
        _state.update { it.copy(textColor = color) }
    }

    fun setCardAlpha(percent: Int) {
        val clean = percent.coerceIn(20, 100)
        settings.cardAlpha = clean
        _state.update { it.copy(cardAlpha = clean) }
    }

    fun resetAppearance() {
        setThemeMode(0)
        setAccentColor(0)
        setCardColor(0)
        setTextColor(0)
        setCardAlpha(100)
    }

    fun refresh() {
        if (SheetRepository.exportUrl(settings.sheetLink) == null) {
            _state.update { it.copy(error = "Это не похоже на ссылку Google-таблицы") }
            return
        }
        _state.update { it.copy(loading = true, error = null) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { DataUpdater.fetch(getApplication()) }
            }
            result.onSuccess { fetched ->
                // Выбранный сотрудник: с экрана или из сохранённого при прошлом запуске.
                val savedKey = _state.value.selected?.id ?: settings.selectedEmployee
                val selected = savedKey?.let { key ->
                    fetched.employees.find { it.id == key } ?: fetched.employees.find { it.name == key }
                }
                settings.selectedEmployee = selected?.id

                _state.update {
                    it.copy(
                        loading = false,
                        offline = false,
                        error = null,
                        employees = fetched.employees,
                        dataTime = System.currentTimeMillis(),
                        selected = selected,
                        earnings = selected?.let { e -> dailyEarnings(snapshots.history(e)) }
                            ?: emptyList(),
                    )
                }
            }.onFailure { e ->
                val cached = EmployeeCache.load(getApplication())
                if (settings.offlineMode && cached != null) {
                    _state.update {
                        it.copy(
                            loading = false,
                            offline = true,
                            error = null,
                            employees = cached.employees,
                            dataTime = cached.savedAt,
                        )
                    }
                    restoreSelection(cached.employees)
                } else {
                    _state.update {
                        it.copy(loading = false, error = e.message ?: "Не удалось загрузить таблицу")
                    }
                }
            }
        }
    }

    fun select(employee: Employee) {
        settings.selectedEmployee = employee.id
        _state.update {
            it.copy(selected = employee, earnings = dailyEarnings(snapshots.history(employee)))
        }
        SalaryWidget.updateAll(getApplication())
    }

    /** Премии по категориям за день выбранного сотрудника, либо null, если снимка нет. */
    fun dayPremiums(date: LocalDate): Map<String, Double>? {
        val employee = _state.value.selected ?: return null
        return dailyPremiums(snapshots.premiumHistory(employee), date)
    }

    fun clearSelection() {
        settings.selectedEmployee = null
        _state.update { it.copy(selected = null, earnings = emptyList()) }
        SalaryWidget.updateAll(getApplication())
    }
}
