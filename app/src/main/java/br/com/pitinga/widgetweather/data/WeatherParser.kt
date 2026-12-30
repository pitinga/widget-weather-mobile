package br.com.pitinga.widgetweather.data

import br.com.pitinga.widgetweather.model.AlertLevel
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.CityForecast
import br.com.pitinga.widgetweather.model.DayForecast
import org.json.JSONArray
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object WeatherParser {

    /**
     * Build a single batched Open-Meteo URL covering all cities.
     */
    fun buildOpenMeteoUrl(cities: List<City>, forecastDays: Int = 10): String {
        val lats = cities.joinToString(",") { "%.4f".format(java.util.Locale.US, it.latitude) }
        val lons = cities.joinToString(",") { "%.4f".format(java.util.Locale.US, it.longitude) }
        return "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lats" +
            "&longitude=$lons" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&timezone=America%2FSao_Paulo" +
            "&forecast_days=$forecastDays"
    }

    /**
     * Return pair of (saturdayIndex, sundayIndex) inside daily.time array for the upcoming weekend.
     * On Saturday -> (0, 1). On Sunday -> (6, 7) (next weekend) so both days are valid future/current.
     */
    fun resolveWeekendIndices(dates: List<String>, today: LocalDate? = null): Pair<Int, Int>? {
        val parsed = dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (parsed.size < 2) return null

        val startIndex = if (today != null) {
            val found = parsed.indexOfFirst { !it.isBefore(today) }
            if (found >= 0) found else 0
        } else {
            0
        }

        val satIdx = (startIndex until parsed.size).firstOrNull {
            parsed[it].dayOfWeek == DayOfWeek.SATURDAY
        } ?: return null

        val sunIdx = ((satIdx + 1) until parsed.size).firstOrNull {
            parsed[it].dayOfWeek == DayOfWeek.SUNDAY
        } ?: return null

        return satIdx to sunIdx
    }

    fun classifyAlertLevel(maxWeekendTemp: Int): AlertLevel = when {
        maxWeekendTemp > 30 -> AlertLevel.HOT
        maxWeekendTemp >= 25 -> AlertLevel.ATTENTION
        else -> AlertLevel.IDEAL
    }

    fun formatHeaderBadge(saturdayMax: Int, sundayMax: Int): String {
        val high = max(saturdayMax, sundayMax)
        val low = min(saturdayMax, sundayMax)
        return if (high < 25) "<25°C" else "$low°-${high}°C"
    }

    fun weatherCodeToEmoji(code: Int): String = when {
        code >= 95 -> "⛈️"
        code >= 80 -> "🌦️"
        code >= 61 -> "🌧️"
        code >= 51 -> "🌦️"
        code >= 45 -> "🌫️"
        code == 3 -> "☁️"
        code == 1 || code == 2 -> "🌤️"
        else -> "☀️"
    }

    fun parseBatchResponse(
        jsonBody: String,
        cities: List<City>,
        today: LocalDate? = null
    ): List<CityForecast> {
        val array = JSONArray(jsonBody)
        val count = min(array.length(), cities.size)
        val results = mutableListOf<CityForecast>()

        for (i in 0 until count) {
            val daily = array.getJSONObject(i).getJSONObject("daily")
            val timeArr = daily.getJSONArray("time")
            val dates = (0 until timeArr.length()).map { timeArr.getString(it) }
            val (satIdx, sunIdx) = resolveWeekendIndices(dates, today) ?: continue

            val minArr = daily.getJSONArray("temperature_2m_min")
            val maxArr = daily.getJSONArray("temperature_2m_max")
            val rainArr = daily.getJSONArray("precipitation_probability_max")
            val codeArr = daily.getJSONArray("weather_code")

            val saturday = DayForecast(
                minTemp = minArr.optDouble(satIdx, 0.0).roundToInt(),
                maxTemp = maxArr.optDouble(satIdx, 0.0).roundToInt(),
                rainProbability = rainArr.optDouble(satIdx, 0.0).roundToInt(),
                weatherCode = codeArr.optInt(satIdx, 0)
            )
            val sunday = DayForecast(
                minTemp = minArr.optDouble(sunIdx, 0.0).roundToInt(),
                maxTemp = maxArr.optDouble(sunIdx, 0.0).roundToInt(),
                rainProbability = rainArr.optDouble(sunIdx, 0.0).roundToInt(),
                weatherCode = codeArr.optInt(sunIdx, 0)
            )

            val weekendPeak = max(saturday.maxTemp, sunday.maxTemp)
            results.add(
                CityForecast(
                    city = cities[i],
                    saturday = saturday,
                    sunday = sunday,
                    alertLevel = classifyAlertLevel(weekendPeak),
                    headerBadge = formatHeaderBadge(saturday.maxTemp, sunday.maxTemp)
                )
            )
        }
        return results
    }

    /**
     * Format upcoming weekend dates concisely for the legend bar (e.g. "Sáb 02/01 • Dom 03/01").
     */
    fun extractWeekendDatesLabel(jsonBody: String, today: LocalDate? = null): String {
        val array = JSONArray(jsonBody)
        if (array.length() == 0) return ""
        val timeArr = array.getJSONObject(0).getJSONObject("daily").getJSONArray("time")
        val dates = (0 until timeArr.length()).map { timeArr.getString(it) }
        val (satIdx, sunIdx) = resolveWeekendIndices(dates, today) ?: return ""
        val sat = LocalDate.parse(dates[satIdx])
        val sun = LocalDate.parse(dates[sunIdx])
        val fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM")
        return "Sáb ${sat.format(fmt)} • Dom ${sun.format(fmt)}"
    }
}
