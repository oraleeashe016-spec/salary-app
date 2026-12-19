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
import ru.example.salary.data.SheetRepository
import ru.example.salary.data.SnapshotStore
import ru.example.salary.data.dailyEarnings
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class UiState(
    val link: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val updatedAt: String? = null,
    val employees: List<Employee> = emptyList(),
    val selected: Employee? = null,
    val earnings: List<DayEarning> = emptyList(),
    val autoUpdate: Boolean = false,
    val intervalHours: Int = 3,
    val notifyNewData: Boolean = true,
)

fun Double.rub(): String = String.format(Locale.forLanguageTag("ru-RU"), "%,.0f ₽", this)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = AppSettings(app)
    private val snapshots = SnapshotStore(app)

    private val _state = MutableStateFlow(
        UiState(
            link = settings.sheetLink,
            autoUpdate = settings.autoUpdate,
            intervalHours = settings.intervalHours,
            notifyNewData = settings.notifyNewData,
        )
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        // При каждом запуске таблица загружается по сохранённой ссылке.
        if (settings.sheetLink.isNotBlank()) refresh()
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

    fun refresh() {
        if (SheetRepository.exportUrl(settings.sheetLink) == null) {
            _state.update { it.copy(error = "Это не похоже на ссылку Google-таблицы") }
            return
        }
        _state.update { it.copy(loading = true, error = null) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { DataUpdater.fetch(getApplication()) } }
            result.onSuccess { fetched ->
                // Выбранный сотрудник: из текущего экрана или из сохранённого при прошлом запуске.
                val savedName = _state.value.selected?.name ?: settings.selectedEmployee
                val selected = savedName?.let { name -> fetched.employees.find { it.name == name } }
                settings.selectedEmployee = selected?.name

                _state.update {
                    it.copy(
                        loading = false,
                        employees = fetched.employees,
                        updatedAt = LocalTime.now().format(TIME_FMT),
                        selected = selected,
                        earnings = selected?.let { e -> dailyEarnings(snapshots.history(e.name)) }
                            ?: emptyList(),
                    )
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Не удалось загрузить таблицу")
                }
            }
        }
    }

    fun select(employee: Employee) {
        settings.selectedEmployee = employee.name
        _state.update {
            it.copy(selected = employee, earnings = dailyEarnings(snapshots.history(employee.name)))
        }
    }

    fun clearSelection() {
        settings.selectedEmployee = null
        _state.update { it.copy(selected = null, earnings = emptyList()) }
    }

    private companion object {
        val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
