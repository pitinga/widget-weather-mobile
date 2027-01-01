package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.CityDayWeather
import br.com.pitinga.widgetweather.model.DayForecast
import br.com.pitinga.widgetweather.model.RouteCriteria
import br.com.pitinga.widgetweather.model.RouteStrategy
import br.com.pitinga.widgetweather.model.ScoredCity
import kotlin.math.max

/**
 * Deterministic climate scoring favoring low/mild temperatures and minimal rain risk.
 */
object RouteWeatherScorer {

    fun peakRainProbability(forecast: DayForecast): Int = if (forecast.hasRainProbability) {
        max(forecast.morningRainProbability, forecast.afternoonRainProbability).coerceIn(0, 100)
    } else {
        forecast.rainProbability.coerceIn(0, 100)
    }

    fun scoreCity(
        cityWeather: CityDayWeather,
        criteria: RouteCriteria,
        strategy: RouteStrategy = RouteStrategy.RECOMMENDED
    ): ScoredCity {
        val f = cityWeather.forecast
        val peakRain = peakRainProbability(f)

        val conditionPenalty = when {
            f.weatherCode >= 95 -> 25.0
            f.weatherCode >= 61 -> 15.0
            f.weatherCode >= 51 -> 8.0
            else -> 0.0
        }
        val rainScore = (100.0 - peakRain * 1.15 - conditionPenalty).coerceIn(0.0, 100.0)

        val tempScore = computeTemperatureScore(f.maxTemp, criteria.idealMinTempC, criteria.idealMaxTempC)

        val conditionScore = when {
            f.weatherCode >= 95 -> 5.0
            f.weatherCode >= 61 -> 25.0
            f.weatherCode >= 51 -> 45.0
            f.weatherCode >= 45 -> 68.0
            f.weatherCode == 3 -> 78.0
            f.weatherCode == 1 || f.weatherCode == 2 -> 92.0
            else -> 100.0
        }

        val (wRain, wTemp, wCond) = when (strategy) {
            RouteStrategy.RECOMMENDED -> Triple(0.55, 0.35, 0.10)
            RouteStrategy.DRIEST -> Triple(0.75, 0.15, 0.10)
            RouteStrategy.COOLEST_SHORT -> Triple(0.35, 0.55, 0.10)
        }
        val favoriteBonus = if (cityWeather.isSavedFavorite) 2.5 else 0.0
        val totalScore = (rainScore * wRain + tempScore * wTemp + conditionScore * wCond + favoriteBonus)
            .coerceIn(0.0, 100.0)

        val passedStrict = peakRain <= criteria.maxAcceptableRainPct &&
            f.maxTemp <= criteria.idealMaxTempC + 4

        return ScoredCity(
            weather = cityWeather,
            totalScore = totalScore,
            rainScore = rainScore,
            tempScore = tempScore,
            passedStrictFilters = passedStrict
        )
    }

    private fun computeTemperatureScore(maxTempC: Int, idealMin: Int, idealMax: Int): Double {
        return when {
            maxTempC in idealMin..idealMax -> {
                val span = max(1, idealMax - idealMin).toDouble()
                val coolnessFraction = (idealMax - maxTempC) / span
                92.0 + coolnessFraction * 8.0
            }
            maxTempC > idealMax -> {
                val aboveIdeal = maxTempC - idealMax
                val over30 = max(0, maxTempC - 30)
                val baseAbove = aboveIdeal - over30
                (92.0 - baseAbove * 6.0 - over30 * 10.0).coerceIn(0.0, 100.0)
            }
            else -> {
                val below = idealMin - maxTempC
                (92.0 - below * 4.0).coerceIn(0.0, 100.0)
            }
        }
    }
}
