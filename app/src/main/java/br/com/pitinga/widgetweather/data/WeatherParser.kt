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
    fun buildOpenMeteoUrl(cities: List<City>, forecastDays: Int = 8): String {
        val lats = cities.joinToString(",") { "%.4f".format(java.util.Locale.US, it.latitude) }
        val lons = cities.joinToString(",") { "%.4f".format(java.util.Locale.US, it.longitude) }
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
     * Bidirectional reconciliation so the displayed icon always matches daytime (06h-18h) rain risk:
     * - >= 75%: always 🌧️ (or ⛈️ on thunderstorm)
     * - 60..74%: softens 🌧️ to 🌦️; promotes dry icons to 🌦️ (or ⛈️ on thunderstorm)
     * - 30..59%: softens heavy rain (🌧️/⛈️) to 🌦️
     * - < 30%: demotes any rain icon (🌧️/⛈️/🌦️) to 🌤️ so overnight rain never contradicts a dry day
     */
    fun reconcileEmojiWithRain(rawEmoji: String, rainProbability: Int, auxWeatherCode: Int): String {
        val isRainIcon = rawEmoji == "🌧️" || rawEmoji == "⛈️" || rawEmoji == "🌦️"
        val isHeavyRainIcon = rawEmoji == "🌧️" || rawEmoji == "⛈️"
        val isDryIcon = rawEmoji == "☀️" || rawEmoji == "🌤️" || rawEmoji == "☁️"
        return when {
            rainProbability >= 75 ->
                if (rawEmoji == "⛈️" || auxWeatherCode >= 95) "⛈️" else "🌧️"
            rainProbability >= 60 ->
                when {
                    rawEmoji == "⛈️" -> "⛈️"
                    rawEmoji == "🌧️" -> "🌦️"
                    isDryIcon -> if (auxWeatherCode >= 95) "⛈️" else "🌦️"
                    else -> rawEmoji
                }
            rainProbability >= 30 ->
                if (isHeavyRainIcon) "🌦️" else rawEmoji
            else ->
                if (isRainIcon) "🌤️" else rawEmoji
        }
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
            weatherEmoji = emoji,
            morningRainProbability = aux.morningRainProbability,
            afternoonRainProbability = aux.afternoonRainProbability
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
            val cityObj = array.getJSONObject(i)
            val daily = cityObj.getJSONObject("daily")
            val timeArr = daily.getJSONArray("time")
            val dates = (0 until timeArr.length()).map { timeArr.getString(it) }
            val cityCptec = cptecByCityId[city.cptecId].orEmpty()

            val todaySundayIdx = resolveTodaySundayIndex(dates, today)
            if (todaySundayIdx != null) {
                val sunDate = dates[todaySundayIdx]
                val auxSun = extractAuxDay(cityObj, daily, todaySundayIdx, sunDate)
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

            val auxSat = extractAuxDay(cityObj, daily, satIdx, satDate)
            val auxSun = extractAuxDay(cityObj, daily, sunIdx, sunDate)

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

    private fun extractAuxDay(
        cityObj: JSONObject,
        daily: JSONObject,
        idx: Int,
        isoDate: String
    ): DayForecast {
        val minAvg = averageAcrossModels(daily, "temperature_2m_min", idx) ?: 0.0
        val maxAvg = averageAcrossModels(daily, "temperature_2m_max", idx) ?: 0.0
        val dailyRain = (averageAcrossModels(daily, "precipitation_probability_max", idx) ?: 0.0)
            .roundToInt().coerceIn(0, 100)
        val periodRain = extractMorningAfternoonRain(cityObj, isoDate, dailyRain)
        val morningRain = periodRain?.first ?: dailyRain
        val afternoonRain = periodRain?.second ?: dailyRain
        // When hourly data is available, use daytime peak (06h-18h) so overnight rain doesn't contradict daytime icons.
        val effectiveRain = if (periodRain != null) max(morningRain, afternoonRain) else dailyRain
        val code = pickPreferredWeatherCode(daily, idx)
        return DayForecast(
            minTemp = minAvg.roundToInt(),
            maxTemp = maxAvg.roundToInt(),
            rainProbability = effectiveRain,
            weatherCode = code,
            weatherEmoji = weatherCodeToEmoji(code),
            morningRainProbability = morningRain,
            afternoonRainProbability = afternoonRain
        )
    }

    /**
     * Extract Morning (06:00-11:59) and Afternoon (12:00-17:59) peak rain probability
     * averaged across Open-Meteo auxiliary models (or single-model fallback).
     * Returns null when hourly data is not present in the payload.
     */
    private fun extractMorningAfternoonRain(
        cityObj: JSONObject,
        isoDate: String,
        fallbackDailyRain: Int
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

        val morning = (morningAvg?.roundToInt() ?: fallbackDailyRain).coerceIn(0, 100)
        val afternoon = (afternoonAvg?.roundToInt() ?: fallbackDailyRain).coerceIn(0, 100)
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
            val cityObj = array.getJSONObject(i)
            val daily = cityObj.getJSONObject("daily")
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
                val aux = extractAuxDay(cityObj, daily, idx, iso)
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
