package ru.example.salary.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.example.salary.SalaryWidget
import ru.example.salary.rub
import java.time.LocalDate
import java.util.concurrent.TimeUnit

data class FetchResult(val employees: List<Employee>, val changed: List<Employee>)

/** Загрузка таблицы: используется и при открытии приложения, и в фоновом обновлении. */
object DataUpdater {

    fun fetch(context: Context): FetchResult {
        val settings = AppSettings(context)
        val url = SheetRepository.exportUrl(settings.sheetLink)
            ?: throw IllegalStateException("Ссылка на таблицу не задана")

        val employees = SalaryParser.parse(XlsxReader.readVisibleSheets(SheetRepository.download(url)))

        // Изменения ищем только если уже было известное состояние.
        val previous = settings.lastValues
        val changed = if (previous.isEmpty()) {
            emptyList()
        } else {
            employees.filter { e ->
                val previousValue = previous[e.id] ?: previous[e.name]
                previousValue?.let { it != e.currentPay } ?: false
            }
        }

        SnapshotStore(context).save(LocalDate.now().minusDays(1), employees)
        EmployeeCache.save(context, employees)
        SalaryWidget.updateAll(context)
        settings.lastValues = employees.associate { it.id to it.currentPay }
        return FetchResult(employees, changed)
    }
}

/** Фоновое обновление по расписанию. */
class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val settings = AppSettings(applicationContext)
        if (settings.sheetLink.isBlank()) return Result.success()

        return withContext(Dispatchers.IO) {
            try {
                val result = DataUpdater.fetch(applicationContext)
                if (settings.notifyNewData && result.changed.isNotEmpty()) {
                    Notifier.notifyChanged(applicationContext, result.changed, settings.selectedEmployee)
                }
                Result.success()
            } catch (e: java.io.IOException) {
                // Нет сети: WorkManager повторит попытку с паузой.
                Result.retry()
            } catch (e: Exception) {
                // Некорректная ссылка или таблица: не маскируем под успех, WorkManager запишет сбой.
                android.util.Log.w("UpdateWorker", "Обновление не удалось", e)
                Result.failure()
            }
        }
    }
}

object AutoUpdate {
    private const val WORK_NAME = "auto_update"

    fun apply(context: Context, settings: AppSettings) {
        val workManager = WorkManager.getInstance(context)
        if (!settings.autoUpdate) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<UpdateWorker>(
            settings.intervalHours.toLong(),
            TimeUnit.HOURS,
        )
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            )
            .build()
        workManager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

object Notifier {
    private const val CHANNEL_ID = "data_updates"
    private const val NOTIFICATION_ID = 1001

    fun notifyChanged(context: Context, changed: List<Employee>, selectedName: String?) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Обновления данных", NotificationManager.IMPORTANCE_DEFAULT)
        )

        val mine = changed.firstOrNull { it.id == selectedName || it.name == selectedName }
        val text = if (mine != null) {
            "Ваш заработок с начала месяца: ${mine.currentPay.rub()}"
        } else {
            "Обновлены данные по сотрудникам: ${changed.size}"
        }

        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val pending = launch?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle("Новые данные о зарплате")
            .setContentText(text)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}
