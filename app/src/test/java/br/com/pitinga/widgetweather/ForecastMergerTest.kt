package br.com.pitinga.widgetweather

import br.com.pitinga.widgetweather.forecast.ForecastAggregator
import br.com.pitinga.widgetweather.forecast.ForecastMerger
import br.com.pitinga.widgetweather.forecast.ForecastSource
import br.com.pitinga.widgetweather.forecast.SnapshotCacheCodec
import br.com.pitinga.widgetweather.forecast.SourceDayForecast
import br.com.pitinga.widgetweather.forecast.WeatherCondition
import br.com.pitinga.widgetweather.forecast.WeightedSourceDay
import br.com.pitinga.widgetweather.model.AlertLevel
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.DefaultCities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ForecastMergerTest {

    private class FakeSource(
        override val id: String,
        override val displayName: String,
        override val shortLabel: String,
        override val weight: Double,
        private val result: Result<Map<Int, Map<String, SourceDayForecast>>>
    ) : ForecastSource {
        override fun fetch(
            cities: List<City>,
            forecastDays: Int
        ): Result<Map<Int, Map<String, SourceDayForecast>>> = result
    }

    @Test
    fun `mergeDay produces identical icon for same daytime rain peak regardless of source disagreement`() {
        // Simulates Nova Petrópolis Dom 03 (source says PARTLY_CLOUDY) vs S.F. Paula Dom 03 (source says SHOWERS)
        val np = ForecastMerger.mergeDay(
            listOf(
                WeightedSourceDay(
                    "cptec", 0.60,
                    SourceDayForecast("2027-01-03", 19.0, 28.0, condition = WeatherCondition.PARTLY_CLOUDY)
                ),
                WeightedSourceDay(
                    "open_meteo", 0.40,
                    SourceDayForecast("2027-01-03", 19.0, 28.0, morningRainProbability = 25, afternoonRainProbability = 53, condition = WeatherCondition.SHOWERS)
                )
            )
        )
        val sfp = ForecastMerger.mergeDay(
            listOf(
                WeightedSourceDay(
                    "cptec", 0.60,
                    SourceDayForecast("2027-01-03", 17.0, 26.0, condition = WeatherCondition.SHOWERS)
                ),
                WeightedSourceDay(
                    "open_meteo", 0.40,
                    SourceDayForecast("2027-01-03", 17.0, 26.0, morningRainProbability = 20, afternoonRainProbability = 53, condition = WeatherCondition.PARTLY_CLOUDY)
                )
            )
        )
        assertEquals("🌦️", np.weatherEmoji)
        assertEquals("🌦️", sfp.weatherEmoji)
        assertEquals(np.weatherEmoji, sfp.weatherEmoji)
    }

    @Test
    fun `aggregator merges three pluggable sources and ignores a failing source`() {
        val city = DefaultCities.RS_WEEKEND_ROUTE.first()
        val satIso = "2027-01-02"
        val sunIso = "2027-01-03"

        val failing = FakeSource("broken", "Broken", "BRK", 0.50, Result.failure(RuntimeException("offline")))
        val sourceA = FakeSource(
            "a", "Source A", "A", 0.60,
            Result.success(
                mapOf(
                    city.cptecId to mapOf(
                        satIso to SourceDayForecast(satIso, 18.0, 24.0, condition = WeatherCondition.CLEAR),
                        sunIso to SourceDayForecast(sunIso, 19.0, 26.0, condition = WeatherCondition.PARTLY_CLOUDY)
                    )
                )
            )
        )
        val sourceB = FakeSource(
            "b", "Source B", "B", 0.40,
            Result.success(
                mapOf(
                    city.cptecId to mapOf(
                        satIso to SourceDayForecast(satIso, 20.0, 24.0, morningRainProbability = 10, afternoonRainProbability = 20, condition = WeatherCondition.RAIN),
                        sunIso to SourceDayForecast(sunIso, 21.0, 26.0, morningRainProbability = 40, afternoonRainProbability = 80, condition = WeatherCondition.PARTLY_CLOUDY)
                    )
                )
            )
        )

        val aggregator = ForecastAggregator(listOf(failing, sourceA, sourceB))
        val snapshot = aggregator.fetchWeekendSnapshot(
            cities = listOf(city),
            today = LocalDate.parse("2026-12-31"),
            nowMillis = 12345L
        ).getOrThrow()

        assertEquals("A+B", snapshot.sourcesLabel)
        assertEquals("Sáb 02/01 • Dom 03/01", snapshot.weekendDatesLabel)
        assertEquals(1, snapshot.forecasts.size)
        val fc = snapshot.forecasts.first()
        // Saturday: min = 0.6*18 + 0.4*20 = 18.8 -> 19, max = 24, rain = 20% -> CLEAR (demotes RAIN!)
        assertEquals(19, fc.saturday.minTemp)
        assertEquals(24, fc.saturday.maxTemp)
        assertEquals("☀️", fc.saturday.weatherEmoji)
        // Sunday: max = 26, rain = 80% -> RAIN (promotes PARTLY_CLOUDY!)
        assertEquals("🌧️", fc.sunday.weatherEmoji)
        assertEquals(AlertLevel.ATTENTION, fc.alertLevel)
        assertEquals("24°-26°C", fc.headerBadge)

        // Verify resolved snapshot cache round-trip without provider payloads
        val encoded = SnapshotCacheCodec.encodeWeekend(snapshot)
        val decoded = SnapshotCacheCodec.decodeWeekend(encoded)
        assertNotNull(decoded)
        assertEquals(snapshot.sourcesLabel, decoded!!.sourcesLabel)
        assertEquals(snapshot.forecasts.first().sunday.weatherEmoji, decoded.forecasts.first().sunday.weatherEmoji)
        assertTrue(decoded.forecasts.first().saturday.morningRainProbability == 10)
    }

    @Test
    fun `resolveCondition handles all daytime rain thresholds deterministically`() {
        assertEquals(WeatherCondition.CLEAR, ForecastMerger.resolveCondition(WeatherCondition.CLEAR, 10, false))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, ForecastMerger.resolveCondition(WeatherCondition.RAIN, 25, false))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, ForecastMerger.resolveCondition(WeatherCondition.SHOWERS, 44, false))
        assertEquals(WeatherCondition.SHOWERS, ForecastMerger.resolveCondition(WeatherCondition.PARTLY_CLOUDY, 45, false))
        assertEquals(WeatherCondition.SHOWERS, ForecastMerger.resolveCondition(WeatherCondition.CLEAR, 59, false))
        assertEquals(WeatherCondition.SHOWERS, ForecastMerger.resolveCondition(WeatherCondition.RAIN, 74, false))
        assertEquals(WeatherCondition.STORM, ForecastMerger.resolveCondition(WeatherCondition.SHOWERS, 65, true))
        assertEquals(WeatherCondition.RAIN, ForecastMerger.resolveCondition(WeatherCondition.SHOWERS, 75, false))
        assertEquals(WeatherCondition.STORM, ForecastMerger.resolveCondition(WeatherCondition.CLEAR, 90, true))
    }
}
