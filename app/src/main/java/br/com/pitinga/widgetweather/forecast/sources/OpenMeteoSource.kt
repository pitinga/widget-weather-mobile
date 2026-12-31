package br.com.pitinga.widgetweather.forecast.sources

import br.com.pitinga.widgetweather.forecast.ForecastSource
import br.com.pitinga.widgetweather.forecast.SourceDayForecast
import br.com.pitinga.widgetweather.forecast.WeatherCondition
import br.com.pitinga.widgetweather.model.City
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Open-Meteo multi-model source (ECMWF, GFS, ICON).
 * Delivers averaged min/max temps, daytime Morning (06h-11h) and Afternoon (12h-17h)
 * rain probabilities, and normalized [WeatherCondition].
 */
class OpenMeteoSource(
    override val weight: Double = 0.40,
    private val fetcher: (String) -> String? = { url -> SourceHttpClient.get(url, Charsets.UTF_8, 10_000) }
) : ForecastSource {

    override val id: String = "open_meteo"
    override val displayName: String = "ECMWF/GFS/ICON"
    override val shortLabel: String = "Multi"

    override fun fetch(
        cities: List<City>,
        forecastDays: Int
    ): Result<Map<Int, Map<String, SourceDayForecast>>> = runCatching {
        if (cities.isEmpty()) return@runCatching emptyMap()
        val url = buildUrl(cities, forecastDays)
        val body = fetcher(url) ?: error("Falha ao consultar Open-Meteo")
        parseBatchJson(body, cities)
    }

    companion object {
        val AUX_MODELS = listOf("ecmwf_ifs025", "gfs_seamless", "icon_seamless")

        fun buildUrl(cities: List<City>, forecastDays: Int = 8): String {
            val lats = cities.joinToString(",") { "%.4f".format(Locale.US, it.latitude) }
            val lons = cities.joinToString(",") { "%.4f".format(Locale.US, it.longitude) }
            val models = AUX_MODELS.joinToString(",")
            return "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lats" +
                "&longitude=$lons" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&hourly=precipitation_probability" +
                "&models=$models" +
                "&timezone=America%2FSao_Paulo" +
                "&forecast_days=$forecastDays"
        }

        fun wmoCodeToCondition(code: Int): WeatherCondition = when {
            code >= 95 -> WeatherCondition.STORM
            code >= 80 -> WeatherCondition.SHOWERS
            code >= 61 -> WeatherCondition.RAIN
            code >= 51 -> WeatherCondition.SHOWERS
            code >= 45 -> WeatherCondition.FOG
            code == 3 -> WeatherCondition.CLOUDY
            code == 1 || code == 2 -> WeatherCondition.PARTLY_CLOUDY
            else -> WeatherCondition.CLEAR
        }

        fun parseBatchJson(
            jsonBody: String,
            cities: List<City>
        ): Map<Int, Map<String, SourceDayForecast>> {
            val array = JSONArray(jsonBody)
            val count = min(array.length(), cities.size)
            val result = linkedMapOf<Int, Map<String, SourceDayForecast>>()

            for (i in 0 until count) {
                val city = cities[i]
                val cityObj = array.getJSONObject(i)
                val daily = cityObj.optJSONObject("daily") ?: continue
                val timeArr = daily.optJSONArray("time") ?: continue
                val dayMap = linkedMapOf<String, SourceDayForecast>()

                for (idx in 0 until timeArr.length()) {
                    val isoDate = timeArr.getString(idx)
                    val minAvg = averageAcrossModels(daily, "temperature_2m_min", idx)
                    val maxAvg = averageAcrossModels(daily, "temperature_2m_max", idx)
                    val dailyRain = averageAcrossModels(daily, "precipitation_probability_max", idx)
                        ?.roundToInt()?.coerceIn(0, 100)
                    val periodRain = extractMorningAfternoonRain(cityObj, isoDate)
                    val code = pickPreferredWeatherCode(daily, idx)

                    dayMap[isoDate] = SourceDayForecast(
                        date = isoDate,
                        minTemp = minAvg,
                        maxTemp = maxAvg,
                        morningRainProbability = periodRain?.first,
                        afternoonRainProbability = periodRain?.second,
                        dailyRainProbability = dailyRain,
                        condition = wmoCodeToCondition(code)
                    )
                }
                result[city.cptecId] = dayMap
            }
            return result
        }

        private fun extractMorningAfternoonRain(
            cityObj: JSONObject,
            isoDate: String
        ): Pair<Int, Int>? {
            val hourly = cityObj.optJSONObject("hourly") ?: return null
            val timeArr = hourly.optJSONArray("time") ?: return null
            val morningIndices = mutableListOf<Int>()
            val afternoonIndices = mutableListOf<Int>()
            for (i in 0 until timeArr.length()) {
                val ts = timeArr.optString(i, "")
                if (ts.length >= 13 && ts.startsWith(isoDate)) {
                    val hour = ts.substring(11, 13).toIntOrNull() ?: continue
                    when (hour) {
                        in 6..11 -> morningIndices.add(i)
                        in 12..17 -> afternoonIndices.add(i)
                    }
                }
            }
            if (morningIndices.isEmpty() && afternoonIndices.isEmpty()) return null

            val morningAvg = averagePeriodMaxAcrossModels(hourly, "precipitation_probability", morningIndices)
            val afternoonAvg = averagePeriodMaxAcrossModels(hourly, "precipitation_probability", afternoonIndices)
            if (morningAvg == null && afternoonAvg == null) return null

            val morning = (morningAvg ?: afternoonAvg ?: 0.0).roundToInt().coerceIn(0, 100)
            val afternoon = (afternoonAvg ?: morningAvg ?: 0.0).roundToInt().coerceIn(0, 100)
            return morning to afternoon
        }

        private fun averagePeriodMaxAcrossModels(
            hourly: JSONObject,
            baseKey: String,
            indices: List<Int>
        ): Double? {
            if (indices.isEmpty()) return null
            val perModelMaxes = mutableListOf<Double>()
            for (model in AUX_MODELS) {
                val arr = hourly.optJSONArray("${baseKey}_$model") ?: continue
                var periodMax = Double.NEGATIVE_INFINITY
                for (idx in indices) {
                    if (idx < arr.length() && !arr.isNull(idx)) {
                        val v = arr.optDouble(idx, Double.NaN)
                        if (!v.isNaN() && v > periodMax) periodMax = v
                    }
                }
                if (periodMax != Double.NEGATIVE_INFINITY) perModelMaxes.add(periodMax)
            }
            if (perModelMaxes.isNotEmpty()) return perModelMaxes.average()

            val plain = hourly.optJSONArray(baseKey) ?: return null
            var periodMax = Double.NEGATIVE_INFINITY
            for (idx in indices) {
                if (idx < plain.length() && !plain.isNull(idx)) {
                    val v = plain.optDouble(idx, Double.NaN)
                    if (!v.isNaN() && v > periodMax) periodMax = v
                }
            }
            return if (periodMax != Double.NEGATIVE_INFINITY) periodMax else null
        }

        private fun averageAcrossModels(daily: JSONObject, baseKey: String, idx: Int): Double? {
            val values = mutableListOf<Double>()
            for (model in AUX_MODELS) {
                val arr = daily.optJSONArray("${baseKey}_$model") ?: continue
                if (idx < arr.length() && !arr.isNull(idx)) {
                    val v = arr.optDouble(idx, Double.NaN)
                    if (!v.isNaN()) values.add(v)
                }
            }
            if (values.isNotEmpty()) return values.average()

            val plain = daily.optJSONArray(baseKey) ?: return null
            return if (idx < plain.length() && !plain.isNull(idx)) {
                val v = plain.optDouble(idx, Double.NaN)
                if (v.isNaN()) null else v
            } else null
        }

        private fun pickPreferredWeatherCode(daily: JSONObject, idx: Int): Int {
            for (model in AUX_MODELS) {
                val arr = daily.optJSONArray("weather_code_$model") ?: continue
                if (idx < arr.length() && !arr.isNull(idx)) {
                    return arr.optInt(idx, 0)
                }
            }
            val plain = daily.optJSONArray("weather_code") ?: return 0
            return if (idx < plain.length() && !plain.isNull(idx)) plain.optInt(idx, 0) else 0
        }
    }
}
