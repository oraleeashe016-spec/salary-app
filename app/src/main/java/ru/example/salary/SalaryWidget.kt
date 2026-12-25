package ru.example.salary

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import ru.example.salary.data.AppSettings
import ru.example.salary.data.EmployeeCache

/** Виджет на главном экране: сумма выбранного сотрудника с начала месяца. */
class SalaryWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetManager.updateAppWidget(appWidgetIds, buildViews(context))
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SalaryWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, buildViews(context))
            SalaryVariants.updateAll(context)
        }

        internal fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_salary)
            val cached = EmployeeCache.load(context)
            val key = AppSettings(context).selectedEmployee
            val employee = key?.let { k ->
                cached?.employees?.find { it.id == k } ?: cached?.employees?.find { it.name == k }
            }

            if (employee == null || cached == null) {
                views.setTextViewText(R.id.widget_name, "DNS Зарплата")
                views.setTextViewText(R.id.widget_amount, "Откройте приложение")
                views.setTextViewText(R.id.widget_updated, "Выберите сотрудника")
            } else {
                views.setTextViewText(R.id.widget_name, employee.name)
                views.setTextViewText(R.id.widget_amount, employee.currentPay.rub())
                views.setTextViewText(
                    R.id.widget_updated,
                    "с начала месяца · ${cached.savedAt.formatTime()}",
                )
            }

            context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE),
                )
            }
            return views
        }
    }
}
