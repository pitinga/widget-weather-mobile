package br.com.pitinga.widgetweather.data

import br.com.pitinga.widgetweather.model.CptecDayForecast
import java.net.URLEncoder
import java.text.Normalizer

data class CptecCityMatch(
    val id: Int,
    val name: String,
    val uf: String
) {
    val label: String
        get() = "$name - $uf"
}

/**
 * Pure Kotlin parser for CPTEC/INPE XML responses (city search and 7-day forecast).
 * Works identically on Android runtime and plain JVM unit tests.
 */
object CptecParser {

    private val PREVISAO_REGEX = Regex(
        "<previsao>(.*?)</previsao>",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )

    private val CIDADE_REGEX = Regex(
        "<cidade>(.*?)</cidade>",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )

    fun buildCityForecastUrl(cptecId: Int): String =
        "https://servicos.cptec.inpe.br/XML/cidade/7dias/$cptecId/previsao.xml"

    fun buildCitySearchUrl(query: String): String {
        val normalized = Normalizer.normalize(query.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase()
        val encoded = URLEncoder.encode(normalized, "UTF-8").replace("+", "%20")
        return "https://servicos.cptec.inpe.br/XML/listaCidades?city=$encoded"
    }

    /**
     * Parse CPTEC listaCidades XML into a list of available Brazilian cities.
     */
    fun parseCityListXml(xmlBody: String): List<CptecCityMatch> {
        val result = mutableListOf<CptecCityMatch>()
        for (match in CIDADE_REGEX.findAll(xmlBody)) {
            val block = match.groupValues[1]
            val id = extractTag(block, "id")?.trim()?.toIntOrNull() ?: continue
            val name = extractTag(block, "nome")?.trim().orEmpty()
            val uf = extractTag(block, "uf")?.trim().orEmpty()
            if (name.isNotEmpty()) {
                result.add(CptecCityMatch(id = id, name = name, uf = uf))
            }
        }
        return result
    }

    /**
     * Parse CPTEC XML into a map keyed by ISO date ("YYYY-MM-DD").
     */
    fun parseForecastXml(xmlBody: String): Map<String, CptecDayForecast> {
        val result = linkedMapOf<String, CptecDayForecast>()
        for (match in PREVISAO_REGEX.findAll(xmlBody)) {
            val block = match.groupValues[1]
            val date = extractTag(block, "dia")?.trim().orEmpty()
            val min = extractTag(block, "minima")?.trim()?.toIntOrNull()
            val max = extractTag(block, "maxima")?.trim()?.toIntOrNull()
            val code = extractTag(block, "tempo")?.trim()?.lowercase().orEmpty()
            if (date.isNotEmpty() && min != null && max != null) {
                result[date] = CptecDayForecast(
                    date = date,
                    minTemp = min,
                    maxTemp = max,
                    conditionCode = code
                )
            }
        }
        return result
    }

    /**
     * Map CPTEC/INPE condition acronyms to crisp Android Unicode weather icons.
     * Reference: https://servicos.cptec.inpe.br/XML/
     */
    fun conditionToEmoji(code: String): String = when (code.trim().lowercase()) {
        "ec", "ci", "c", "cm", "cn", "ct", "ch" -> "🌧️"
        "t", "tr", "cv" -> "⛈️"
        "pp", "pc", "pcm", "pcn", "pct", "pnt", "pnm", "pnn", "pt", "pm", "in", "np", "npp" -> "🌦️"
        "pn", "ps", "vn" -> "🌤️"
        "n", "e", "nv", "npt", "npm", "npn" -> "☁️"
        "cl" -> "☀️"
        else -> "🌤️"
    }

    private fun extractTag(block: String, tag: String): String? {
        val regex = Regex("<$tag>(.*?)</$tag>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        return regex.find(block)?.groupValues?.get(1)
    }
}
