package br.com.pitinga.widgetweather.data

import android.content.Context
import br.com.pitinga.widgetweather.model.City
import br.com.pitinga.widgetweather.model.DefaultCities
import br.com.pitinga.widgetweather.model.WeatherSnapshot
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class WeatherRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCached(cities: List<City> = DefaultCities.RS_WEEKEND_ROUTE): WeatherSnapshot? {
        val raw = prefs.getString(KEY_RAW_JSON, null) ?: return null
        val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
        return runCatching {
            val forecasts = WeatherParser.parseBatchResponse(raw, cities)
            if (forecasts.isEmpty()) null
            else WeatherSnapshot(updatedAt, forecasts, WeatherParser.extractWeekendDatesLabel(raw))
        }.getOrNull()
    }

    fun fetchAndCache(cities: List<City> = DefaultCities.RS_WEEKEND_ROUTE): Result<WeatherSnapshot> {
        return runCatching {
            val url = URL(WeatherParser.buildOpenMeteoUrl(cities))
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
            }

            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("HTTP $code ao consultar Open-Meteo")
                }
                val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use {
                    it.readText()
                }
                val forecasts = WeatherParser.parseBatchResponse(body, cities)
                if (forecasts.isEmpty()) {
                    error("Resposta vazia da Open-Meteo")
                }
                val now = System.currentTimeMillis()
                prefs.edit()
                    .putString(KEY_RAW_JSON, body)
                    .putLong(KEY_UPDATED_AT, now)
                    .apply()
                WeatherSnapshot(now, forecasts, WeatherParser.extractWeekendDatesLabel(body))
            } finally {
                conn.disconnect()
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "weather_cache"
        private const val KEY_RAW_JSON = "raw_json"
        private const val KEY_UPDATED_AT = "updated_at"
    }
}
