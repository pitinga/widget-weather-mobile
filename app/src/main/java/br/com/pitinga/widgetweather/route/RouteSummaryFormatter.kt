package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.CityDayWeather
import kotlin.math.roundToInt

/**
 * Deterministic Portuguese text summaries for route footers and exported map cards.
 */
object RouteSummaryFormatter {

    fun formatSummary(
        dayLabel: String,
        stops: List<CityDayWeather>,
        averageMaxTempC: Double,
        maxRainPct: Int
    ): String {
        val avgTemp = averageMaxTempC.roundToInt()
        val skyText = resolveSkyDescription(stops)
        val tempText = when {
            avgTemp < 16 -> "clima frio (${avgTemp}°C em média)"
            avgTemp < 25 -> "temperatura amena (< 25°C)"
            avgTemp <= 30 -> "temperatura moderada (~${avgTemp}°C)"
            else -> "calor acentuado (> 30°C)"
        }
        val rainText = when {
            maxRainPct <= 15 -> "baixo risco de chuva."
            maxRainPct <= 35 -> "risco baixo de garoa isolada."
            maxRainPct <= 55 -> "risco de pancadas isoladas."
            else -> "alta chance de chuva (máx. $maxRainPct%)."
        }
        return "Previsão $dayLabel: $skyText, $tempText, $rainText"
    }

    fun formatRouteChain(stops: List<CityDayWeather>, isRoundTrip: Boolean): String {
        if (stops.isEmpty()) return ""
        val names = stops.map { it.municipality.name }.toMutableList()
        if (isRoundTrip && names.size >= 2 && names.first() != names.last()) {
            names.add(names.first())
        }
        return names.joinToString(" → ")
    }

    fun formatDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(1)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours == 0 -> "~${mins} min"
            mins == 0 -> "~${hours}h"
            else -> "~${hours}h%02d min".format(mins)
        }
    }

    private fun resolveSkyDescription(stops: List<CityDayWeather>): String {
        if (stops.isEmpty()) return "Tempo indefinido na região"
        val maxCode = stops.maxOf { it.forecast.weatherCode }
        val avgCode = stops.map { it.forecast.weatherCode }.average()
        return when {
            maxCode >= 95 && stops.count { it.forecast.weatherCode >= 95 } >= stops.size / 2 ->
                "Risco de temporais na região"
            avgCode >= 60.0 -> "Chuva predominante na região"
            avgCode >= 50.0 -> "Instabilidade com chuviscos na região"
            avgCode >= 2.5 -> "Predomínio de nuvens na região"
            avgCode >= 0.8 -> "Sol entre nuvens na região"
            else -> "Tempo firme e ensolarado na região"
        }
    }
}
