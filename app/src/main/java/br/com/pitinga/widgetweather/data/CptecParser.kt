package br.com.pitinga.widgetweather.data

import br.com.pitinga.widgetweather.model.CptecDayForecast

/**
 * Pure Kotlin parser for CPTEC/INPE XML 7-day forecast responses.
 * Works identically on Android runtime and plain JVM unit tests.
 */
object CptecParser {

    private val PREVISAO_REGEX = Regex(
        "<previsao>(.*?)</previsao>",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )

    fun buildCityForecastUrl(cptecId: Int): String =
        "https://servicos.cptec.inpe.br/XML/cidade/7dias/$cptecId/previsao.xml"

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
