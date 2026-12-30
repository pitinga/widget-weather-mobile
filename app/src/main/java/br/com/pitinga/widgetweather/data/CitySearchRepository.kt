package br.com.pitinga.widgetweather.data

import br.com.pitinga.widgetweather.model.City
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer

/**
 * Searches available Brazilian cities from CPTEC/INPE and resolves lat/lon coordinates
 * via Open-Meteo Geocoding API so both CPTEC (60%) and Open-Meteo (40%) work for any selected city.
 */
object CitySearchRepository {

    private val UF_TO_STATE = mapOf(
        "AC" to "Acre", "AL" to "Alagoas", "AP" to "Amapá", "AM" to "Amazonas",
        "BA" to "Bahia", "CE" to "Ceará", "DF" to "Distrito Federal", "ES" to "Espírito Santo",
        "GO" to "Goiás", "MA" to "Maranhão", "MT" to "Mato Grosso", "MS" to "Mato Grosso do Sul",
        "MG" to "Minas Gerais", "PA" to "Pará", "PB" to "Paraíba", "PR" to "Paraná",
        "PE" to "Pernambuco", "PI" to "Piauí", "RJ" to "Rio de Janeiro", "RN" to "Rio Grande do Norte",
        "RS" to "Rio Grande do Sul", "RO" to "Rondônia", "RR" to "Roraima", "SC" to "Santa Catarina",
        "SP" to "São Paulo", "SE" to "Sergipe", "TO" to "Tocantins"
    )

    fun searchCptecCities(query: String): Result<List<CptecCityMatch>> = runCatching {
        if (query.trim().length < 2) return@runCatching emptyList()
        val xml = httpGet(CptecParser.buildCitySearchUrl(query), Charsets.ISO_8859_1)
            ?: error("CPTEC indisponível no momento")
        CptecParser.parseCityListXml(xml)
    }

    fun resolveCoordinatesForCity(match: CptecCityMatch, nextNumber: Int): Result<City> = runCatching {
        val encoded = URLEncoder.encode(match.name, "UTF-8").replace("+", "%20")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=pt&format=json"
        val jsonBody = httpGet(url, Charsets.UTF_8) ?: error("Falha ao buscar coordenadas")
        val results = JSONObject(jsonBody).optJSONArray("results")
            ?: error("Coordenadas não encontradas para ${match.label}")

        val expectedState = normalize(UF_TO_STATE[match.uf.uppercase()].orEmpty())
        var bestLat: Double? = null
        var bestLon: Double? = null

        for (i in 0 until results.length()) {
            val obj = results.getJSONObject(i)
            val countryCode = obj.optString("country_code", "")
            val admin1 = normalize(obj.optString("admin1", ""))
            if (countryCode.equals("BR", ignoreCase = true) && expectedState.isNotEmpty() && admin1.contains(expectedState)) {
                bestLat = obj.getDouble("latitude")
                bestLon = obj.getDouble("longitude")
                break
            }
            if (bestLat == null && countryCode.equals("BR", ignoreCase = true)) {
                bestLat = obj.getDouble("latitude")
                bestLon = obj.getDouble("longitude")
            }
        }

        if (bestLat == null || bestLon == null) {
            val fallback = results.getJSONObject(0)
            bestLat = fallback.getDouble("latitude")
            bestLon = fallback.getDouble("longitude")
        }

        City(
            number = nextNumber,
            name = match.name,
            latitude = bestLat,
            longitude = bestLon,
            cptecId = match.id
        )
    }

    private fun normalize(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase()

    private fun httpGet(urlStr: String, charset: java.nio.charset.Charset): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "widget-weather-mobile/0.3.0")
        }
        try {
            if (conn.responseCode !in 200..299) return null
            BufferedReader(InputStreamReader(conn.inputStream, charset)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
