package ru.example.salary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.example.salary.data.DayEarning
import ru.example.salary.data.Employee
import java.time.format.DateTimeFormatter

private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

class MainActivity : androidx.activity.ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SalaryScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalaryScreen(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()

    Scaffold(topBar = { TopAppBar(title = { Text("Моя зарплата") }) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LinkField(
                link = state.link,
                loading = state.loading,
                onChange = vm::onLinkChange,
                onSave = vm::saveLinkAndRefresh,
            )

            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (state.loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            val selected = state.selected
            if (selected == null) {
                EmployeePicker(employees = state.employees, onPick = vm::select)
            } else {
                EmployeeDetails(
                    employee = selected,
                    earnings = state.earnings,
                    updatedAt = state.updatedAt,
                    onBack = vm::clearSelection,
                )
            }
        }
    }
}

@Composable
private fun LinkField(
    link: String,
    loading: Boolean,
    onChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    OutlinedTextField(
        value = link,
        onValueChange = onChange,
        label = { Text("Ссылка на Google-таблицу") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = onSave,
        enabled = !loading && link.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("Сохранить и обновить")
    }
}

@Composable
private fun ColumnScope.EmployeePicker(employees: List<Employee>, onPick: (Employee) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }

    if (employees.isEmpty()) {
        Text("Сотрудники появятся после загрузки таблицы.", style = MaterialTheme.typography.bodyMedium)
        return
    }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        label = { Text("Поиск сотрудника") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )

    val filtered = employees.filter { it.name.contains(query.trim(), ignoreCase = true) }
    LazyColumn(modifier = Modifier.weight(1f)) {
        items(filtered, key = { it.name }) { employee ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(employee) }
                    .padding(vertical = 10.dp),
            ) {
                Text(employee.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${employee.store} · ${employee.role}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun ColumnScope.EmployeeDetails(
    employee: Employee,
    earnings: List<DayEarning>,
    updatedAt: String?,
    onBack: () -> Unit,
) {
    Text(employee.name, style = MaterialTheme.typography.titleLarge)
    Text(
        "${employee.store} · ${employee.role}",
        style = MaterialTheme.typography.bodyMedium,
    )

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("С начала месяца", style = MaterialTheme.typography.labelLarge)
            Text(employee.currentPay.rub(), style = MaterialTheme.typography.headlineMedium)
            InfoRow("Прогноз на месяц", employee.forecastPay.rub())
            InfoRow("Оклад", employee.baseSalary.rub())
            InfoRow("Часы по графику", "%.0f".format(employee.scheduledHours))
            InfoRow("Часы по табелю", "%.0f".format(employee.timesheetHours))
            updatedAt?.let { InfoRow("Таблица загружена", it) }
        }
    }

    Text("По дням", style = MaterialTheme.typography.titleMedium)
    if (earnings.isEmpty()) {
        Text(
            "Заработок по дням появится, когда приложение откроется во второй раз.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    LazyColumn(modifier = Modifier.weight(1f)) {
        items(earnings, key = { it.date.toString() }) { day ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(day.date.format(DATE_FMT), style = MaterialTheme.typography.bodyLarge)
                    day.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
                Text(
                    day.amount?.rub() ?: "—",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            HorizontalDivider()
        }
    }

    TextButton(onClick = onBack) {
        Text("Выбрать другого сотрудника")
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
