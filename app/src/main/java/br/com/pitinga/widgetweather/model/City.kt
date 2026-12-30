package br.com.pitinga.widgetweather.model

enum class AlertLevel {
    IDEAL,      // < 25°C (verde)
    ATTENTION,  // 25°C a 30°C (amarelo)
    HOT         // > 30°C (vermelho)
}

data class City(
    val number: Int,
    val name: String,
    val latitude: Double,
    val longitude: Double
) {
    val displayTitle: String
        get() = "$number. $name"
}

data class DayForecast(
    val minTemp: Int,
    val maxTemp: Int,
    val rainProbability: Int,
    val weatherCode: Int
)

data class CityForecast(
    val city: City,
    val saturday: DayForecast,
    val sunday: DayForecast,
    val alertLevel: AlertLevel,
    val headerBadge: String
)

data class WeatherSnapshot(
    val updatedAtMillis: Long,
    val forecasts: List<CityForecast>,
    val weekendDatesLabel: String = ""
)

object DefaultCities {
    val RS_WEEKEND_ROUTE: List<City> = listOf(
        City(1, "Porto Alegre (Origem)", -30.0346, -51.2177),
        City(2, "Morungava (Gravataí)", -29.8732, -50.9461),
        City(3, "Montenegro", -29.6889, -51.4608),
        City(4, "Morro Reuter", -29.5382, -51.0807),
        City(5, "Taquara", -29.6505, -50.7793),
        City(6, "Presidente Lucena", -29.5194, -51.1753),
        City(7, "Feliz", -29.4508, -51.3059),
        City(8, "Nova Petrópolis", -29.3765, -51.1119),
        City(9, "São Francisco de Paula", -29.4480, -50.5838),
        City(10, "Gramado", -29.3746, -50.8764),
        City(11, "Bento Gonçalves", -29.1662, -51.5185),
        City(12, "Caxias do Sul", -29.1678, -51.1794),
        City(13, "Nova Roma do Sul", -28.9906, -51.4083),
        City(14, "Antônio Prado", -28.8583, -51.2819)
    )
}
