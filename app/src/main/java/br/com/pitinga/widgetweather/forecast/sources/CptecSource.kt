package br.com.pitinga.widgetweather.forecast.sources

import br.com.pitinga.widgetweather.data.CptecParser
import br.com.pitinga.widgetweather.forecast.ForecastSource
import br.com.pitinga.widgetweather.forecast.SourceDayForecast
import br.com.pitinga.widgetweather.forecast.WeatherCondition
import br.com.pitinga.widgetweather.model.City
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * CPTEC/INPE XML forecast source.
 * Fetches per-city 7-day XML payloads in parallel and converts them to neutral [SourceDayForecast].
 */
class CptecSource(
    override val weight: Double = 0.60,
    private val fetcher: (String) -> String? = { url -> SourceHttpClient.get(url, Charsets.ISO_8859_1, 6_000) }
) : ForecastSource {

    override val id: String = "cptec"
    override val displayName: String = "CPTEC"
    override val shortLabel: String = "CPTEC"

    override fun fetch(
        cities: List<City>,
        forecastDays: Int
    ): Result<Map<Int, Map<String, SourceDayForecast>>> = runCatching {
        val uniqueIds = cities.map { it.cptecId }.distinct()
        val results = ConcurrentHashMap<Int, Map<String, SourceDayForecast>>()
        val pool = Executors.newFixedThreadPool(5)
        try {
            for (cptecId in uniqueIds) {
                pool.submit {
                    val xml = fetcher(CptecParser.buildCityForecastUrl(cptecId))
                    if (!xml.isNullOrBlank()) {
                        val parsed = CptecParser.parseForecastXml(xml)
                        if (parsed.isNotEmpty()) {
                            results[cptecId] = parsed.mapValues { (date, day) ->
                                SourceDayForecast(
                                    date = date,
                                    minTemp = day.minTemp.toDouble(),
                                    maxTemp = day.maxTemp.toDouble(),
                                    condition = acronymToCondition(day.conditionCode)
                                )
                            }
                        }
                    }
                }
            }
            pool.shutdown()
            pool.awaitTermination(12, TimeUnit.SECONDS)
        } catch (_: InterruptedException) {
            pool.shutdownNow()
        }
        results.toMap()
    }

    companion object {
        fun acronymToCondition(code: String): WeatherCondition = when (code.trim().lowercase()) {
            "ec", "ci", "c", "cm", "ct", "ch" -> WeatherCondition.RAIN
            "t", "tr", "cv" -> WeatherCondition.STORM
            "pp", "pc", "pcm", "pct", "pnt", "pnm", "pt", "pm", "in", "np", "npp" -> WeatherCondition.SHOWERS
            "pn", "ps", "vn", "cn", "pcn", "pnn" -> WeatherCondition.PARTLY_CLOUDY
            "n", "e", "nv", "npt", "npm", "npn" -> WeatherCondition.CLOUDY
            "cl" -> WeatherCondition.CLEAR
            else -> WeatherCondition.PARTLY_CLOUDY
        }
    }
}
