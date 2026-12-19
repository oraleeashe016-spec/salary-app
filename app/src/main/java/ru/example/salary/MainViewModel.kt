package ru.example.salary

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.example.salary.data.DayEarning
import ru.example.salary.data.Employee
import ru.example.salary.data.SalaryParser
import ru.example.salary.data.SheetRepository
import ru.example.salary.data.SnapshotStore
import ru.example.salary.data.XlsxReader
import ru.example.salary.data.dailyEarnings
import java.time.LocalDate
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
)

fun Double.rub(): String = String.format(Locale.forLanguageTag("ru-RU"), "%,.0f ₽", this)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val snapshots = SnapshotStore(app)

    private val _state = MutableStateFlow(UiState(link = prefs.getString(KEY_LINK, "") ?: ""))
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        // При каждом запуске таблица загружается по сохранённой ссылке.
        if (_state.value.link.isNotBlank()) refresh()
    }

    fun onLinkChange(value: String) = _state.update { it.copy(link = value) }

    fun saveLinkAndRefresh() {
        prefs.edit().putString(KEY_LINK, _state.value.link.trim()).apply()
        refresh()
    }

    fun refresh() {
        val url = SheetRepository.exportUrl(_state.value.link)
        if (url == null) {
            _state.update { it.copy(error = "Это не похоже на ссылку Google-таблицы") }
            return
        }
        _state.update { it.copy(loading = true, error = null) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val employees = SalaryParser.parse(
                        XlsxReader.readVisibleSheets(SheetRepository.download(url))
                    )
                    // Снимок за сегодня: при повторном открытии перезаписывается актуальным значением.
                    snapshots.save(LocalDate.now(), employees)
                    employees
                }
            }
            result.onSuccess { employees ->
                _state.update { s ->
                    val selected = s.selected?.let { old -> employees.find { it.name == old.name } }
                    s.copy(
                        loading = false,
                        employees = employees,
                        updatedAt = LocalTime.now().format(TIME_FMT),
                        selected = selected,
                        earnings = selected?.let { dailyEarnings(snapshots.history(it.name)) }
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

    fun select(employee: Employee) = _state.update {
        it.copy(selected = employee, earnings = dailyEarnings(snapshots.history(employee.name)))
    }

    fun clearSelection() = _state.update { it.copy(selected = null, earnings = emptyList()) }

    private companion object {
        const val KEY_LINK = "sheet_link"
        val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
