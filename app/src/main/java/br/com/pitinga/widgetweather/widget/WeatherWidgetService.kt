package br.com.pitinga.widgetweather.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import br.com.pitinga.widgetweather.R
import br.com.pitinga.widgetweather.data.CityStore
import br.com.pitinga.widgetweather.data.WeatherParser
import br.com.pitinga.widgetweather.data.WeatherRepository
import br.com.pitinga.widgetweather.model.AlertLevel
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.CityForecast

class WeatherWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        WeatherWidgetFactory(applicationContext)
}

private class WeatherWidgetFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var cities: List<City> = emptyList()
    private var forecastByNumber: Map<Int, CityForecast> = emptyMap()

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
        cities = CityStore(context).loadCities()
        forecastByNumber = WeatherRepository(context).loadCached(cities)
            ?.forecasts
            ?.associateBy { it.city.number }
            .orEmpty()
    }

    override fun getCount(): Int = (cities.size + 1) / 2

    override fun getViewAt(position: Int): RemoteViews {
        val row = RemoteViews(context.packageName, R.layout.widget_list_row)
        val leftIdx = position * 2
        val rightIdx = leftIdx + 1

        val leftCity = cities.getOrNull(leftIdx)
        val rightCity = cities.getOrNull(rightIdx)

        bindCard(row, isLeft = true, city = leftCity, forecast = leftCity?.let { forecastByNumber[it.number] })
        bindCard(row, isLeft = false, city = rightCity, forecast = rightCity?.let { forecastByNumber[it.number] })

        // Fill-in intent triggers the root ListView PendingIntent template (refresh)
        row.setOnClickFillInIntent(R.id.row_container, Intent())
        return row
    }

    private fun bindCard(row: RemoteViews, isLeft: Boolean, city: City?, forecast: CityForecast?) {
        val containerId = if (isLeft) R.id.left_card_container else R.id.right_card_container
        val nameId = if (isLeft) R.id.left_tv_city_name else R.id.right_tv_city_name
        val badgeId = if (isLeft) R.id.left_tv_badge else R.id.right_tv_badge
        val satBlockId = if (isLeft) R.id.left_sat_block else R.id.right_sat_block
        val dividerId = if (isLeft) R.id.left_divider else R.id.right_divider
        val sunLabelId = if (isLeft) R.id.left_tv_sun_label else R.id.right_tv_sun_label
        val satIconId = if (isLeft) R.id.left_tv_sat_icon else R.id.right_tv_sat_icon
        val satTempId = if (isLeft) R.id.left_tv_sat_temp else R.id.right_tv_sat_temp
        val satRainId = if (isLeft) R.id.left_tv_sat_rain else R.id.right_tv_sat_rain
        val sunIconId = if (isLeft) R.id.left_tv_sun_icon else R.id.right_tv_sun_icon
        val sunTempId = if (isLeft) R.id.left_tv_sun_temp else R.id.right_tv_sun_temp
        val sunRainId = if (isLeft) R.id.left_tv_sun_rain else R.id.right_tv_sun_rain

        if (city == null) {
            row.setViewVisibility(containerId, View.INVISIBLE)
            return
        }

        row.setViewVisibility(containerId, View.VISIBLE)
        row.setTextViewText(nameId, city.displayTitle)

        if (forecast != null) {
            val (bgRes, badgeColor) = when (forecast.alertLevel) {
                AlertLevel.IDEAL -> R.drawable.bg_card_green to COLOR_GREEN
                AlertLevel.ATTENTION -> R.drawable.bg_card_yellow to COLOR_YELLOW
                AlertLevel.HOT -> R.drawable.bg_card_red to COLOR_RED
            }
            row.setInt(containerId, "setBackgroundResource", bgRes)
            row.setTextViewText(badgeId, forecast.headerBadge)
            row.setTextColor(badgeId, badgeColor)

            if (forecast.isSundayOnly) {
                row.setViewVisibility(satBlockId, View.GONE)
                row.setViewVisibility(dividerId, View.GONE)
                row.setTextViewText(sunLabelId, "Domingo (Hoje):")
            } else {
                row.setViewVisibility(satBlockId, View.VISIBLE)
                row.setViewVisibility(dividerId, View.VISIBLE)
                row.setTextViewText(sunLabelId, "Domingo:")

                val satEmoji = forecast.saturday.weatherEmoji.ifBlank {
                    WeatherParser.weatherCodeToEmoji(forecast.saturday.weatherCode)
                }
                row.setTextViewText(satIconId, satEmoji)
                row.setTextViewText(satTempId, "${forecast.saturday.minTemp}°-${forecast.saturday.maxTemp}°C")
                row.setTextViewText(satRainId, forecast.saturday.rainPeriodSingleLine)
            }

            val sunEmoji = forecast.sunday.weatherEmoji.ifBlank {
                WeatherParser.weatherCodeToEmoji(forecast.sunday.weatherCode)
            }
            row.setTextViewText(sunIconId, sunEmoji)
            row.setTextViewText(sunTempId, "${forecast.sunday.minTemp}°-${forecast.sunday.maxTemp}°C")
            row.setTextViewText(sunRainId, forecast.sunday.rainPeriodSingleLine)
        } else {
            row.setInt(containerId, "setBackgroundResource", R.drawable.bg_card_green)
            row.setTextViewText(badgeId, "--")
            row.setTextColor(badgeId, COLOR_GREEN)
            row.setViewVisibility(satBlockId, View.VISIBLE)
            row.setViewVisibility(dividerId, View.VISIBLE)
            row.setTextViewText(sunLabelId, "Domingo:")
            row.setTextViewText(satIconId, "🌤️")
            row.setTextViewText(satTempId, "--°C")
            row.setTextViewText(satRainId, "💧 M: --% | T: --%")
            row.setTextViewText(sunIconId, "☀️")
            row.setTextViewText(sunTempId, "--°C")
            row.setTextViewText(sunRainId, "💧 M: --% | T: --%")
        }
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true

    companion object {
        private val COLOR_GREEN = Color.parseColor("#4ADE80")
        private val COLOR_YELLOW = Color.parseColor("#FACC15")
        private val COLOR_RED = Color.parseColor("#F87171")
    }
}
