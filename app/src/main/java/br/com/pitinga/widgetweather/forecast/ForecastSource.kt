package br.com.pitinga.widgetweather.forecast

/**
 * Neutral weather condition independent of any external provider (CPTEC, Open-Meteo, etc.).
 * The presentation layer only consumes the resolved emoji or condition without knowing its origin.
 */
enum class WeatherCondition(val emoji: String) {
    CLEAR("☀️"),
    PARTLY_CLOUDY("🌤️"),
    CLOUDY("☁️"),
    FOG("🌫️"),
    SHOWERS("🌦️"),
    RAIN("🌧️"),
    STORM("⛈️");

    val isRain: Boolean
        get() = this == SHOWERS || this == RAIN || this == STORM

    val isHeavyRain: Boolean
        get() = this == RAIN || this == STORM

    val isDry: Boolean
        get() = this == CLEAR || this == PARTLY_CLOUDY || this == CLOUDY
}

/**
 * Provider-agnostic daily forecast emitted by any [ForecastSource].
 * Missing fields are represented as null so [ForecastMerger] can apply
 * weighted averaging and conflict resolution explicitly.
 */
data class SourceDayForecast(
    val date: String,
    val minTemp: Double? = null,
    val maxTemp: Double? = null,
    val morningRainProbability: Int? = null,
    val afternoonRainProbability: Int? = null,
    val dailyRainProbability: Int? = null,
    val condition: WeatherCondition? = null
)

/**
 * Pluggable weather data source contract.
 * Adding, removing, or re-weighting a source requires only implementing this interface
 * and registering it in [ForecastAggregator] — zero UI changes.
 */
interface ForecastSource {
    val id: String
    val displayName: String
    val weight: Double
    val shortLabel: String

    /**
     * Fetch normalized daily forecasts indexed by: city.cptecId -> isoDate ("YYYY-MM-DD") -> SourceDayForecast.
     */
    fun fetch(
        cities: List<br.com.pitinga.widgetweather.model.City>,
        forecastDays: Int = 8
    ): Result<Map<Int, Map<String, SourceDayForecast>>>
}

/**
 * Contribution from one source that successfully returned data for a day/city.
 */
data class WeightedSourceDay(
    val sourceId: String,
    val weight: Double,
    val forecast: SourceDayForecast
)
