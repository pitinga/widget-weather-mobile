package br.com.pitinga.widgetweather.data

import android.content.Context
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.CptecDayForecast
import br.com.pitinga.widgetweather.model.DefaultCities
import br.com.pitinga.widgetweather.model.WeatherSnapshot
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class WeatherRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun brazilToday(): java.time.LocalDate =
        java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"))

    fun loadCached(cities: List<City> = CityStore(context).loadCities()): WeatherSnapshot? {
        val raw = prefs.getString(KEY_RAW_JSON, null) ?: return null
        val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
        val cptecJson = prefs.getString(KEY_CPTEC_XML_MAP, null)
        val cptecMap = decodeCptecCache(cptecJson)
        val today = brazilToday()

        return runCatching {
            val forecasts = WeatherParser.parseBatchResponse(
                jsonBody = raw,
                cities = cities,
                today = today,
                cptecByCityId = cptecMap
            )
            if (forecasts.isEmpty()) null
            else {
                val cptecCount = forecasts.count { it.usedCptec }
                WeatherSnapshot(
                    updatedAtMillis = updatedAt,
                    forecasts = forecasts,
                    weekendDatesLabel = WeatherParser.extractWeekendDatesLabel(raw, today),
                    sourcesLabel = buildSourcesLabel(cptecCount, forecasts.size)
                )
            }
        }.getOrNull()
    }

    fun fetchAndCache(cities: List<City> = CityStore(context).loadCities()): Result<WeatherSnapshot> {
        return runCatching {
            val openMeteoBody = httpGet(
                urlStr = WeatherParser.buildOpenMeteoUrl(cities),
                charset = Charsets.UTF_8,
                timeoutMs = 10_000
            ) ?: error("Falha ao consultar Open-Meteo")

            // Fetch CPTEC/INPE XML in parallel (primary source, weight 60%)
            val cptecRawMap = fetchCptecParallel(cities)
            val cptecParsedMap = cptecRawMap.mapValues { (_, xml) ->
                CptecParser.parseForecastXml(xml)
            }
            val today = brazilToday()

            val forecasts = WeatherParser.parseBatchResponse(
                jsonBody = openMeteoBody,
                cities = cities,
                today = today,
                cptecByCityId = cptecParsedMap
            )
            if (forecasts.isEmpty()) {
                error("Resposta vazia ao compilar previsão")
            }

            val now = System.currentTimeMillis()
            val cptecCount = forecasts.count { it.usedCptec }

            prefs.edit()
                .putString(KEY_RAW_JSON, openMeteoBody)
                .putString(KEY_CPTEC_XML_MAP, encodeCptecCache(cptecRawMap))
                .putLong(KEY_UPDATED_AT, now)
                .apply()

            WeatherSnapshot(
                updatedAtMillis = now,
                forecasts = forecasts,
                weekendDatesLabel = WeatherParser.extractWeekendDatesLabel(openMeteoBody, today),
                sourcesLabel = buildSourcesLabel(cptecCount, forecasts.size)
            )
        }
    }

    private fun fetchCptecParallel(cities: List<City>): Map<Int, String> {
        val uniqueIds = cities.map { it.cptecId }.distinct()
        val results = ConcurrentHashMap<Int, String>()
        val pool = Executors.newFixedThreadPool(5)
        try {
            for (cptecId in uniqueIds) {
                pool.submit {
                    val xml = httpGet(
                        urlStr = CptecParser.buildCityForecastUrl(cptecId),
                        charset = Charsets.ISO_8859_1,
                        timeoutMs = 6_000
                    )
                    if (!xml.isNullOrBlank()) {
                        results[cptecId] = xml
                    }
                }
            }
            pool.shutdown()
            pool.awaitTermination(12, TimeUnit.SECONDS)
        } catch (_: InterruptedException) {
            pool.shutdownNow()
        }
        return results
    }

    private fun httpGet(urlStr: String, charset: java.nio.charset.Charset, timeoutMs: Int): String? {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", "widget-weather-mobile/0.2.0")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                BufferedReader(InputStreamReader(conn.inputStream, charset)).use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun encodeCptecCache(rawMap: Map<Int, String>): String {
        val obj = JSONObject()
        rawMap.forEach { (id, xml) -> obj.put(id.toString(), xml) }
        return obj.toString()
    }

    private fun decodeCptecCache(jsonStr: String?): Map<Int, Map<String, CptecDayForecast>> {
        if (jsonStr.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(jsonStr)
            val result = mutableMapOf<Int, Map<String, CptecDayForecast>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val id = k.toIntOrNull() ?: continue
                result[id] = CptecParser.parseForecastXml(obj.getString(k))
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun buildSourcesLabel(cptecCount: Int, total: Int): String = when {
        cptecCount > 0 && cptecCount == total -> "CPTEC 60% + ECMWF/GFS/ICON 40%"
        cptecCount > 0 -> "CPTEC ($cptecCount/$total) + ECMWF/GFS/ICON"
        else -> "ECMWF/GFS/ICON"
    }

    companion object {
        private const val PREFS_NAME = "weather_cache"
        private const val KEY_RAW_JSON = "raw_json"
        private const val KEY_CPTEC_XML_MAP = "cptec_xml_map"
        private const val KEY_UPDATED_AT = "updated_at"
    }
}
