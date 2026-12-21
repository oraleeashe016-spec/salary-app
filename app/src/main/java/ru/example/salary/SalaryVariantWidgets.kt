package ru.example.salary

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import ru.example.salary.data.AppSettings
import ru.example.salary.data.EmployeeCache
import ru.example.salary.data.UpdateWorker

private const val ACTION_EYE = "ru.example.salary.widget.EYE"
private const val ACTION_SHIFT = "ru.example.salary.widget.SHIFT"
private const val ACTION_REFRESH = "ru.example.salary.widget.REFRESH"
private const val MASKED_AMOUNT = "•• ••• ₽"

/** Состояние, общее для всех вариантов виджета: скрыта ли сумма и какая смена выбрана. */
private object WidgetPrefs {
    private const val PREFS = "widget_state"
    private const val K_VISIBLE = "amount_visible"
    private const val K_SHIFT = "shift"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun amountVisible(context: Context): Boolean = prefs(context).getBoolean(K_VISIBLE, true)

    fun toggleAmount(context: Context) {
        prefs(context).edit().putBoolean(K_VISIBLE, !amountVisible(context)).apply()
    }

    fun shift(context: Context): Int = prefs(context).getInt(K_SHIFT, 1)

    fun toggleShift(context: Context) {
        val next = if (shift(context) == 1) 2 else 1
        prefs(context).edit().putInt(K_SHIFT, next).apply()
    }
}

/** Общая логика трёх вариантов виджета: данные, кнопки и обновление. */
abstract class SalaryVariantWidget : AppWidgetProvider() {

    protected abstract val layoutRes: Int

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetManager.updateAppWidget(appWidgetIds, buildViews(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_EYE -> WidgetPrefs.toggleAmount(context)
            ACTION_SHIFT -> WidgetPrefs.toggleShift(context)
            ACTION_REFRESH -> enqueueRefresh(context)
            else -> return
        }
        SalaryVariants.updateAll(context)
    }

    fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, layoutRes)
        val provider = javaClass
        val cached = EmployeeCache.load(context)
        val name = AppSettings(context).selectedEmployee
        val employee = name?.let { n -> cached?.employees?.find { it.name == n } }
        val visible = WidgetPrefs.amountVisible(context)
        val shift = WidgetPrefs.shift(context)
        val nextShift = if (shift == 1) 2 else 1

        views.setTextViewText(R.id.widget_name, employee?.name ?: "DNS Зарплата")
        views.setTextViewText(
            R.id.widget_amount,
            employee?.let { if (visible) it.currentPay.rub() else MASKED_AMOUNT } ?: "—",
        )
        views.setTextViewText(
            R.id.widget_updated,
            when {
                cached == null -> "Откройте приложение"
                employee == null -> "Выберите сотрудника в приложении"
                else -> "с начала месяца · ${cached.savedAt.formatTime()}"
            },
        )

        val shiftText = when (layoutRes) {
            R.layout.widget_compact -> "Смена\n$shift/2"
            R.layout.widget_accent -> "⇄  Смена: $shift/2"
            else -> "Смена $shift/2  ›"
        }
        views.setTextViewText(R.id.widget_shift, shiftText)
        if (layoutRes == R.layout.widget_orange) {
            views.setTextViewText(R.id.widget_active, "Текущая смена: $shift")
            views.setTextViewText(R.id.widget_next, "Следующая: $nextShift")
        }
        views.setImageViewResource(
            R.id.widget_eye,
            if (visible) R.drawable.ic_eye else R.drawable.ic_eye_off,
        )

        views.setOnClickPendingIntent(R.id.widget_eye, broadcast(context, provider, ACTION_EYE))
        views.setOnClickPendingIntent(R.id.widget_refresh, broadcast(context, provider, ACTION_REFRESH))
        views.setOnClickPendingIntent(R.id.widget_shift, broadcast(context, provider, ACTION_SHIFT))
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE),
            )
        }
        return views
    }

    private fun enqueueRefresh(context: Context) {
        val request = OneTimeWorkRequestBuilder<UpdateWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("widget_refresh", ExistingWorkPolicy.REPLACE, request)
    }

    private fun broadcast(context: Context, provider: Class<*>, action: String): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, provider).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}

/** Оранжевая карточка (вариант 1). */
class OrangeSalaryWidget : SalaryVariantWidget() {
    override val layoutRes: Int = R.layout.widget_orange
}

/** Компактная горизонтальная карточка (вариант 3). */
class CompactSalaryWidget : SalaryVariantWidget() {
    override val layoutRes: Int = R.layout.widget_compact
}

/** Тёмная карточка с фиолетово-синим акцентом (вариант 4). */
class AccentSalaryWidget : SalaryVariantWidget() {
    override val layoutRes: Int = R.layout.widget_accent
}

/** Обновляет все варианты виджета, в которых он размещён на экране. */
object SalaryVariants {
    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        listOf<SalaryVariantWidget>(OrangeSalaryWidget(), CompactSalaryWidget(), AccentSalaryWidget())
            .forEach { provider ->
                val ids = manager.getAppWidgetIds(ComponentName(context, provider.javaClass))
                if (ids.isNotEmpty()) manager.updateAppWidget(ids, provider.buildViews(context))
            }
    }
}
