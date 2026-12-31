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
    private val fetcher: (String) -> String? = { url -> SourceHttpClient.get(url, Charsets.UTF_8, 10_000) },
    private val maxAttempts: Int = 2,
    private val retryDelayMs: Long = 450L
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
        val attempts = maxAttempts.coerceAtLeast(1)
        var body: String? = null
        for (attempt in 1..attempts) {
            body = fetcher(url)
            if (!body.isNullOrBlank()) break
            if (attempt < attempts && retryDelayMs > 0L) {
                runCatching { Thread.sleep(retryDelayMs) }
            }
        }
        val payload = body?.takeIf { it.isNotBlank() } ?: error("Falha ao consultar Open-Meteo")
        parseBatchJson(payload, cities)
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
                "&hourly=precipitation_probability,weather_code" +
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
            val trimmed = jsonBody.trim()
            val array = if (trimmed.startsWith("{")) {
                JSONArray().put(JSONObject(trimmed))
            } else {
                JSONArray(trimmed)
            }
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
                    val condition = resolveConsensusCondition(cityObj, daily, isoDate, idx)

                    dayMap[isoDate] = SourceDayForecast(
                        date = isoDate,
                        minTemp = minAvg,
                        maxTemp = maxAvg,
                        morningRainProbability = periodRain?.first,
                        afternoonRainProbability = periodRain?.second,
                        dailyRainProbability = dailyRain,
                        condition = condition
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

        /**
         * Resolves Open-Meteo's weather condition using daytime hours (06h-17h) when available,
         * taking the median severity across ECMWF/GFS/ICON so a single outlier model or
         * nighttime thunderstorm cannot skew the daytime icon.
         */
        internal fun resolveConsensusCondition(
            cityObj: JSONObject,
            daily: JSONObject,
            isoDate: String,
            idx: Int
        ): WeatherCondition {
            extractDaytimeConditionsFromHourly(cityObj, isoDate)?.let { daytimeConditions ->
                return medianCondition(daytimeConditions)
            }
            val dailyConditions = mutableListOf<WeatherCondition>()
            for (model in AUX_MODELS) {
                val arr = daily.optJSONArray("weather_code_$model") ?: continue
                if (idx < arr.length() && !arr.isNull(idx)) {
                    dailyConditions.add(wmoCodeToCondition(arr.optInt(idx, 0)))
                }
            }
            if (dailyConditions.isNotEmpty()) {
                return medianCondition(dailyConditions)
            }
            val plain = daily.optJSONArray("weather_code") ?: return WeatherCondition.CLEAR
            val code = if (idx < plain.length() && !plain.isNull(idx)) plain.optInt(idx, 0) else 0
            return wmoCodeToCondition(code)
        }

        private fun extractDaytimeConditionsFromHourly(
            cityObj: JSONObject,
            isoDate: String
        ): List<WeatherCondition>? {
            val hourly = cityObj.optJSONObject("hourly") ?: return null
            val timeArr = hourly.optJSONArray("time") ?: return null
            val daytimeIndices = mutableListOf<Int>()
            for (i in 0 until timeArr.length()) {
                val ts = timeArr.optString(i, "")
                if (ts.length >= 13 && ts.startsWith(isoDate)) {
                    val hour = ts.substring(11, 13).toIntOrNull() ?: continue
                    if (hour in 6..17) daytimeIndices.add(i)
                }
            }
            if (daytimeIndices.isEmpty()) return null

            val perModel = mutableListOf<WeatherCondition>()
            for (model in AUX_MODELS) {
                val arr = hourly.optJSONArray("weather_code_$model") ?: continue
                var peakCondition: WeatherCondition? = null
                for (i in daytimeIndices) {
                    if (i < arr.length() && !arr.isNull(i)) {
                        val cond = wmoCodeToCondition(arr.optInt(i, 0))
                        if (peakCondition == null || cond.ordinal > peakCondition.ordinal) {
                            peakCondition = cond
                        }
                    }
                }
                if (peakCondition != null) perModel.add(peakCondition)
            }
            if (perModel.isNotEmpty()) return perModel

            val plain = hourly.optJSONArray("weather_code") ?: return null
            var peakCondition: WeatherCondition? = null
            for (i in daytimeIndices) {
                if (i < plain.length() && !plain.isNull(i)) {
                    val cond = wmoCodeToCondition(plain.optInt(i, 0))
                    if (peakCondition == null || cond.ordinal > peakCondition.ordinal) {
                        peakCondition = cond
                    }
                }
            }
            return peakCondition?.let { listOf(it) }
        }

        private fun medianCondition(conditions: List<WeatherCondition>): WeatherCondition {
            val sorted = conditions.sortedBy { it.ordinal }
            return sorted[(sorted.size - 1) / 2]
        }
    }
}
