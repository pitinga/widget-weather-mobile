package br.com.pitinga.widgetweather.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.data.WeatherRepository
import br.com.pitinga.widgetweather.data.WeatherWorker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SixDayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        WeatherWorker.schedulePeriodic(context)
        val cached = WeatherRepository(context).loadCachedSixDay()
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetId = widgetId,
                dateRangeLabel = cached?.dateRangeLabel.orEmpty(),
                sourcesLabel = cached?.sourcesLabel.orEmpty(),
                updatedAtMillis = cached?.updatedAtMillis ?: 0L,
                isRefreshing = false
            )
        }
        WeatherWorker.enqueueRefreshNow(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            showRefreshingState(context)
            WeatherWorker.enqueueRefreshNow(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "br.com.pitinga.widgetweather.ACTION_REFRESH_6D"

        fun showRefreshingState(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SixDayWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            ids.forEach { widgetId ->
                updateSingleWidget(
                    context = context,
                    appWidgetManager = manager,
                    appWidgetId = widgetId,
                    dateRangeLabel = "",
                    sourcesLabel = "",
                    updatedAtMillis = 0L,
                    isRefreshing = true
                )
            }
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SixDayWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val cached = WeatherRepository(context).loadCachedSixDay()
            ids.forEach { widgetId ->
                updateSingleWidget(
                    context = context,
                    appWidgetManager = manager,
                    appWidgetId = widgetId,
                    dateRangeLabel = cached?.dateRangeLabel.orEmpty(),
                    sourcesLabel = cached?.sourcesLabel.orEmpty(),
                    updatedAtMillis = cached?.updatedAtMillis ?: 0L,
                    isRefreshing = false
                )
            }
            @Suppress("DEPRECATION")
            manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            dateRangeLabel: String,
            sourcesLabel: String,
            updatedAtMillis: Long,
            isRefreshing: Boolean
        ) {
            val root = RemoteViews(context.packageName, R.layout.widget_weather_grid)

            val serviceIntent = Intent(context, SixDayWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            @Suppress("DEPRECATION")
            root.setRemoteAdapter(R.id.widget_list, serviceIntent)

            if (isRefreshing) {
                root.setTextViewText(R.id.tv_legend_dates, "Atualizando previsão (6 dias)...")
                root.setTextViewText(R.id.btn_widget_refresh, "…")
            } else {
                val datePart = dateRangeLabel.ifBlank { "Próximos 6 dias" }
                val timePart = if (updatedAtMillis > 0L) {
                    val fmt = SimpleDateFormat("HH:mm", Locale("pt", "BR"))
                    " • ${fmt.format(Date(updatedAtMillis))}"
                } else ""
                val sourcePart = if (sourcesLabel.isNotBlank() && sourcesLabel != "—") {
                    " • $sourcesLabel"
                } else ""
                root.setTextViewText(
                    R.id.tv_legend_dates,
                    "$datePart • Chuva M: Manhã | T: Tarde$timePart$sourcePart"
                )
                root.setTextViewText(R.id.btn_widget_refresh, "↻")
            }

            val openAppIntent = Intent(context, br.com.pitinga.widgetweather.ui.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(
                    br.com.pitinga.widgetweather.ui.MainActivity.EXTRA_INITIAL_TAB,
                    br.com.pitinga.widgetweather.model.WidgetListType.SIX_DAY.name
                )
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                11,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            root.setPendingIntentTemplate(R.id.widget_list, openAppPending)

            val refreshIntent = Intent(context, SixDayWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            root.setOnClickPendingIntent(R.id.btn_widget_refresh, refreshPending)
            root.setOnClickPendingIntent(R.id.legend_bar, refreshPending)

            appWidgetManager.updateAppWidget(appWidgetId, root)
        }
    }
}
