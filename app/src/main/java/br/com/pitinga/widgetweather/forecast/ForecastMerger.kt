package br.com.pitinga.widgetweather.forecast

import br.com.pitinga.widgetweather.model.AlertLevel
import br.com.pitinga.widgetweather.model.DayForecast
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Centralizes all merge, weighting, conflict-resolution, and alert classification rules.
 *
 * Keeping this isolated guarantees:
 * - Same daytime rain probability always produces a consistent icon across all cities.
 * - Presentation layer never merges sources, resolves conflicts, or maps provider codes.
 * - Adding/removing sources only changes inputs to [mergeDay].
 */
object ForecastMerger {

    /**
     * Deterministic icon reconciliation strictly driven by daytime (06h-18h) peak rain risk:
     * - >= 75%: STORM if any source signals daytime storm, else RAIN
     * - 45..74%: always SHOWERS (never outranks a >=75% RAIN day with a STORM icon)
     * - < 45%: demotes any rain icon to PARTLY_CLOUDY; promotes to CLEAR when rain <= 10%
     *   and at least one source reports CLEAR (without overriding CLOUDY/FOG)
     */
    fun resolveCondition(
        preferred: WeatherCondition,
        daytimeRainProbability: Int,
        hasStormSignal: Boolean,
        hasClearSignal: Boolean = false
    ): WeatherCondition = when {
        daytimeRainProbability >= 75 ->
            if (preferred == WeatherCondition.STORM || hasStormSignal) {
                WeatherCondition.STORM
            } else {
                WeatherCondition.RAIN
            }
        daytimeRainProbability >= 45 ->
            WeatherCondition.SHOWERS
        else -> {
            val dryBase = if (preferred.isRain) WeatherCondition.PARTLY_CLOUDY else preferred
            if (daytimeRainProbability <= 10 && hasClearSignal &&
                dryBase != WeatherCondition.CLOUDY && dryBase != WeatherCondition.FOG
            ) {
                WeatherCondition.CLEAR
            } else {
                dryBase
            }
        }
    }

    /**
     * Merge one day across 1..N sources using their configured weights.
     * Sources missing a particular field (e.g. CPTEC has no numeric rain %) are simply
     * excluded from that field's weighted denominator so weights re-normalize cleanly.
     */
    fun mergeDay(contributions: List<WeightedSourceDay>): DayForecast {
        require(contributions.isNotEmpty()) { "At least one source contribution is required" }

        val minTemp = weightedAverage(contributions) { it.minTemp } ?: 0.0
        val maxTemp = weightedAverage(contributions) { it.maxTemp } ?: 0.0

        val dailyRain = weightedAverage(contributions) { it.dailyRainProbability?.toDouble() }
            ?.roundToInt()?.coerceIn(0, 100) ?: 0
        val morningRain = weightedAverage(contributions) { it.morningRainProbability?.toDouble() }
            ?.roundToInt()?.coerceIn(0, 100) ?: dailyRain
        val afternoonRain = weightedAverage(contributions) { it.afternoonRainProbability?.toDouble() }
            ?.roundToInt()?.coerceIn(0, 100) ?: dailyRain

        val hasHourly = contributions.any {
            it.forecast.morningRainProbability != null || it.forecast.afternoonRainProbability != null
        }
        val hasNumericRain = hasHourly || contributions.any { it.forecast.dailyRainProbability != null }
        val effectiveRain = if (hasHourly) max(morningRain, afternoonRain) else dailyRain

        // Pick condition from the highest-weight source that provided one.
        val preferredCondition = contributions
            .filter { it.forecast.condition != null }
            .maxByOrNull { it.weight }
            ?.forecast?.condition
            ?: WeatherCondition.PARTLY_CLOUDY

        val resolvedCondition = if (hasNumericRain) {
            val hasStormSignal = contributions.any { it.forecast.condition == WeatherCondition.STORM }
            val hasClearSignal = contributions.any { it.forecast.condition == WeatherCondition.CLEAR }
            resolveCondition(preferredCondition, effectiveRain, hasStormSignal, hasClearSignal)
        } else {
            preferredCondition
        }

        val roundedMin = minTemp.roundToInt()
        val roundedMax = maxTemp.roundToInt()

        return DayForecast(
            minTemp = min(roundedMin, roundedMax),
            maxTemp = max(roundedMin, roundedMax),
            rainProbability = if (hasNumericRain) effectiveRain else 0,
            weatherCode = 0,
            weatherEmoji = resolvedCondition.emoji,
            morningRainProbability = if (hasNumericRain) morningRain else 0,
            afternoonRainProbability = if (hasNumericRain) afternoonRain else 0,
            hasRainProbability = hasNumericRain
        )
    }

    fun classifyAlertLevel(maxTemp: Int): AlertLevel = when {
        maxTemp > 30 -> AlertLevel.HOT
        maxTemp >= 25 -> AlertLevel.ATTENTION
        else -> AlertLevel.IDEAL
    }

    fun formatRangeBadge(minMaxTemp: Int, peakMaxTemp: Int): String {
        val high = max(minMaxTemp, peakMaxTemp)
        val low = min(minMaxTemp, peakMaxTemp)
        return if (high < 25) "<25°C" else "$low°-${high}°C"
    }

    fun formatSingleDayBadge(dayMax: Int): String =
        if (dayMax < 25) "<25°C" else "${dayMax}°C"

    private fun weightedAverage(
        items: List<WeightedSourceDay>,
        selector: (SourceDayForecast) -> Double?
    ): Double? {
        var sum = 0.0
        var totalWeight = 0.0
        for (item in items) {
            val value = selector(item.forecast) ?: continue
            if (value.isNaN()) continue
            val w = item.weight.coerceAtLeast(0.0)
            if (w <= 0.0) continue
            sum += value * w
            totalWeight += w
        }
        return if (totalWeight > 0.0) sum / totalWeight else null
    }
}
