package ru.example.salary

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.List as ListIcon
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.example.salary.data.DayEarning
import ru.example.salary.data.Employee
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val INTERVALS = listOf(1, 3, 6, 12, 24)

private enum class Screen { MAIN, SETTINGS, PREMIUMS }

private const val SWIPE_THRESHOLD_PX = 120f

/** Свайп влево/вправо по экрану. Порог — 120 пикселей суммарного смещения. */
private fun Modifier.horizontalSwipe(onSwipeLeft: () -> Unit, onSwipeRight: () -> Unit): Modifier =
    this.pointerInput(onSwipeLeft, onSwipeRight) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                when {
                    total <= -SWIPE_THRESHOLD_PX -> onSwipeLeft()
                    total >= SWIPE_THRESHOLD_PX -> onSwipeRight()
                }
            },
            onDragCancel = { total = 0f },
            onHorizontalDrag = { _, dragAmount -> total += dragAmount },
        )
    }

private val OrangeLight = lightColorScheme(
    primary = Color(0xFFE65100),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBC9),
    onPrimaryContainer = Color(0xFF3A1200),
    secondary = Color(0xFF8D5A3B),
    secondaryContainer = Color(0xFFFFE3D1),
    tertiary = Color(0xFFB45309),
    background = Color(0xFFFFF8F4),
    surface = Color(0xFFFFF8F4),
    surfaceVariant = Color(0xFFF3E0D6),
)

private val OrangeDark = darkColorScheme(
    primary = Color(0xFFFFB68A),
    onPrimary = Color(0xFF5A1F00),
    primaryContainer = Color(0xFF7A3000),
    onPrimaryContainer = Color(0xFFFFDBC9),
    secondary = Color(0xFFE6BFA6),
    secondaryContainer = Color(0xFF5A3D2A),
    tertiary = Color(0xFFFFB74D),
    background = Color(0xFF1E1410),
    surface = Color(0xFF1E1410),
    surfaceVariant = Color(0xFF4A3A30),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = if (isSystemInDarkTheme()) OrangeDark else OrangeLight,
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SalaryScreen()
                }
            }
        }
    }
}

