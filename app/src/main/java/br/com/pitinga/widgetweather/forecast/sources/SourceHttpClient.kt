package br.com.pitinga.widgetweather.forecast.sources

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset

/**
 * Minimal HTTP GET helper shared by network [br.com.pitinga.widgetweather.forecast.ForecastSource] implementations.
 */
object SourceHttpClient {
    fun get(urlStr: String, charset: Charset = Charsets.UTF_8, timeoutMs: Int = 10_000): String? {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", "rota-clima-rs/0.10.0")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                BufferedReader(InputStreamReader(conn.inputStream, charset)).use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
