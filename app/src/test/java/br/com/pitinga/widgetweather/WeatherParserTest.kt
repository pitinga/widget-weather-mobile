package br.com.pitinga.widgetweather

import br.com.pitinga.widgetweather.data.WeatherParser
import br.com.pitinga.widgetweather.model.AlertLevel
import br.com.pitinga.widgetweather.model.DefaultCities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeatherParserTest {

    private val sampleDates = listOf(
        "2026-12-30", // Wednesday (0)
        "2026-12-31", // Thursday (1)
        "2027-01-01", // Friday (2)
        "2027-01-02", // Saturday (3)
        "2027-01-03", // Sunday (4)
        "2027-01-04", // Monday (5)
        "2027-01-05", // Tuesday (6)
        "2027-01-06", // Wednesday (7)
        "2027-01-07", // Thursday (8)
        "2027-01-08"  // Friday (9)
    )

    @Test
    fun `resolveWeekendIndices returns Saturday and Sunday from Wednesday`() {
        val result = WeatherParser.resolveWeekendIndices(sampleDates, LocalDate.parse("2026-12-30"))
        assertEquals(3 to 4, result)
    }

    @Test
    fun `resolveWeekendIndices returns today and tomorrow on Saturday`() {
        val result = WeatherParser.resolveWeekendIndices(sampleDates, LocalDate.parse("2027-01-02"))
        assertEquals(3 to 4, result)
    }

    @Test
    fun `resolveWeekendIndices returns null when list lacks weekend`() {
        val result = WeatherParser.resolveWeekendIndices(listOf("2026-12-30", "2026-12-31"))
        assertNull(result)
    }

    @Test
    fun `classifyAlertLevel handles boundaries accurately`() {
        assertEquals(AlertLevel.IDEAL, WeatherParser.classifyAlertLevel(24))
        assertEquals(AlertLevel.ATTENTION, WeatherParser.classifyAlertLevel(25))
        assertEquals(AlertLevel.ATTENTION, WeatherParser.classifyAlertLevel(30))
        assertEquals(AlertLevel.HOT, WeatherParser.classifyAlertLevel(31))
    }

    @Test
    fun `formatHeaderBadge uses less than 25 below threshold and range otherwise`() {
        assertEquals("<25°C", WeatherParser.formatHeaderBadge(22, 24))
        assertEquals("24°-27°C", WeatherParser.formatHeaderBadge(24, 27))
        assertEquals("25°-28°C", WeatherParser.formatHeaderBadge(28, 25))
    }

    @Test
    fun `weatherCodeToEmoji maps key WMO codes`() {
        assertEquals("☀️", WeatherParser.weatherCodeToEmoji(0))
        assertEquals("🌤️", WeatherParser.weatherCodeToEmoji(2))
        assertEquals("☁️", WeatherParser.weatherCodeToEmoji(3))
        assertEquals("🌫️", WeatherParser.weatherCodeToEmoji(45))
        assertEquals("🌦️", WeatherParser.weatherCodeToEmoji(53))
        assertEquals("🌧️", WeatherParser.weatherCodeToEmoji(63))
        assertEquals("⛈️", WeatherParser.weatherCodeToEmoji(95))
    }

    @Test
    fun `parseBatchResponse parses cities with correct alert levels`() {
        val cities = DefaultCities.RS_WEEKEND_ROUTE.take(2)
        val datesJson = sampleDates.joinToString(",") { "\"$it\"" }
        val json = """
            [
              {
                "daily": {
                  "time": [$datesJson],
                  "temperature_2m_min": [20,20,20,21.0,19.0,18,18,18,18,18],
                  "temperature_2m_max": [25,25,25,24.2,27.4,26,26,26,26,26],
                  "precipitation_probability_max": [10,10,10,15,10,0,0,0,0,0],
                  "weather_code": [0,0,0,2,1,0,0,0,0,0]
                }
              },
              {
                "daily": {
                  "time": [$datesJson],
                  "temperature_2m_min": [16,16,16,17.0,16.0,16,16,16,16,16],
                  "temperature_2m_max": [22,22,22,22.1,24.0,23,23,23,23,23],
                  "precipitation_probability_max": [30,30,30,40,10,5,5,5,5,5],
                  "weather_code": [3,3,3,61,2,0,0,0,0,0]
                }
              }
            ]
        """.trimIndent()

        val parsed = WeatherParser.parseBatchResponse(json, cities, LocalDate.parse("2026-12-30"))
        assertEquals(2, parsed.size)

        val poa = parsed[0]
        assertEquals(AlertLevel.ATTENTION, poa.alertLevel)
        assertEquals("24°-27°C", poa.headerBadge)
        assertEquals(21, poa.saturday.minTemp)
        assertEquals(24, poa.saturday.maxTemp)
        assertEquals(15, poa.saturday.rainProbability)

        val morungava = parsed[1]
        assertEquals(AlertLevel.IDEAL, morungava.alertLevel)
        assertEquals("<25°C", morungava.headerBadge)
        assertEquals(40, morungava.saturday.rainProbability)
    }

    @Test
    fun `buildOpenMeteoUrl includes all 14 cities in one request`() {
        val url = WeatherParser.buildOpenMeteoUrl(DefaultCities.RS_WEEKEND_ROUTE)
        assertNotNull(url)
        assertTrue(url.startsWith("https://api.open-meteo.com/v1/forecast?"))
        assertTrue(url.contains("-30.0346"))
        assertTrue(url.contains("-28.8583"))
        assertTrue(url.contains("America%2FSao_Paulo"))
    }

    @Test
    fun `extractWeekendDatesLabel formats upcoming Saturday and Sunday`() {
        val datesJson = sampleDates.joinToString(",") { "\"$it\"" }
        val json = """[{"daily": {"time": [$datesJson]}}]"""
        val label = WeatherParser.extractWeekendDatesLabel(json, LocalDate.parse("2026-12-30"))
        assertEquals("Sáb 02/01 • Dom 03/01", label)
    }

    @Test
    fun `blendDayForecast gives 60 percent weight to CPTEC and 40 percent to aux`() {
        val cptec = br.com.pitinga.widgetweather.model.CptecDayForecast(
            date = "2027-01-02",
            minTemp = 20,
            maxTemp = 26,
            conditionCode = "pn"
        )
        val aux = br.com.pitinga.widgetweather.model.DayForecast(
            minTemp = 22,
            maxTemp = 31,
            rainProbability = 45,
            weatherCode = 61,
            weatherEmoji = "🌧️"
        )
        // min: 0.6*20 + 0.4*22 = 20.8 -> 21
        // max: 0.6*26 + 0.4*31 = 28.0 -> 28
        val blended = WeatherParser.blendDayForecast(cptec, aux)
        assertEquals(21, blended.minTemp)
        assertEquals(28, blended.maxTemp)
        assertEquals(45, blended.rainProbability)
        assertEquals("🌦️", blended.weatherEmoji)
    }

    @Test
    fun `blendDayForecast promotes sunny or shower icon to rain when probability is 75 percent or higher`() {
        val cptec = br.com.pitinga.widgetweather.model.CptecDayForecast(
            date = "2027-01-04",
            minTemp = 17,
            maxTemp = 27,
            conditionCode = "pn"
        )
        val auxRain = br.com.pitinga.widgetweather.model.DayForecast(
            minTemp = 17,
            maxTemp = 27,
            rainProbability = 98,
            weatherCode = 61,
            weatherEmoji = "🌧️"
        )
        val blendedRain = WeatherParser.blendDayForecast(cptec, auxRain)
        assertEquals("🌧️", blendedRain.weatherEmoji)

        val auxStorm = auxRain.copy(weatherCode = 95, weatherEmoji = "⛈️")
        val blendedStorm = WeatherParser.blendDayForecast(cptec, auxStorm)
        assertEquals("⛈️", blendedStorm.weatherEmoji)
    }

    @Test
    fun `parseBatchResponse averages multi-model Open-Meteo keys and blends CPTEC`() {
        val city = DefaultCities.RS_WEEKEND_ROUTE.first()
        val datesJson = sampleDates.joinToString(",") { "\"$it\"" }
        val json = """
            [
              {
                "daily": {
                  "time": [$datesJson],
                  "temperature_2m_min_ecmwf_ifs025": [20,20,20,20,20,20,20,20,20,20],
                  "temperature_2m_min_gfs_seamless": [20,20,20,22,20,20,20,20,20,20],
                  "temperature_2m_min_icon_seamless": [20,20,20,24,20,20,20,20,20,20],
                  "temperature_2m_max_ecmwf_ifs025": [26,26,26,28,28,26,26,26,26,26],
                  "temperature_2m_max_gfs_seamless": [26,26,26,30,28,26,26,26,26,26],
                  "temperature_2m_max_icon_seamless": [26,26,26,32,28,26,26,26,26,26],
                  "precipitation_probability_max_ecmwf_ifs025": [10,10,10,40,20,0,0,0,0,0],
                  "precipitation_probability_max_gfs_seamless": [10,10,10,60,20,0,0,0,0,0],
                  "precipitation_probability_max_icon_seamless": [10,10,10,50,20,0,0,0,0,0],
                  "weather_code_ecmwf_ifs025": [2,2,2,61,2,0,0,0,0,0],
                  "weather_code_gfs_seamless": [2,2,2,61,2,0,0,0,0,0],
                  "weather_code_icon_seamless": [2,2,2,61,2,0,0,0,0,0]
                }
              }
            ]
        """.trimIndent()

        // Aux avg Sat: min=22, max=30, rain=50
        val cptecMap = mapOf(
            city.cptecId to mapOf(
                "2027-01-02" to br.com.pitinga.widgetweather.model.CptecDayForecast("2027-01-02", 20, 25, "pn")
            )
        )
        val parsed = WeatherParser.parseBatchResponse(
            jsonBody = json,
            cities = listOf(city),
            today = LocalDate.parse("2026-12-30"),
            cptecByCityId = cptecMap
        )
        assertEquals(1, parsed.size)
        val poa = parsed[0]
        assertTrue(poa.usedCptec)
        // Sat min: 0.6*20 + 0.4*22 = 20.8 -> 21
        // Sat max: 0.6*25 + 0.4*30 = 27.0 -> 27
        assertEquals(21, poa.saturday.minTemp)
        assertEquals(27, poa.saturday.maxTemp)
        assertEquals(50, poa.saturday.rainProbability)
        assertEquals("🌦️", poa.saturday.weatherEmoji)
    }

    @Test
    fun `parseBatchResponse returns only today forecast when today is Sunday`() {
        val city = DefaultCities.RS_WEEKEND_ROUTE.first()
        val datesJson = sampleDates.joinToString(",") { "\"$it\"" }
        val json = """
            [
              {
                "daily": {
                  "time": [$datesJson],
                  "temperature_2m_min": [20,20,20,21,19,18,18,18,18,18],
                  "temperature_2m_max": [25,25,25,24,28,26,26,26,26,26],
                  "precipitation_probability_max": [10,10,10,15,35,0,0,0,0,0],
                  "weather_code": [0,0,0,2,61,0,0,0,0,0]
                }
              }
            ]
        """.trimIndent()

        // 2027-01-03 is Sunday (index 4)
        val parsed = WeatherParser.parseBatchResponse(
            jsonBody = json,
            cities = listOf(city),
            today = LocalDate.parse("2027-01-03")
        )
        assertEquals(1, parsed.size)
        val poa = parsed[0]
        assertTrue(poa.isSundayOnly)
        assertEquals(19, poa.sunday.minTemp)
        assertEquals(28, poa.sunday.maxTemp)
        assertEquals(35, poa.sunday.rainProbability)
        assertEquals("28°C", poa.headerBadge)
        assertEquals(AlertLevel.ATTENTION, poa.alertLevel)

        val label = WeatherParser.extractWeekendDatesLabel(json, LocalDate.parse("2027-01-03"))
        assertEquals("Dom 03/01 (Hoje)", label)
    }

    @Test
    fun `parseMultiDayBatchResponse parses 6 consecutive days and range label`() {
        val city = DefaultCities.RS_WEEKEND_ROUTE.first()
        val datesJson = sampleDates.joinToString(",") { "\"$it\"" }
        val json = """
            [
              {
                "daily": {
                  "time": [$datesJson],
                  "temperature_2m_min": [21,20,19,21,20,21,20,19,18,18],
                  "temperature_2m_max": [26,27,26,26,28,31,29,28,27,26],
                  "precipitation_probability_max": [60,30,20,33,34,12,15,20,10,5],
                  "weather_code": [61,2,2,2,2,0,1,2,0,0]
                }
              }
            ]
        """.trimIndent()

        val parsed = WeatherParser.parseMultiDayBatchResponse(
            jsonBody = json,
            cities = listOf(city),
            dayCount = 6,
            today = LocalDate.parse("2026-12-30")
        )
        assertEquals(1, parsed.size)
        val poa = parsed[0]
        assertEquals(6, poa.days.size)
        assertEquals("Qua 30", poa.days[0].shortLabel)
        assertEquals("Seg 04", poa.days[5].shortLabel)
        assertEquals(AlertLevel.HOT, poa.alertLevel)
        assertEquals("26°-31°C", poa.headerBadge)

        val range = WeatherParser.extractMultiDayRangeLabel(json, 6, LocalDate.parse("2026-12-30"))
        assertEquals("Qua 30/12 – Seg 04/01", range)
    }

    @Test
    fun `parseBatchResponse extracts morning and afternoon rain from hourly arrays and ignores dawn rain`() {
        val city = DefaultCities.RS_WEEKEND_ROUTE.first()
        val datesJson = sampleDates.joinToString(",") { "\"$it\"" }
        // 2027-01-02 (Saturday):
        // - Dawn 02:00 has 95% rain (should be ignored for daytime icon & M/T)
        // - Morning (06..11): ecmwf max=40, gfs max=60, icon max=50 -> avg 50%
        // - Afternoon (12..17): ecmwf max=70, gfs max=80, icon max=75 -> avg 75%
        val json = """
            [
              {
                "daily": {
                  "time": [$datesJson],
                  "temperature_2m_min": [20,20,20,18,19,18,18,18,18,18],
                  "temperature_2m_max": [25,25,25,26,27,26,26,26,26,26],
                  "precipitation_probability_max": [10,10,10,95,20,0,0,0,0,0],
                  "weather_code": [0,0,0,2,1,0,0,0,0,0]
                },
                "hourly": {
                  "time": [
                    "2027-01-02T02:00",
                    "2027-01-02T08:00",
                    "2027-01-02T10:00",
                    "2027-01-02T14:00",
                    "2027-01-02T16:00",
                    "2027-01-03T02:00",
                    "2027-01-03T09:00",
                    "2027-01-03T15:00"
                  ],
                  "precipitation_probability_ecmwf_ifs025": [95, 20, 40, 70, 50, 90, 10, 15],
                  "precipitation_probability_gfs_seamless": [95, 60, 30, 60, 80, 90, 10, 25],
                  "precipitation_probability_icon_seamless": [95, 50, 45, 75, 65, 90, 10, 20]
                }
              }
            ]
        """.trimIndent()

        val parsed = WeatherParser.parseBatchResponse(
            jsonBody = json,
            cities = listOf(city),
            today = LocalDate.parse("2026-12-30")
        )
        assertEquals(1, parsed.size)
        val sat = parsed[0].saturday
        assertEquals(50, sat.morningRainProbability)
        assertEquals(75, sat.afternoonRainProbability)
        assertEquals(75, sat.rainProbability)
        assertEquals("🌧️", sat.weatherEmoji)
        assertEquals("M: 50% | T: 75%", sat.rainPeriodSingleLine)
        assertEquals("M: 50%\nT: 75%", sat.rainPeriodStacked)
        assertEquals("Manhã: 50%\nTarde: 75%", sat.rainPeriodLabeledStacked)

        // Sunday has 90% at 02:00 (dawn), but only M: 10% | T: 20% during the day -> keeps sunny icon
        val sun = parsed[0].sunday
        assertEquals(10, sun.morningRainProbability)
        assertEquals(20, sun.afternoonRainProbability)
        assertEquals(20, sun.rainProbability)
        assertEquals("🌤️", sun.weatherEmoji)
        assertEquals("M: 10% | T: 20%", sun.rainPeriodSingleLine)
        assertEquals("M:10% | T:20%", sun.rainPeriodCompact)
        assertEquals("Manhã: 10%\nTarde: 20%", sun.rainPeriodLabeledStacked)
    }

    @Test
    fun `reconcileEmojiWithRain resolves icons deterministically by daytime rain probability`() {
        // Below 45%: never show rain cloud regardless of raw source icon
        assertEquals("🌤️", WeatherParser.reconcileEmojiWithRain("🌧️", 25, 61))
        assertEquals("🌤️", WeatherParser.reconcileEmojiWithRain("⛈️", 19, 95))
        assertEquals("🌤️", WeatherParser.reconcileEmojiWithRain("🌦️", 27, 80))
        assertEquals("🌤️", WeatherParser.reconcileEmojiWithRain("🌦️", 39, 61))
        assertEquals("☀️", WeatherParser.reconcileEmojiWithRain("☀️", 10, 0))

        // 45-59%: always showers even if primary source said dry (fixes NP Dom 53% vs SFP Dom 53%)
        assertEquals("🌦️", WeatherParser.reconcileEmojiWithRain("🌧️", 51, 61))
        assertEquals("🌦️", WeatherParser.reconcileEmojiWithRain("⛈️", 48, 95))
        assertEquals("🌦️", WeatherParser.reconcileEmojiWithRain("🌤️", 52, 2))
        assertEquals("🌦️", WeatherParser.reconcileEmojiWithRain("🌤️", 53, 2))

        // High-moderate daytime rain (60-74%): showers
        assertEquals("🌦️", WeatherParser.reconcileEmojiWithRain("🌧️", 63, 61))
        assertEquals("🌦️", WeatherParser.reconcileEmojiWithRain("🌤️", 68, 2))

        // Very high daytime rain (>=75%): clear rain or thunderstorm
        assertEquals("🌧️", WeatherParser.reconcileEmojiWithRain("🌦️", 78, 61))
        assertEquals("⛈️", WeatherParser.reconcileEmojiWithRain("🌤️", 96, 95))
    }
}
