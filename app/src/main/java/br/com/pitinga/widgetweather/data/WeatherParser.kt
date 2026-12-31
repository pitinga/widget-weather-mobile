package br.com.pitinga.widgetweather.data

import br.com.pitinga.widgetweather.model.AlertLevel
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.CityForecast
import br.com.pitinga.widgetweather.model.CptecDayForecast
import br.com.pitinga.widgetweather.model.DayForecast
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object WeatherParser {

    /**
     * CPTEC/INPE weight as primary source (60%); Open-Meteo multi-model acts as fine-tuning auxiliary (40%).
     */
    const val CPTEC_PRIMARY_WEIGHT = 0.60
    const val AUX_MODEL_WEIGHT = 0.40

    private val AUX_MODELS = listOf("ecmwf_ifs025", "gfs_seamless", "icon_seamless")

    /**
     * Build a single batched Open-Meteo URL covering all cities across 3 global models
     * (ECMWF, GFS, ICON) for auxiliary consensus fine-tuning.
     */
    fun buildOpenMeteoUrl(cities: List<City>, forecastDays: Int = 10): String {
        val lats = cities.joinToString(",") { "%.4f".format(java.util.Locale.US, it.latitude) }
        val lons = cities.joinToString(",") { "%.4f".format(java.util.Locale.US, it.longitude) }
        val models = AUX_MODELS.joinToString(",")
        return "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lats" +
            "&longitude=$lons" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&models=$models" +
            "&timezone=America%2FSao_Paulo" +
            "&forecast_days=$forecastDays"
    }

    private fun resolveStartIndex(parsed: List<LocalDate>, today: LocalDate?): Int {
        if (today == null) return 0
        val found = parsed.indexOfFirst { !it.isBefore(today) }
        return if (found >= 0) found else 0
    }

    /**
     * Return pair of (saturdayIndex, sundayIndex) inside daily.time array for the upcoming weekend.
     */
    fun resolveWeekendIndices(dates: List<String>, today: LocalDate? = null): Pair<Int, Int>? {
        val parsed = dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (parsed.size < 2) return null

        val startIndex = resolveStartIndex(parsed, today)

        val satIdx = (startIndex until parsed.size).firstOrNull {
            parsed[it].dayOfWeek == DayOfWeek.SATURDAY
        } ?: return null

        val sunIdx = ((satIdx + 1) until parsed.size).firstOrNull {
            parsed[it].dayOfWeek == DayOfWeek.SUNDAY
        } ?: return null

        return satIdx to sunIdx
    }

    /**
     * Return Sunday's index if the reference date (today or daily.time[0]) is a Sunday; otherwise null.
     */
    fun resolveTodaySundayIndex(dates: List<String>, today: LocalDate? = null): Int? {
        val parsed = dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (parsed.isEmpty()) return null
        val startIndex = resolveStartIndex(parsed, today)
        return if (parsed[startIndex].dayOfWeek == DayOfWeek.SUNDAY) startIndex else null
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

    fun formatSingleDayBadge(dayMax: Int): String =
        if (dayMax < 25) "<25°C" else "${dayMax}°C"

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

    /**
     * Ensure the displayed weather icon never contradicts high rain probability.
     * On small Android widget text sizes, 🌦️ looks very close to 🌤️, so >=75% rain
     * is always promoted to a clear rain (🌧️) or thunderstorm (⛈️) icon.
     */
    fun reconcileEmojiWithRain(rawEmoji: String, rainProbability: Int, auxWeatherCode: Int): String {
        if (rainProbability >= 75) {
            return if (rawEmoji == "⛈️" || auxWeatherCode >= 95) "⛈️" else "🌧️"
        }
        if (rainProbability >= 60 && (rawEmoji == "☀️" || rawEmoji == "🌤️" || rawEmoji == "☁️")) {
            return if (auxWeatherCode >= 95) "⛈️" else "🌦️"
        }
        return rawEmoji
    }

    /**
     * Weighted blend where CPTEC/INPE is primary (60%) and Open-Meteo multi-model consensus is auxiliary (40%).
     * Precipitation probability always comes from Open-Meteo since CPTEC XML does not expose numeric %.
     */
    fun blendDayForecast(
        cptec: CptecDayForecast?,
        aux: DayForecast,
        cptecWeight: Double = CPTEC_PRIMARY_WEIGHT
    ): DayForecast {
        if (cptec == null) {
            val baseEmoji = aux.weatherEmoji.ifBlank { weatherCodeToEmoji(aux.weatherCode) }
            return aux.copy(weatherEmoji = reconcileEmojiWithRain(baseEmoji, aux.rainProbability, aux.weatherCode))
        }
        val auxWeight = 1.0 - cptecWeight
        val blendedMin = (cptec.minTemp * cptecWeight + aux.minTemp * auxWeight).roundToInt()
        val blendedMax = (cptec.maxTemp * cptecWeight + aux.maxTemp * auxWeight).roundToInt()
        val rawEmoji = if (cptec.conditionCode.isNotBlank()) {
            CptecParser.conditionToEmoji(cptec.conditionCode)
        } else {
            aux.weatherEmoji.ifBlank { weatherCodeToEmoji(aux.weatherCode) }
        }
        val emoji = reconcileEmojiWithRain(rawEmoji, aux.rainProbability, aux.weatherCode)
        return DayForecast(
            minTemp = min(blendedMin, blendedMax),
            maxTemp = max(blendedMin, blendedMax),
            rainProbability = aux.rainProbability,
            weatherCode = aux.weatherCode,
            weatherEmoji = emoji
        )
    }

    /**
     * Parse Open-Meteo batch response (supporting both multi-model suffix keys and single-model keys),
     * optionally blended with CPTEC/INPE daily forecasts keyed by city.cptecId -> date -> CptecDayForecast.
     * When today is Sunday, returns only today's Sunday forecast (isSundayOnly = true).
     */
    fun parseBatchResponse(
        jsonBody: String,
        cities: List<City>,
        today: LocalDate? = null,
        cptecByCityId: Map<Int, Map<String, CptecDayForecast>> = emptyMap()
    ): List<CityForecast> {
        val array = JSONArray(jsonBody)
        val count = min(array.length(), cities.size)
        val results = mutableListOf<CityForecast>()

        for (i in 0 until count) {
            val city = cities[i]
            val daily = array.getJSONObject(i).getJSONObject("daily")
            val timeArr = daily.getJSONArray("time")
            val dates = (0 until timeArr.length()).map { timeArr.getString(it) }
            val cityCptec = cptecByCityId[city.cptecId].orEmpty()

            val todaySundayIdx = resolveTodaySundayIndex(dates, today)
            if (todaySundayIdx != null) {
                val sunDate = dates[todaySundayIdx]
                val auxSun = extractAuxDay(daily, todaySundayIdx)
                val cptecSun = cityCptec[sunDate]
                val sunday = blendDayForecast(cptecSun, auxSun)
                results.add(
                    CityForecast(
                        city = city,
                        saturday = sunday,
                        sunday = sunday,
                        alertLevel = classifyAlertLevel(sunday.maxTemp),
                        headerBadge = formatSingleDayBadge(sunday.maxTemp),
                        usedCptec = cptecSun != null,
                        isSundayOnly = true
                    )
                )
                continue
            }

            val (satIdx, sunIdx) = resolveWeekendIndices(dates, today) ?: continue

            val satDate = dates[satIdx]
            val sunDate = dates[sunIdx]

            val auxSat = extractAuxDay(daily, satIdx)
            val auxSun = extractAuxDay(daily, sunIdx)

            val cptecSat = cityCptec[satDate]
            val cptecSun = cityCptec[sunDate]

            val saturday = blendDayForecast(cptecSat, auxSat)
            val sunday = blendDayForecast(cptecSun, auxSun)
            val usedCptec = cptecSat != null || cptecSun != null

            val weekendPeak = max(saturday.maxTemp, sunday.maxTemp)
            results.add(
                CityForecast(
                    city = city,
                    saturday = saturday,
                    sunday = sunday,
                    alertLevel = classifyAlertLevel(weekendPeak),
                    headerBadge = formatHeaderBadge(saturday.maxTemp, sunday.maxTemp),
                    usedCptec = usedCptec,
                    isSundayOnly = false
                )
            )
        }
        return results
    }

    private fun extractAuxDay(daily: JSONObject, idx: Int): DayForecast {
        val minAvg = averageAcrossModels(daily, "temperature_2m_min", idx) ?: 0.0
        val maxAvg = averageAcrossModels(daily, "temperature_2m_max", idx) ?: 0.0
        val rainAvg = averageAcrossModels(daily, "precipitation_probability_max", idx) ?: 0.0
        val code = pickPreferredWeatherCode(daily, idx)
        return DayForecast(
            minTemp = minAvg.roundToInt(),
            maxTemp = maxAvg.roundToInt(),
            rainProbability = rainAvg.roundToInt().coerceIn(0, 100),
            weatherCode = code,
            weatherEmoji = weatherCodeToEmoji(code)
        )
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

        // Fallback for standard single-model Open-Meteo response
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

    /**
     * Format upcoming weekend dates concisely for the legend bar (e.g. "Sáb 02/01 • Dom 03/01").
     */
    fun extractWeekendDatesLabel(jsonBody: String, today: LocalDate? = null): String {
        val array = JSONArray(jsonBody)
        if (array.length() == 0) return ""
        val timeArr = array.getJSONObject(0).getJSONObject("daily").getJSONArray("time")
        val dates = (0 until timeArr.length()).map { timeArr.getString(it) }
        val fmt = DateTimeFormatter.ofPattern("dd/MM")
        val todaySundayIdx = resolveTodaySundayIndex(dates, today)
        if (todaySundayIdx != null) {
            val sun = LocalDate.parse(dates[todaySundayIdx])
            return "Dom ${sun.format(fmt)} (Hoje)"
        }
        val (satIdx, sunIdx) = resolveWeekendIndices(dates, today) ?: return ""
        val sat = LocalDate.parse(dates[satIdx])
        val sun = LocalDate.parse(dates[sunIdx])
        return "Sáb ${sat.format(fmt)} • Dom ${sun.format(fmt)}"
    }

    fun shortDayLabelPtBr(date: LocalDate): String {
        val dow = when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> "Seg"
            DayOfWeek.TUESDAY -> "Ter"
            DayOfWeek.WEDNESDAY -> "Qua"
            DayOfWeek.THURSDAY -> "Qui"
            DayOfWeek.FRIDAY -> "Sex"
            DayOfWeek.SATURDAY -> "Sáb"
            DayOfWeek.SUNDAY -> "Dom"
            else -> ""
        }
        return "$dow %02d".format(date.dayOfMonth)
    }

    /**
     * Parse Open-Meteo multi-model batch response blended with CPTEC/INPE (60/40)
     * for the next [dayCount] days starting from [today] (or daily.time[0]).
     */
    fun parseMultiDayBatchResponse(
        jsonBody: String,
        cities: List<City>,
        dayCount: Int = 6,
        today: LocalDate? = null,
        cptecByCityId: Map<Int, Map<String, CptecDayForecast>> = emptyMap()
    ): List<br.com.pitinga.widgetweather.model.MultiDayCityForecast> {
        val array = JSONArray(jsonBody)
        val count = min(array.length(), cities.size)
        val results = mutableListOf<br.com.pitinga.widgetweather.model.MultiDayCityForecast>()

        for (i in 0 until count) {
            val city = cities[i]
            val daily = array.getJSONObject(i).getJSONObject("daily")
            val timeArr = daily.getJSONArray("time")
            val dates = (0 until timeArr.length()).map { timeArr.getString(it) }
            val parsedDates = dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            if (parsedDates.isEmpty()) continue

            val startIdx = resolveStartIndex(parsedDates, today)
            val endIdx = min(startIdx + dayCount, parsedDates.size)
            val cityCptec = cptecByCityId[city.cptecId].orEmpty()

            val namedDays = mutableListOf<br.com.pitinga.widgetweather.model.NamedDayForecast>()
            var anyCptec = false

            for (idx in startIdx until endIdx) {
                val iso = dates[idx]
                val aux = extractAuxDay(daily, idx)
                val cptec = cityCptec[iso]
                if (cptec != null) anyCptec = true
                val blended = blendDayForecast(cptec, aux)
                namedDays.add(
                    br.com.pitinga.widgetweather.model.NamedDayForecast(
                        isoDate = iso,
                        shortLabel = shortDayLabelPtBr(parsedDates[idx]),
                        forecast = blended
                    )
                )
            }

            if (namedDays.isEmpty()) continue
            val maxTemps = namedDays.map { it.forecast.maxTemp }
            val peak = maxTemps.maxOrNull() ?: 0
            val lowMax = maxTemps.minOrNull() ?: 0
            val badge = if (peak < 25) "<25°C" else "$lowMax°-${peak}°C"

            results.add(
                br.com.pitinga.widgetweather.model.MultiDayCityForecast(
                    city = city,
                    days = namedDays,
                    alertLevel = classifyAlertLevel(peak),
                    headerBadge = badge,
                    usedCptec = anyCptec
                )
            )
        }
        return results
    }

    /**
     * Format range label for the 6-day widget legend (e.g. "Qua 30/12 – Seg 04/01").
     */
    fun extractMultiDayRangeLabel(
        jsonBody: String,
        dayCount: Int = 6,
        today: LocalDate? = null
    ): String {
        val array = JSONArray(jsonBody)
        if (array.length() == 0) return ""
        val timeArr = array.getJSONObject(0).getJSONObject("daily").getJSONArray("time")
        val dates = (0 until timeArr.length()).map { timeArr.getString(it) }
        val parsed = dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (parsed.isEmpty()) return ""
        val startIdx = resolveStartIndex(parsed, today)
        val endIdx = min(startIdx + dayCount, parsed.size) - 1
        if (endIdx < startIdx) return ""
        val fmt = DateTimeFormatter.ofPattern("dd/MM")
        val startLabel = shortDayLabelPtBr(parsed[startIdx]).substringBefore(" ") + " " + parsed[startIdx].format(fmt)
        val endLabel = shortDayLabelPtBr(parsed[endIdx]).substringBefore(" ") + " " + parsed[endIdx].format(fmt)
        return "$startLabel – $endLabel"
    }
}
