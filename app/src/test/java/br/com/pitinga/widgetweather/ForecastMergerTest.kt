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
        assertEquals(WeatherCondition.CLEAR, ForecastMerger.resolveCondition(WeatherCondition.PARTLY_CLOUDY, 6, false, hasClearSignal = true))
        assertEquals(WeatherCondition.CLOUDY, ForecastMerger.resolveCondition(WeatherCondition.CLOUDY, 5, false, hasClearSignal = true))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, ForecastMerger.resolveCondition(WeatherCondition.RAIN, 25, false))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, ForecastMerger.resolveCondition(WeatherCondition.SHOWERS, 44, false))
        assertEquals(WeatherCondition.SHOWERS, ForecastMerger.resolveCondition(WeatherCondition.PARTLY_CLOUDY, 45, false))
        assertEquals(WeatherCondition.SHOWERS, ForecastMerger.resolveCondition(WeatherCondition.CLEAR, 59, false))
        assertEquals(WeatherCondition.SHOWERS, ForecastMerger.resolveCondition(WeatherCondition.RAIN, 74, false))
        // 45..74% never escalates to STORM so 74% cannot outrank a 76% RAIN day
        assertEquals(WeatherCondition.SHOWERS, ForecastMerger.resolveCondition(WeatherCondition.SHOWERS, 74, true))
        assertEquals(WeatherCondition.RAIN, ForecastMerger.resolveCondition(WeatherCondition.SHOWERS, 75, false))
        assertEquals(WeatherCondition.STORM, ForecastMerger.resolveCondition(WeatherCondition.CLEAR, 90, true))
    }

    @Test
    fun `mergeDay prevents 74 percent day from showing severer icon than 76 percent day and shows sun on very dry clear days`() {
        // Porto Alegre Seg 04 (T:76%, no storm -> 🌧️) vs Ter 05 (T:74%, auxiliary storm signal -> 🌦️)
        val poaSeg = ForecastMerger.mergeDay(
            listOf(
                WeightedSourceDay("cptec", 0.60, SourceDayForecast("2027-01-04", 22.0, 29.0, condition = WeatherCondition.RAIN)),
                WeightedSourceDay("open_meteo", 0.40, SourceDayForecast("2027-01-04", 22.0, 29.0, morningRainProbability = 46, afternoonRainProbability = 76, condition = WeatherCondition.RAIN))
            )
        )
        val poaTer = ForecastMerger.mergeDay(
            listOf(
                WeightedSourceDay("cptec", 0.60, SourceDayForecast("2027-01-05", 22.0, 29.0, condition = WeatherCondition.SHOWERS)),
                WeightedSourceDay("open_meteo", 0.40, SourceDayForecast("2027-01-05", 22.0, 29.0, morningRainProbability = 62, afternoonRainProbability = 74, condition = WeatherCondition.STORM))
            )
        )
        assertEquals("🌧️", poaSeg.weatherEmoji)
        assertEquals("🌦️", poaTer.weatherEmoji)

        // Butiá Sex 01 (M:4% | T:6%, CPTEC partly cloudy + Open-Meteo clear -> ☀️)
        val butiaSex = ForecastMerger.mergeDay(
            listOf(
                WeightedSourceDay("cptec", 0.60, SourceDayForecast("2027-01-01", 18.0, 26.0, condition = WeatherCondition.PARTLY_CLOUDY)),
                WeightedSourceDay("open_meteo", 0.40, SourceDayForecast("2027-01-01", 18.0, 26.0, morningRainProbability = 4, afternoonRainProbability = 6, condition = WeatherCondition.CLEAR))
            )
        )
        assertEquals("☀️", butiaSex.weatherEmoji)
    }

    @Test
    fun `OpenMeteoSource uses daytime 06h-17h multi-model median condition and ignores nighttime or single-model outlier storms`() {
        val city = DefaultCities.RS_WEEKEND_ROUTE.first()
        val json = """
            [
              {
                "daily": {
                  "time": ["2027-01-05"],
                  "temperature_2m_min_ecmwf_ifs025": [22],
                  "temperature_2m_min_gfs_seamless": [22],
                  "temperature_2m_min_icon_seamless": [22],
                  "temperature_2m_max_ecmwf_ifs025": [29],
                  "temperature_2m_max_gfs_seamless": [29],
                  "temperature_2m_max_icon_seamless": [29],
                  "precipitation_probability_max_ecmwf_ifs025": [80],
                  "precipitation_probability_max_gfs_seamless": [70],
                  "precipitation_probability_max_icon_seamless": [75],
                  "weather_code_ecmwf_ifs025": [95],
                  "weather_code_gfs_seamless": [95],
                  "weather_code_icon_seamless": [95]
                },
                "hourly": {
                  "time": [
                    "2027-01-05T02:00",
                    "2027-01-05T10:00",
                    "2027-01-05T15:00",
                    "2027-01-05T22:00"
                  ],
                  "precipitation_probability_ecmwf_ifs025": [90, 60, 74, 95],
                  "precipitation_probability_gfs_seamless": [90, 64, 74, 95],
                  "precipitation_probability_icon_seamless": [90, 62, 74, 95],
                  "weather_code_ecmwf_ifs025": [95, 2, 95, 95],
                  "weather_code_gfs_seamless": [95, 2, 61, 95],
                  "weather_code_icon_seamless": [95, 2, 80, 95]
                }
              }
            ]
        """.trimIndent()

        val parsed = br.com.pitinga.widgetweather.forecast.sources.OpenMeteoSource.parseBatchJson(json, listOf(city))
        val day = parsed[city.cptecId]!!["2027-01-05"]!!
        // At 02:00 and 22:00 all 3 models say 95 (STORM), but during daytime (10:00 & 15:00):
        // ecmwf=STORM(95), gfs=RAIN(61), icon=SHOWERS(80) -> median is RAIN, ignoring night storms and single outlier!
        assertEquals(WeatherCondition.RAIN, day.condition)
    }
}