@Composable
fun SalaryScreen(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var screenName by rememberSaveable { mutableStateOf(Screen.MAIN.name) }
    val screen = Screen.valueOf(screenName)

    fun go(target: Screen) {
        screenName = target.name
    }

    // Без сохранённой ссылки сразу открываем настройки.
    LaunchedEffect(Unit) {
        if (state.link.isBlank()) go(Screen.SETTINGS)
    }

    // Кнопка «Назад» на настройках и премиях возвращает на главную, а не закрывает приложение.
    BackHandler(enabled = screen != Screen.MAIN) { go(Screen.MAIN) }

    when (screen) {
        Screen.MAIN -> MainScreen(
            state = state,
            vm = vm,
            onOpenPremiums = { go(Screen.PREMIUMS) },
            onOpenSettings = { go(Screen.SETTINGS) },
        )
        Screen.SETTINGS -> SettingsScreen(state = state, vm = vm, onBack = { go(Screen.MAIN) })
        Screen.PREMIUMS -> {
            val selected = state.selected
            if (selected != null) {
                PremiumScreen(employee = selected, onBack = { go(Screen.MAIN) })
            } else {
                MainScreen(
                    state = state,
                    vm = vm,
                    onOpenPremiums = {},
                    onOpenSettings = { go(Screen.SETTINGS) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen(
    state: UiState,
    vm: MainViewModel,
    onOpenPremiums: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("DNS Зарплата") },
                actions = {
                    if (state.selected != null) {
                        IconButton(onClick = onOpenPremiums) {
                            Icon(Icons.Filled.ListIcon, contentDescription = "Премии по категориям")
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Настройки")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxSize()
                // Свайп влево — премии выбранного сотрудника, вправо — настройки.
                .horizontalSwipe(
                    onSwipeLeft = { if (state.selected != null) onOpenPremiums() },
                    onSwipeRight = onOpenSettings,
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            val dataTime = state.dataTime
            if (state.offline && dataTime != null) {
                Text(
                    "Нет сети. Показаны данные от ${dataTime.formatTime()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            val selected = state.selected
            if (selected == null) {
                EmployeePicker(employees = state.employees, onPick = vm::select)
            } else {
                EmployeeDetails(
                    employee = selected,
                    earnings = state.earnings,
                    dataTime = state.dataTime,
                    onBack = vm::clearSelection,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(state: UiState, vm: MainViewModel, onBack: () -> Unit) {
    var draftLink by rememberSaveable { mutableStateOf(state.link) }
    val context = LocalContext.current

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.setNotifyNewData(granted)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // Свайп вправо — назад на главную.
                .horizontalSwipe(onSwipeLeft = {}, onSwipeRight = onBack),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Таблица", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = draftLink,
                onValueChange = { draftLink = it },
                label = { Text("Ссылка на Google-таблицу") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { vm.saveLinkAndRefresh(draftLink) },
                enabled = draftLink.isNotBlank() && !state.loading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Сохранить и обновить")
            }

            HorizontalDivider()

            Text("Без сети", style = MaterialTheme.typography.titleMedium)
            SwitchRow(
                label = "Показывать сохранённые данные",
                checked = state.offlineMode,
                onChange = vm::setOfflineMode,
            )
            Text(
                "Если таблица недоступна, покажем последние загруженные данные.",
                style = MaterialTheme.typography.bodySmall,
            )

            HorizontalDivider()

            Text("Автообновление", style = MaterialTheme.typography.titleMedium)
            SwitchRow(
                label = "Обновлять таблицу в фоне",
                checked = state.autoUpdate,
                onChange = vm::setAutoUpdate,
            )
            if (state.autoUpdate) {
                Text("Интервал, часов", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    INTERVALS.forEach { hours ->
                        FilterChip(
                            selected = state.intervalHours == hours,
                            onClick = { vm.setInterval(hours) },
                            label = { Text("$hours") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(
                    "Система может немного сдвигать обновления, чтобы экономить батарею.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            HorizontalDivider()

            Text("Уведомления", style = MaterialTheme.typography.titleMedium)
            SwitchRow(
                label = "Сообщать о новых данных",
                checked = state.notifyNewData,
                onChange = { enabled ->
                    val needsPermission = enabled &&
                        Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            context, Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    if (needsPermission) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        vm.setNotifyNewData(enabled)
                    }
                },
            )
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PremiumScreen(employee: Employee, onBack: () -> Unit) {
    val fixed = employee.premiums.firstOrNull { it.name.startsWith("Фикс") }?.amount
    val common = employee.premiums.firstOrNull { it.name == "Премия Общая" }?.amount
    val categories = employee.premiums
        .filter { !it.name.startsWith("Фикс") && it.name != "Премия Общая" }
        .sortedByDescending { it.amount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Премии") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // Свайп вправо — назад на главную.
                .horizontalSwipe(onSwipeLeft = {}, onSwipeRight = onBack),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(employee.name, style = MaterialTheme.typography.titleLarge)
            Text(
                "${employee.store} · ${employee.role}",
                style = MaterialTheme.typography.bodyMedium,
            )

            if (common != null || fixed != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        common?.let { InfoRow("Общая премия", it.rub()) }
                        fixed?.let { InfoRow("Фикс за уровень", it.rub()) }
                    }
                }
            }

            Text("По категориям", style = MaterialTheme.typography.titleMedium)
            if (categories.isEmpty()) {
                Text("Премий по категориям пока нет.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        categories.forEach { InfoRow(it.name, it.amount.rub()) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.EmployeePicker(employees: List<Employee>, onPick: (Employee) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }

    if (employees.isEmpty()) {
        Text(
            "Сотрудники появятся после загрузки таблицы. Ссылку можно указать в настройках.",
            style = MaterialTheme.typography.bodyMedium,
        )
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
    dataTime: Long?,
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
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("С начала месяца", style = MaterialTheme.typography.labelLarge)
            Text(employee.currentPay.rub(), style = MaterialTheme.typography.headlineMedium)
            InfoRow("Прогноз на месяц", employee.forecastPay.rub())
            InfoRow("Оклад", employee.baseSalary.rub())
            InfoRow(
                "Часы: график / табель",
                "%.0f / %.0f".format(employee.scheduledHours, employee.timesheetHours),
            )
            dataTime?.let { InfoRow("Данные от", it.formatTime()) }
        }
    }

    // Сравнение дней: среднее, лучший день и отклонение каждого дня от среднего.
    val worked = earnings.filter { it.amount != null }
    val average = worked.mapNotNull { it.amount }.average().takeIf { worked.isNotEmpty() }
    val best = worked.maxByOrNull { it.amount ?: 0.0 }
    val maxAbs = worked.maxOfOrNull { abs(it.amount ?: 0.0) } ?: 0.0

    if (average != null && best != null) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                InfoRow("Среднее за день", average.rub())
                InfoRow(
                    "Лучший день",
                    "${best.date.format(DATE_FMT)} · ${(best.amount ?: 0.0).rub()}",
                )
            }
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
            val amount = day.amount
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(day.date.format(DATE_FMT), style = MaterialTheme.typography.bodyLarge)
                    Text(amount?.rub() ?: "—", style = MaterialTheme.typography.bodyLarge)
                }
                if (amount != null && average != null) {
                    val diff = amount - average
                    val sign = if (diff >= 0) "+" else "−"
                    Text(
                        "$sign${abs(diff).rub()} к среднему",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (diff >= 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                    )
                }
                day.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                if (amount != null && maxAbs > 0) {
                    val fraction = (abs(amount) / maxAbs).toFloat().coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(3.dp),
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(6.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(3.dp),
                                ),
                        )
                    }
                }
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
