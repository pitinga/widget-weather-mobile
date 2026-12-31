package br.com.pitinga.widgetweather.model

enum class AlertLevel {
    IDEAL,      // < 25°C (verde)
    ATTENTION,  // 25°C a 30°C (amarelo)
    HOT         // > 30°C (vermelho)
}

enum class WidgetListType(val prefKey: String, val label: String) {
    WEEKEND("selected_cities", "Fim de Semana"),
    SIX_DAY("selected_cities_6d", "Próximos 6 Dias")
}

data class City(
    val number: Int,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val cptecId: Int
) {
    val displayTitle: String
        get() = "$number. $name"
}

data class DayForecast(
    val minTemp: Int,
    val maxTemp: Int,
    val rainProbability: Int,
    val weatherCode: Int,
    val weatherEmoji: String = "",
    val morningRainProbability: Int = rainProbability,
    val afternoonRainProbability: Int = rainProbability,
    val hasRainProbability: Boolean = true
) {
    /** Single-line format for Weekend widget: "M: 50% | T: 75%" */
    val rainPeriodSingleLine: String
        get() = if (hasRainProbability) {
            "M: $morningRainProbability% | T: $afternoonRainProbability%"
        } else {
            "M: --% | T: --%"
        }

    /** Compact single-line format for 6-day columns so font can be larger without wrapping: "M:50% | T:75%" */
    val rainPeriodCompact: String
        get() = if (hasRainProbability) {
            "M:$morningRainProbability% | T:$afternoonRainProbability%"
        } else {
            "M:--% | T:--%"
        }

    /** Stacked 2-line format (retained for reference/compatibility): "M: 50%\nT: 75%" */
    val rainPeriodStacked: String
        get() = if (hasRainProbability) {
            "M: $morningRainProbability%\nT: $afternoonRainProbability%"
        } else {
            "M: --%\nT: --%"
        }

    /** Full labeled stacked 2-line format for both widgets: "Manhã: 50%\nTarde: 75%" */
    val rainPeriodLabeledStacked: String
        get() = if (hasRainProbability) {
            "Manhã: $morningRainProbability%\nTarde: $afternoonRainProbability%"
        } else {
            "Manhã: --%\nTarde: --%"
        }
}

data class NamedDayForecast(
    val isoDate: String,
    val shortLabel: String, // e.g. "Qua 30"
    val forecast: DayForecast
)

data class CptecDayForecast(
    val date: String,
    val minTemp: Int,
    val maxTemp: Int,
    val conditionCode: String
)

data class CityForecast(
    val city: City,
    val saturday: DayForecast,
    val sunday: DayForecast,
    val alertLevel: AlertLevel,
    val headerBadge: String,
    val usedCptec: Boolean = false,
    val isSundayOnly: Boolean = false
)

data class MultiDayCityForecast(
    val city: City,
    val days: List<NamedDayForecast>,
    val alertLevel: AlertLevel,
    val headerBadge: String,
    val usedCptec: Boolean = false
)

data class WeatherSnapshot(
    val updatedAtMillis: Long,
    val forecasts: List<CityForecast>,
    val weekendDatesLabel: String = "",
    val sourcesLabel: String = ""
)

data class MultiDayWeatherSnapshot(
    val updatedAtMillis: Long,
    val forecasts: List<MultiDayCityForecast>,
    val dateRangeLabel: String = "",
    val sourcesLabel: String = ""
)

object DefaultCities {
    // Verified CPTEC/INPE municipality IDs from servicos.cptec.inpe.br/XML/listaCidades
    val RS_WEEKEND_ROUTE: List<City> = listOf(
        City(1, "Porto Alegre", -30.0346, -51.2177, cptecId = 237),
        City(2, "Gravataí", -29.9422, -50.9928, cptecId = 2179),
        City(3, "Montenegro", -29.6889, -51.4608, cptecId = 3356),
        City(4, "Morro Reuter", -29.5382, -51.0807, cptecId = 3385),
        City(5, "Taquara", -29.6505, -50.7793, cptecId = 5326),
        City(6, "Presidente Lucena", -29.5194, -51.1753, cptecId = 4206),
        City(7, "Feliz", -29.4508, -51.3059, cptecId = 1985),
        City(8, "Nova Petrópolis", -29.3765, -51.1119, cptecId = 3552),
        City(9, "São Francisco de Paula", -29.4480, -50.5838, cptecId = 4815),
        City(10, "Gramado", -29.3746, -50.8764, cptecId = 2169),
        City(11, "Bento Gonçalves", -29.1662, -51.5185, cptecId = 843),
        City(12, "Caxias do Sul", -29.1678, -51.1794, cptecId = 1431),
        City(13, "Nova Roma do Sul", -28.9906, -51.4083, cptecId = 3561),
        City(14, "Antônio Prado", -28.8583, -51.2819, cptecId = 511)
    )
}
