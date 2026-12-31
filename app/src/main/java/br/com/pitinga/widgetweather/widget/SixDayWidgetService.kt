package br.com.pitinga.widgetweather.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.data.CityStore
import br.com.pitinga.widgetweather.data.WeatherParser
import br.com.pitinga.widgetweather.data.WeatherRepository
import br.com.pitinga.widgetweather.model.AlertLevel
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.MultiDayCityForecast
import br.com.pitinga.widgetweather.model.WidgetListType

class SixDayWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        SixDayWidgetFactory(applicationContext)
}

private class SixDayWidgetFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var cities: List<City> = emptyList()
    private var forecastByNumber: Map<Int, MultiDayCityForecast> = emptyMap()

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    override fun onDestroy() {
        cities = emptyList()
        forecastByNumber = emptyMap()
    }

    private fun loadData() {
        cities = CityStore(context).loadCities(WidgetListType.SIX_DAY)
        forecastByNumber = WeatherRepository(context).loadCachedSixDay(cities)
            ?.forecasts
            ?.associateBy { it.city.number }
            .orEmpty()
    }

    override fun getCount(): Int = cities.size

    override fun getViewAt(position: Int): RemoteViews {
        val row = RemoteViews(context.packageName, R.layout.widget_six_day_card)
        val city = cities[position]
        val forecast = forecastByNumber[city.number]

        row.setTextViewText(R.id.tv_city_name, city.displayTitle)
        if (forecast != null) {
            val (bgRes, badgeColor) = when (forecast.alertLevel) {
                AlertLevel.IDEAL -> R.drawable.bg_card_green to COLOR_GREEN
                AlertLevel.ATTENTION -> R.drawable.bg_card_yellow to COLOR_YELLOW
                AlertLevel.HOT -> R.drawable.bg_card_red to COLOR_RED
            }
            row.setInt(R.id.card_container, "setBackgroundResource", bgRes)
            row.setTextViewText(R.id.tv_badge, forecast.headerBadge)
            row.setTextColor(R.id.tv_badge, badgeColor)

            for (i in 0 until 6) {
                val day = forecast.days.getOrNull(i)
                val (labelId, iconId, tempId, rainId) = DAY_IDS[i]
                if (day != null) {
                    val emoji = day.forecast.weatherEmoji.ifBlank {
                        WeatherParser.weatherCodeToEmoji(day.forecast.weatherCode)
                    }
                    row.setTextViewText(labelId, day.shortLabel)
                    row.setTextViewText(iconId, emoji)
                    row.setTextViewText(tempId, "${day.forecast.minTemp}°-${day.forecast.maxTemp}°")
                    row.setTextViewText(rainId, day.forecast.rainPeriodSingleLine)
                } else {
                    row.setTextViewText(labelId, "--")
                    row.setTextViewText(iconId, "🌤️")
                    row.setTextViewText(tempId, "--°")
                    row.setTextViewText(rainId, "💧 M: --% | T: --%")
                }
            }
        } else {
            row.setInt(R.id.card_container, "setBackgroundResource", R.drawable.bg_card_green)
            row.setTextViewText(R.id.tv_badge, "--")
            row.setTextColor(R.id.tv_badge, COLOR_GREEN)
            for (i in 0 until 6) {
                val (labelId, iconId, tempId, rainId) = DAY_IDS[i]
                row.setTextViewText(labelId, "--")
                row.setTextViewText(iconId, "🌤️")
                row.setTextViewText(tempId, "--°")
                row.setTextViewText(rainId, "💧 M: --% | T: --%")
            }
        }

        row.setOnClickFillInIntent(R.id.card_container, Intent())
        return row
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true

    private data class DayViewIds(val label: Int, val icon: Int, val temp: Int, val rain: Int)

    companion object {
        private val COLOR_GREEN = Color.parseColor("#4ADE80")
        private val COLOR_YELLOW = Color.parseColor("#FACC15")
        private val COLOR_RED = Color.parseColor("#F87171")

        private val DAY_IDS = listOf(
            DayViewIds(R.id.d0_label, R.id.d0_icon, R.id.d0_temp, R.id.d0_rain),
            DayViewIds(R.id.d1_label, R.id.d1_icon, R.id.d1_temp, R.id.d1_rain),
            DayViewIds(R.id.d2_label, R.id.d2_icon, R.id.d2_temp, R.id.d2_rain),
            DayViewIds(R.id.d3_label, R.id.d3_icon, R.id.d3_temp, R.id.d3_rain),
            DayViewIds(R.id.d4_label, R.id.d4_icon, R.id.d4_temp, R.id.d4_rain),
            DayViewIds(R.id.d5_label, R.id.d5_icon, R.id.d5_temp, R.id.d5_rain)
        )
    }
}
