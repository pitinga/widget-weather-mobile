package br.com.pitinga.widgetweather.route

import br.com.pitinga.widgetweather.model.CityDayWeather
import br.com.pitinga.widgetweather.model.DayForecast
import br.com.pitinga.widgetweather.model.Municipality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteSummaryFormatterTest {

    private fun stop(name: String, wmo: Int = 1) = CityDayWeather(
        municipality = Municipality(name.hashCode(), name, "RS", -29.4, -50.8),
        isoDate = "2027-01-03",
        dayLabel = "Domingo (03/01)",
        forecast = DayForecast(14, 23, 20, wmo, "🌤️")
    )

    @Test
    fun formatSummary_mildAndLowRain_readsCleanPortuguese() {
        val summary = RouteSummaryFormatter.formatSummary(
            dayLabel = "Domingo (03/01)",
            stops = listOf(stop("Porto Alegre", 1), stop("Gramado", 1)),
            averageMaxTempC = 22.5,
            maxRainPct = 20
        )
        assertTrue(summary.contains("Domingo (03/01)"))
        assertTrue(summary.contains("temperatura amena"))
        assertTrue(summary.contains("garoa isolada"))
    }

    @Test
    fun formatRouteChain_roundTrip_closesAtOrigin() {
        val chain = RouteSummaryFormatter.formatRouteChain(
            listOf(stop("Porto Alegre"), stop("Canela"), stop("Gramado")),
            isRoundTrip = true
        )
        assertEquals("Porto Alegre → Canela → Gramado → Porto Alegre", chain)
    }

    @Test
    fun formatDuration_formatsHoursAndMinutes() {
        assertEquals("~5h10 min", RouteSummaryFormatter.formatDuration(310))
        assertEquals("~45 min", RouteSummaryFormatter.formatDuration(45))
        assertEquals("~2h", RouteSummaryFormatter.formatDuration(120))
    }
}
