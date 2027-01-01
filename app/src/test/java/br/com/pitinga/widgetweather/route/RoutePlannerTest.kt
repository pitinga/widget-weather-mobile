package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.CityDayWeather
import br.com.pitinga.widgetweather.model.DayForecast
import br.com.pitinga.widgetweather.model.DayRouteBundle
import br.com.pitinga.widgetweather.model.Municipality
import br.com.pitinga.widgetweather.model.RouteConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutePlannerTest {

    private val poa = Municipality(4314902, "Porto Alegre", "RS", -30.0346, -51.2177)
    private val taquara = Municipality(4321204, "Taquara", "RS", -29.6505, -50.7793)
    private val saoChico = Municipality(4318200, "São Francisco de Paula", "RS", -29.4472, -50.5836)
    private val canela = Municipality(4304408, "Canela", "RS", -29.3612, -50.8124)
    private val gramado = Municipality(4309100, "Gramado", "RS", -29.3746, -50.8764)
    private val novaPetropolis = Municipality(4313201, "Nova Petrópolis", "RS", -29.3755, -51.1119)
    private val picadaCafe = Municipality(4314423, "Picada Café", "RS", -29.4439, -51.1361)
    private val ivoti = Municipality(4310801, "Ivoti", "RS", -29.5917, -51.1583)
    private val caxias = Municipality(4305108, "Caxias do Sul", "RS", -29.1678, -51.1794)
    private val montenegro = Municipality(4312401, "Montenegro", "RS", -29.6889, -51.4608)

    private fun weather(m: Municipality, maxTemp: Int, rain: Int, wmo: Int = 1) = CityDayWeather(
        municipality = m,
        isoDate = "2027-01-03",
        dayLabel = "Domingo (03/01)",
        forecast = DayForecast(
            minTemp = maxTemp - 8,
            maxTemp = maxTemp,
            rainProbability = rain,
            weatherCode = wmo,
            weatherEmoji = if (rain >= 50) "🌧️" else "🌤️",
            morningRainProbability = rain / 2,
            afternoonRainProbability = rain,
            hasRainProbability = true
        )
    )

    private fun serraList(rainAll: Int = 15, maxTempAll: Int = 23): List<CityDayWeather> = listOf(
        weather(poa, maxTempAll + 4, rainAll),
        weather(taquara, maxTempAll + 2, rainAll),
        weather(saoChico, maxTempAll - 1, rainAll),
        weather(canela, maxTempAll, rainAll),
        weather(gramado, maxTempAll, rainAll),
        weather(novaPetropolis, maxTempAll + 1, rainAll),
        weather(picadaCafe, maxTempAll + 1, rainAll),
        weather(ivoti, maxTempAll + 2, rainAll),
        weather(caxias, maxTempAll, rainAll)
    )

    @Test
    fun planForDay_roundTrip_startsAtOriginExcludesBlockedAndHasNoWarning() {
        val config = RouteConfig(
            regionAnchors = listOf(poa, saoChico, caxias, montenegro),
            origin = poa,
            destination = poa,
            blockedIbgeIds = setOf(taquara.ibgeId)
        )
        val routes = RoutePlanner.planForDay(config, "2027-01-03", "Domingo (03/01)", serraList())
        assertTrue("Expected at least 1 route", routes.isNotEmpty())

        val best = routes.first()
        assertEquals(poa.ibgeId, best.stops.first().municipality.ibgeId)
        assertFalse("Blocked city must not be a stop", best.stops.any { it.municipality.ibgeId == taquara.ibgeId })
        assertNull(best.relaxedWeatherWarning)
        assertTrue(best.geometry.distanceKm > 80.0)
        assertEquals(poa.ibgeId, best.geometry.coordinates.last().let { last ->
            if (kotlin.math.abs(last.latitude - poa.latitude) < 1e-4) poa.ibgeId else -1
        })
    }

    @Test
    fun planForDay_openPath_fixesOriginAndDestination() {
        val config = RouteConfig(
            regionAnchors = listOf(poa, saoChico, caxias, montenegro),
            origin = poa,
            destination = caxias
        )
        val routes = RoutePlanner.planForDay(config, "2027-01-03", "Domingo (03/01)", serraList())
        val best = routes.first()
        assertEquals(poa.ibgeId, best.stops.first().municipality.ibgeId)
        assertEquals(caxias.ibgeId, best.stops.last().municipality.ibgeId)
    }

    @Test
    fun planForDay_allRainyRegion_relaxesGracefullyWithWarning() {
        val config = RouteConfig(
            regionAnchors = listOf(poa, saoChico, caxias, montenegro),
            origin = poa,
            destination = poa
        )
        val routes = RoutePlanner.planForDay(
            config,
            "2027-01-03",
            "Domingo (03/01)",
            serraList(rainAll = 85, maxTempAll = 22)
        )
        assertTrue(routes.isNotEmpty())
        assertNotNull("Expected relaxation warning when every city is rainy", routes.first().relaxedWeatherWarning)
    }

    @Test
    fun pickBestWindow_marksHighestScoringDay() {
        val sat = DayRouteBundle("2027-01-02", "Sábado (02/01)", false, emptyList(), bestScore = 64.0)
        val sun = DayRouteBundle("2027-01-03", "Domingo (03/01)", false, emptyList(), bestScore = 88.5)
        val marked = RoutePlanner.pickBestWindow(listOf(sat, sun))
        assertFalse(marked[0].isBestWindow)
        assertTrue(marked[1].isBestWindow)
    }
}
