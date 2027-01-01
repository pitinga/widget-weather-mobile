package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.CityDayWeather
import br.com.pitinga.widgetweather.model.DayForecast
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteCriteria
import br.com.pitinga.widgetweather.model.RouteStrategy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteWeatherScorerTest {

    private val criteria = RouteCriteria(idealMinTempC = 12, idealMaxTempC = 24, maxAcceptableRainPct = 40)

    private fun sample(name: String, min: Int, max: Int, mRain: Int, aRain: Int, wmo: Int) = CityDayWeather(
        municipality = Municipality(name.hashCode(), name, "RS", -29.4, -50.8),
        isoDate = "2027-01-03",
        dayLabel = "Domingo (03/01)",
        forecast = DayForecast(
            minTemp = min,
            maxTemp = max,
            rainProbability = maxOf(mRain, aRain),
            weatherCode = wmo,
            weatherEmoji = "☀️",
            morningRainProbability = mRain,
            afternoonRainProbability = aRain,
            hasRainProbability = true
        )
    )

    @Test
    fun scoreCity_mildAndDry_beatsHotAndRainy() {
        val dryCool = RouteWeatherScorer.scoreCity(sample("Gramado", 14, 22, 5, 10, 1), criteria)
        val hotRainy = RouteWeatherScorer.scoreCity(sample("Quente", 24, 34, 70, 85, 65), criteria)

        assertTrue(dryCool.passedStrictFilters)
        assertFalse(hotRainy.passedStrictFilters)
        assertTrue(dryCool.totalScore > hotRainy.totalScore + 40.0)
    }

    @Test
    fun scoreCity_driestStrategy_prefersDryWarmOverRainyCool() {
        val dryWarm = sample("Seca", 18, 28, 5, 5, 1)
        val rainyCool = sample("ChuvaFria", 13, 21, 55, 60, 61)

        val dryScore = RouteWeatherScorer.scoreCity(dryWarm, criteria, RouteStrategy.DRIEST)
        val wetScore = RouteWeatherScorer.scoreCity(rainyCool, criteria, RouteStrategy.DRIEST)

        assertTrue(dryScore.totalScore > wetScore.totalScore)
    }

    @Test
    fun scoreCity_coolestStrategy_penalizesExtremeHeatAbove30() {
        val mild = RouteWeatherScorer.scoreCity(sample("Serra", 14, 22, 20, 20, 2), criteria, RouteStrategy.COOLEST_SHORT)
        val hot = RouteWeatherScorer.scoreCity(sample("Forno", 24, 35, 10, 10, 0), criteria, RouteStrategy.COOLEST_SHORT)

        assertTrue(mild.totalScore > hot.totalScore)
    }
}
