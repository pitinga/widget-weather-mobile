package br.com.pitinga.widgetweather.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.data.WeatherParser
import br.com.pitinga.widgetweather.data.WeatherRepository
import br.com.pitinga.widgetweather.data.WeatherWorker
import br.com.pitinga.widgetweather.model.AlertLevel
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.CityForecast
import br.com.pitinga.widgetweather.model.DefaultCities

class WeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        WeatherWorker.schedulePeriodic(context)
        val cached = WeatherRepository(context).loadCached()
        appWidgetIds.forEach { widgetId ->
            appWidgetManager.updateAppWidget(
                widgetId,
                buildRemoteViews(
                    context,
                    cached?.forecasts,
                    cached?.weekendDatesLabel.orEmpty(),
                    cached?.sourcesLabel.orEmpty()
                )
            )
        }
        WeatherWorker.enqueueRefreshNow(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            android.widget.Toast.makeText(
                context,
                "Atualizando previsão...",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            WeatherWorker.enqueueRefreshNow(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "br.com.pitinga.widgetweather.ACTION_REFRESH"

        private val COLOR_GREEN = Color.parseColor("#4ADE80")
        private val COLOR_YELLOW = Color.parseColor("#FACC15")
        private val COLOR_RED = Color.parseColor("#F87171")

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, WeatherWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val cached = WeatherRepository(context).loadCached()
            ids.forEach { widgetId ->
                manager.updateAppWidget(
                    widgetId,
                    buildRemoteViews(
                        context,
                        cached?.forecasts,
                        cached?.weekendDatesLabel.orEmpty(),
                        cached?.sourcesLabel.orEmpty()
                    )
                )
            }
        }

        private fun buildRemoteViews(
            context: Context,
            forecasts: List<CityForecast>?,
            weekendDatesLabel: String,
            sourcesLabel: String
        ): RemoteViews {
            val root = RemoteViews(context.packageName, R.layout.widget_weather_grid)

            val datePart = weekendDatesLabel.ifBlank { "Sáb --/-- • Dom --/--" }
            val sourcePart = sourcesLabel.ifBlank { "CPTEC + ECMWF/GFS/ICON" }
            root.setTextViewText(R.id.tv_legend_dates, "$datePart  •  $sourcePart")

            // Tap anywhere on the widget root triggers immediate background refresh
            val refreshIntent = Intent(context, WeatherWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                0,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            root.setOnClickPendingIntent(R.id.widget_root, refreshPending)
            root.removeAllViews(R.id.widget_grid_container)

            val byNumber = forecasts?.associateBy { it.city.number }.orEmpty()
            val cities = br.com.pitinga.widgetweather.data.CityStore(context).loadCities()

            var i = 0
            while (i < cities.size) {
                val row = RemoteViews(context.packageName, R.layout.widget_row)
                for (col in 0..1) {
                    val city = cities.getOrNull(i + col) ?: break
                    val card = buildCardRemoteViews(context, city, byNumber[city.number])
                    row.addView(R.id.row_container, card)
                }
                root.addView(R.id.widget_grid_container, row)
                i += 2
            }

            return root
        }

        private fun buildCardRemoteViews(
            context: Context,
            city: City,
            forecast: CityForecast?
        ): RemoteViews {
            val card = RemoteViews(context.packageName, R.layout.widget_city_card)
            card.setTextViewText(R.id.tv_city_name, city.displayTitle)

            if (forecast != null) {
                val (bgRes, badgeColor) = when (forecast.alertLevel) {
                    AlertLevel.IDEAL -> R.drawable.bg_card_green to COLOR_GREEN
                    AlertLevel.ATTENTION -> R.drawable.bg_card_yellow to COLOR_YELLOW
                    AlertLevel.HOT -> R.drawable.bg_card_red to COLOR_RED
                }
                card.setInt(R.id.card_container, "setBackgroundResource", bgRes)
                card.setTextViewText(R.id.tv_badge, forecast.headerBadge)
                card.setTextColor(R.id.tv_badge, badgeColor)

                val satEmoji = forecast.saturday.weatherEmoji.ifBlank {
                    WeatherParser.weatherCodeToEmoji(forecast.saturday.weatherCode)
                }
                val sunEmoji = forecast.sunday.weatherEmoji.ifBlank {
                    WeatherParser.weatherCodeToEmoji(forecast.sunday.weatherCode)
                }

                card.setTextViewText(R.id.tv_sat_icon, satEmoji)
                card.setTextViewText(
                    R.id.tv_sat_temp,
                    "${forecast.saturday.minTemp}°-${forecast.saturday.maxTemp}°C"
                )
                card.setTextViewText(
                    R.id.tv_sat_rain,
                    "${forecast.saturday.rainProbability}% chuva"
                )

                card.setTextViewText(R.id.tv_sun_icon, sunEmoji)
                card.setTextViewText(
                    R.id.tv_sun_temp,
                    "${forecast.sunday.minTemp}°-${forecast.sunday.maxTemp}°C"
                )
                card.setTextViewText(
                    R.id.tv_sun_rain,
                    "${forecast.sunday.rainProbability}% chance"
                )
            } else {
                card.setInt(R.id.card_container, "setBackgroundResource", R.drawable.bg_card_green)
                card.setTextViewText(R.id.tv_badge, "--")
                card.setTextColor(R.id.tv_badge, COLOR_GREEN)
                card.setTextViewText(R.id.tv_sat_icon, "🌤️")
                card.setTextViewText(R.id.tv_sat_temp, "--°C")
                card.setTextViewText(R.id.tv_sat_rain, "--% chuva")
                card.setTextViewText(R.id.tv_sun_icon, "☀️")
                card.setTextViewText(R.id.tv_sun_temp, "--°C")
                card.setTextViewText(R.id.tv_sun_rain, "--% chance")
            }

            return card
        }
    }
}
